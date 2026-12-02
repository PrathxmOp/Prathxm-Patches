/*
 * Copyright 2026 PrathxmOp
 * https://github.com/PrathxmOp/Prathxm-Patches
 *
 * Ported into Noam's chess.com patches (GPL-3.0).
 */

package app.prathxm.chess.patches.gamereview

import app.morphe.patcher.patch.classDefBy
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.smali.ExternalLabel
import app.prathxm.chess.patches.misc.settings.settingsPatch
import app.prathxm.chess.patches.shared.Constants
import app.prathxm.chess.patches.shared.fieldForLabel
import app.prathxm.chess.patches.shared.filterStores
import app.prathxm.chess.patches.shared.markFeaturePatched
import app.prathxm.chess.patches.shared.returnString
import app.prathxm.chess.patches.shared.toBinaryName
import app.prathxm.chess.patches.upsell.NavigateFingerprint
import app.prathxm.chess.patches.upsell.ShowDialogDirectionFingerprint
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import org.w3c.dom.Element

private const val EXTENSION_CLASS = "${Constants.EXTENSION_PACKAGE}/gamereview/GameReviewExtension;"
private const val GAME_REVIEW = "${Constants.EXTENSION_PACKAGE}/gamereview/GameReview;"
private const val CHOOSER = "${Constants.EXTENSION_PACKAGE}/gamereview/ReviewChooser;"

private const val LICHESS_MARKS = "chesscom/lichessreview"
private const val STANDARD_POSITION = "Lcom/chess/chessboard/variants/standard/StandardPosition;"

private const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
private val LICHESS_SCREENS = listOf(
    "app.prathxm.chess.extension.gamereview.LichessLoginActivity",
    "app.prathxm.chess.extension.gamereview.LichessActivity",
)

/** Lichess's move marks (?! ? ?? badges in its colors, and its words) and its pages. */
private val lichessMarksResourcePatch = patch(
    description = "Adds Lichess's move badges, colors and words, and the Lichess login and analysis pages, for Lichess reviews.",
) {
    execute {
        document("AndroidManifest.xml").use { document ->
            val application = document.getElementsByTagName("application").item(0) as? Element
                ?: throw PatchException("The manifest has no application element")
            LICHESS_SCREENS.forEach { screen ->
                application.appendChild(
                    document.createElement("activity").apply {
                        setAttributeNS(ANDROID_NAMESPACE, "android:name", screen)
                        setAttributeNS(ANDROID_NAMESPACE, "android:exported", "false")
                        setAttributeNS(ANDROID_NAMESPACE, "android:label", "Lichess")
                        setAttributeNS(ANDROID_NAMESPACE, "android:theme", "@android:style/Theme.Material.NoActionBar")
                        setAttributeNS(
                            ANDROID_NAMESPACE, "android:configChanges",
                            "orientation|screenSize|smallestScreenSize|screenLayout|keyboardHidden",
                        )
                    },
                )
            }
        }
        listOf("inaccuracy", "mistake", "blunder", "quiet").forEach { name ->
            val badge = object {}.javaClass.classLoader?.getResourceAsStream("$LICHESS_MARKS/morphe_lichess_$name.xml")
                ?: throw PatchException("The $name badge is missing from the patches")
            badge.use { input -> resourceFile("res/drawable/morphe_lichess_$name.xml").outputStream().use { input.copyTo(it) } }
        }
        document("res/values/colors.xml").use { document ->
            mapOf("inaccuracy" to "#FF56B4E9", "mistake" to "#FFE69F00", "blunder" to "#FFDF5353").forEach { (name, color) ->
                document.documentElement.appendChild(
                    document.createElement("color").apply {
                        setAttribute("name", "morphe_lichess_$name")
                        textContent = color
                    },
                )
            }
        }
        document("res/values/strings.xml").use { document ->
            mapOf(
                "morphe_lichess_inaccuracy_phrase" to "?! Inaccuracy.",
                "morphe_lichess_mistake_phrase" to "? Mistake.",
                "morphe_lichess_blunder_phrase" to "?? Blunder.",
                "morphe_lichess_quiet" to "",
            ).forEach { (name, text) ->
                document.documentElement.appendChild(
                    document.createElement("string").apply {
                        setAttribute("name", name)
                        textContent = text
                    },
                )
            }
        }
    }
}

@Suppress("unused")
val gameReviewPatch = patch(
    name = "Unlimited Game Review",
    description = "Game Review asks who reviews the game: chess.com, Lichess's servers (online, with your " +
        "Lichess account) or, with the Stockfish analysis patch, Stockfish on your phone (offline, no daily " +
        "limit). The phone and Lichess " +
        "judge moves the Lichess way (?! inaccuracies, ? mistakes, ?? blunders, accuracy and centipawn " +
        "loss) in chess.com's own review screen, and the phone marks the moves Lichess leaves unmarked " +
        "Best, Excellent or Good, as chess.com does. Finished games only; a live game on screen is never analyzed.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(settingsPatch, lichessMarksResourcePatch)

    execute {
        markFeaturePatched("gameReviewPatched")

        // Opening Game Review asks who reviews: navigate(activity, directions) for the full
        // screen and show(router, direction, fragmentManager) for the dialog are held back
        // until a reviewer is picked.
        listOf(NavigateFingerprint, ShowDialogDirectionFingerprint).forEach { fingerprint ->
            fingerprint.method.addInstructionsWithLabels(
                0,
                """
                    invoke-static/range { p0 .. p2 }, $CHOOSER->intercept(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Z
                    move-result v0
                    if-eqz v0, :morphe_review_chooser
                    return-void
                """,
                ExternalLabel("morphe_review_chooser", fingerprint.method.getInstruction(0)),
            )
        }

        // A Lichess-style review shows Lichess's move types, plus chess.com's Book and Miss and, from
        // Local Stockfish, Best, Excellent and Good: the overview's other summary rows and the
        // board's other badges are not drawn. The rows stay in the data, as the overview looks
        // each one up and fails on a missing one.
        val classification = "Lcom/chess/compengine/AnalysisMoveClassification;"
        fun MutableMethod.skipUnless(loadMoveType: String) = addInstructionsWithLabels(
            0,
            """
                $loadMoveType
                invoke-static { v0 }, $GAME_REVIEW->shows(Ljava/lang/Object;)Z
                move-result v0
                if-nez v0, :morphe_shown
                return-void
            """,
            ExternalLabel("morphe_shown", getInstruction(0)),
        )
        // A summary row: its tally carries the move type.
        TallyRowFingerprint.method.apply {
            val tally = parameterTypes.first().toString()
            val moveType = classDefBy(tally).fields.singleOrNull { it.type == classification }
                ?: throw PatchException("The review's summary row has no move type")
            skipUnless("move-object/from16 v0, p0\niget-object v0, v0, $tally->${moveType.name}:$classification")
        }
        // The board's badge: a view that draws only the badge its getter gives, at a square.
        val badgeView = "Lcom/chess/gamereview/ui/chessboard/c;"
        val badgeGetter = mutableClassDefBy(badgeView).methods.singleOrNull { method ->
            method.parameterTypes.isEmpty() && classDefByOrNull(method.returnType)?.fields?.any { it.type == classification } == true
        } ?: throw PatchException("The review's board badge was not found")
        val badgeMoveType = classDefBy(badgeGetter.returnType).fields.single { it.type == classification }
        mutableClassDefBy(badgeView).methods.single { it.name == "onDraw" && it.parameterTypes.size == 1 }.skipUnless(
            """
                invoke-virtual { p0 }, $badgeView->${badgeGetter.name}()${badgeGetter.returnType}
                move-result-object v0
                if-eqz v0, :morphe_shown
                iget-object v0, v0, ${badgeGetter.returnType}->${badgeMoveType.name}:$classification
            """,
        )

        // Lichess shows all of its marks at once: the summary's rows are always unfolded. The
        // overview's state keeps that flag without a getter, so it changes where it is stored.
        mutableClassDefBy(ReviewOverviewStateToStringFingerprint.originalClassDef).apply {
            filterStores(fieldForLabel(", isMoveTallyExpanded=", "Z"), "$GAME_REVIEW->tallyExpanded(Z)Z")
        }

        // In a Lichess-style review chess.com's mark lookups (color, phrase, icon per move type) answer
        // with Lichess's own; everywhere else they answer as before. R8 inlined the resource ids
        // they return, so they are told apart by the ids' resource types (this APK's: color 06,
        // drawable 08, string 13), and the phrase from the word lookups by its name.
        val marks = mutableClassDefBy("Lcom/chess/features/analysis/d;").methods.filter { method ->
            AccessFlags.STATIC.isSet(method.accessFlags) && method.returnType == "I" &&
                method.parameterTypes.map { it.toString() } == listOf(classification)
        }
        fun mark(resourceType: Int, name: String? = null) = marks.singleOrNull { method ->
            (name == null || method.name == name) && method.implementation?.instructions?.any {
                (it as? NarrowLiteralInstruction)?.narrowLiteral?.ushr(16) == (0x7f00 or resourceType)
            } == true
        } ?: throw PatchException("The review's mark lookup for resource type $resourceType was not found")
        mapOf(
            mark(0x06) to "lichessColor",
            mark(0x08) to "lichessIcon",
            mark(0x13, "b") to "lichessPhrase",
        ).forEach { (method, lookup) ->
            method.addInstructionsWithLabels(
                0,
                """
                    invoke-static/range { p0 .. p0 }, $GAME_REVIEW->$lookup(Ljava/lang/Object;)I
                    move-result v0
                    if-eqz v0, :morphe_chess_mark
                    return v0
                """,
                ExternalLabel("morphe_chess_mark", method.getInstruction(0)),
            )
        }

        // The five quota/permission flags Game Review's UI reads before it will render full
        // content. getCanViewAccuracyAndMoves() genuinely reads the same backing field as
        // getCanCreate() in chess.com's own code (confirmed against this build, not a typo).
        for (fingerprint in listOf(
            GameAnalysisPermissionsGetCanCreateFingerprint,
            GameAnalysisPermissionsGetCanMoveFeedbackFingerprint,
            GameAnalysisPermissionsGetCanMoveStrengthFingerprint,
            GameAnalysisPermissionsGetCanViewAccuracyAndMovesFingerprint,
            GameAnalysisPermissionsGetCanViewCoachCommentaryFingerprint,
        )) {
            val field = when (fingerprint) {
                GameAnalysisPermissionsGetCanCreateFingerprint,
                GameAnalysisPermissionsGetCanViewAccuracyAndMovesFingerprint -> "canCreate"
                GameAnalysisPermissionsGetCanMoveFeedbackFingerprint -> "canMoveFeedback"
                GameAnalysisPermissionsGetCanMoveStrengthFingerprint -> "canMoveStrength"
                else -> "canViewCoachCommentary"
            }
            val name = fingerprint.method.name
            fingerprint.method.addInstructions(
                0,
                """
                    iget-boolean v0, p0, Lcom/chess/entities/GameAnalysisPermissions;->$field:Z
                    const-string v1, "$name"
                    invoke-static { v0, v1 }, $EXTENSION_CLASS->getAnalysisPermission(ZLjava/lang/String;)Z
                    move-result v0
                    return v0
                """,
            )
        }

        // Replace chess.com's own (quota-limited) Game Review data source with the local
        // review flow. Off, or chess.com picked in the chooser: falls through to the original
        // method, so Game Review works normally against chess.com's server.
        val repoMethod = GameAnalysisRepositoryGetGameAnalysisFingerprint.method
        val repoReturnType = repoMethod.returnType
        val pgnReg = if (repoMethod.parameterTypes[0] == "Lcom/chess/entities/ComputerAnalysisConfiguration;") "p1" else "p2"
        repoMethod.addInstructionsWithLabels(
            0,
            """
                invoke-static { }, $GAME_REVIEW->local()Z
                move-result v0
                if-eqz v0, :original
                const-class v0, $repoReturnType
                move-object/from16 v1, $pgnReg
                invoke-static { v0, v1 }, $EXTENSION_CLASS->getLocalAnalysisFlowForConfig(Ljava/lang/Class;Ljava/lang/Object;)Ljava/lang/Object;
                move-result-object v0
                check-cast v0, $repoReturnType
                return-object v0
            """,
            ExternalLabel("original", repoMethod.getInstruction(0)),
        )

        // In our own reviews the engine-line preview, which the app rebuilds from the eval PV, is
        // left out: returning null makes the review fall back to the (always valid) played/best
        // move. chess.com's own reviews show theirs.
        GameReviewV2V0DFingerprint.method.addInstructionsWithLabels(
            0,
            """
                invoke-static { }, $GAME_REVIEW->local()Z
                move-result v0
                if-eqz v0, :morphe_continuation
                const/4 v0, 0
                return-object v0
            """,
            ExternalLabel("morphe_continuation", GameReviewV2V0DFingerprint.method.getInstruction(0)),
        )

        // If the app is about to build an item of our own review from data it cannot replay (no
        // played move / unconvertible suggestion), return a neutral "book" item instead of
        // crashing. chess.com's own reviews build theirs as before.
        GameReviewV2V0JFingerprint.method.addInstructions(
            0,
            """
                move-object/from16 v0, p0
                move-object/from16 v1, p1
                invoke-static { v0, v1 }, $EXTENSION_CLASS->shouldUseDummyMove(Ljava/lang/Object;Ljava/lang/Object;)Z
                move-result v0
                if-eqz v0, :proceed
                const-class v0, Lcom/chess/gamereview/api/d;
                move-object/from16 v1, p1
                invoke-static { v0, v1 }, $EXTENSION_CLASS->buildDummyMoveResult(Ljava/lang/Class;Ljava/lang/Object;)Ljava/lang/Object;
                move-result-object v0
                if-eqz v0, :proceed
                check-cast v0, Lcom/chess/gamereview/api/d;
                return-object v0
                :proceed
                nop
            """,
        )

        // The initial "what can I do with this game" permissions fetch, so the Review button
        // itself does not stay gated before the user even opens the screen.
        GameAnalysisServiceImplGetPermissionsFingerprint.method.addInstructionsWithLabels(
            0,
            """
                invoke-static { }, $GAME_REVIEW->local()Z
                move-result v0
                if-eqz v0, :original
                invoke-static { }, $EXTENSION_CLASS->getFullGameAnalysisPermissions()Ljava/lang/Object;
                move-result-object v0
                return-object v0
            """,
            ExternalLabel("original", GameAnalysisServiceImplGetPermissionsFingerprint.method.getInstruction(0)),
        )

        // The local review replays games with chess.com's chess classes, whose names change between
        // releases: the position type and a history entry as the review itself takes them, the
        // move converters, and the PGN parser with its game's starting position.
        val position = GameReviewV2V0DFingerprint.method.parameterTypes[0].toString()
        val history = GameReviewV2V0JFingerprint.method.parameterTypes[1].toString()
        val converter = classDefBy("Lcom/chess/chessboard/compengine/MoveConverterKt;")
        fun converted(parameters: List<String>, returnType: String) = converter.methods.singleOrNull { method ->
            AccessFlags.STATIC.isSet(method.accessFlags) && method.parameterTypes.map { it.toString() } == parameters &&
                method.returnType == returnType
        }?.name ?: throw PatchException("MoveConverterKt has no $parameters -> $returnType")
        val pgnParsers = mutableListOf<Pair<String, String>>()
        classDefForEach { classDef ->
            if (!classDef.type.startsWith("Lcom/chess/chessboard/pgn/")) return@classDefForEach
            classDef.methods.filter { method ->
                AccessFlags.STATIC.isSet(method.accessFlags) &&
                    method.parameterTypes.map { it.toString() } == listOf("Ljava/lang/String;", "Z", "Z", "Lcom/chess/chessboard/fen/FenParser\$FenType;")
            }.forEach { pgnParsers += classDef.type to it.name }
        }
        val (pgnParser, parse) = pgnParsers.singleOrNull() ?: throw PatchException("PGN parsers: ${pgnParsers.size}")
        val game = classDefBy(pgnParser).methods.first { it.name == parse }.returnType
        // A game is made from its moves, its starting position, then its final one.
        val start = classDefBy(game).methods.filter { it.name == "<init>" }.maxBy { it.parameterTypes.size }.let { constructor ->
            val parameter = constructor.parameterTypes.indexOfFirst { it.toString() == STANDARD_POSITION }
            val register = constructor.implementation!!.registerCount - constructor.parameterTypes.size + parameter
            constructor.implementation!!.instructions.firstNotNullOfOrNull { instruction ->
                ((instruction as? ReferenceInstruction)?.reference as? FieldReference)?.takeIf {
                    instruction.opcode == Opcode.IPUT_OBJECT && (instruction as TwoRegisterInstruction).registerA == register
                }?.name
            }.takeIf { parameter >= 0 && constructor.parameterTypes.none { it == "J" || it == "D" } }
        } ?: throw PatchException("The parsed game's starting position was not found")
        mutableClassDefBy(EXTENSION_CLASS).methods.apply {
            first { it.name == "positionClass" }.returnString(position.toBinaryName())
            first { it.name == "historyClass" }.returnString(history.toBinaryName())
            first { it.name == "moveFromTextMethod" }
                .returnString(converted(listOf(position, "Ljava/lang/String;", "Z"), "Lcom/chess/chessboard/l;"))
            first { it.name == "moveTextMethod" }.returnString(converted(listOf(history), "Ljava/lang/String;"))
            first { it.name == "pgnParserClass" }.returnString(pgnParser.toBinaryName())
            first { it.name == "pgnParserMethod" }.returnString(parse)
            first { it.name == "pgnStartField" }.returnString(start)
        }
    }
}
