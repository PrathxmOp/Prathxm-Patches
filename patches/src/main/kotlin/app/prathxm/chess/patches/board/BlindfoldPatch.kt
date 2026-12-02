package app.prathxm.chess.patches.board

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.smali.ExternalLabel
import app.prathxm.chess.patches.arcade.ANIMATED_PIECE_LAMBDA
import app.prathxm.chess.patches.misc.settings.settingsPatch
import app.prathxm.chess.patches.shared.Constants
import app.prathxm.chess.patches.shared.boundReceiverType
import app.prathxm.chess.patches.shared.markFeaturePatched
import com.android.tools.smali.dexlib2.iface.Method

private const val BLINDFOLD = "${Constants.EXTENSION_PACKAGE}/board/Blindfold;"
private const val PIECE_VIEW = "Lcom/chess/chessboard/view/viewlayers/PieceView;"
private const val V2_PIECES_LAMBDA = "Lcom/chess/chessboard/v2/PiecesView\$dynamicRipples\$2;"

@Suppress("unused")
val blindfoldPatch = patch(
    name = "Blindfold mode",
    description = "Adds a Blindfold mode toggle in Prathxm Patches and the Quick Menu that hides all " +
        "pieces on the board while keeping squares, coordinates and moves active.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("blindfoldPatched")

        val targets = mutableSetOf<String>()

        // Legacy AnimatedPiece (resolved via its lambda's bound receiver type).
        classDefByOrNull(ANIMATED_PIECE_LAMBDA)?.let { targets += it.boundReceiverType() }

        // Legacy staticPieces layer inside PieceView (e.g. viewlayers/r).
        classDefByOrNull(PIECE_VIEW)?.fields?.forEach { field ->
            val candidate = classDefByOrNull(field.type) ?: return@forEach
            if (candidate.methods.any { it.isOnDraw() }) {
                targets += candidate.type
            }
        }

        // v2 PiecesView piece view class (array field [Lu0; on PiecesView).
        classDefByOrNull(V2_PIECES_LAMBDA)?.let { lambda ->
            classDefByOrNull(lambda.boundReceiverType())?.fields?.forEach { field ->
                if (!field.type.startsWith("[L")) return@forEach
                val elemType = field.type.substring(1)
                val candidate = classDefByOrNull(elemType) ?: return@forEach
                if (candidate.methods.any { it.isOnDraw() }) {
                    targets += candidate.type
                }
            }
        }

        for (type in targets) {
            val def = classDefByOrNull(type) ?: continue
            val clazz = mutableClassDefBy(def)
            val onDraw = clazz.methods.firstOrNull { it.isOnDraw() } ?: continue
            onDraw.addInstructionsWithLabels(
                0,
                """
                    invoke-static {}, $BLINDFOLD->enabled()Z
                    move-result v0
                    if-eqz v0, :draw
                    return-void
                """,
                ExternalLabel("draw", onDraw.getInstruction(0)),
            )
        }
    }
}

private fun Method.isOnDraw(): Boolean =
    name == "onDraw" &&
        returnType == "V" &&
        parameterTypes.size == 1 &&
        parameterTypes[0].toString() == "Landroid/graphics/Canvas;"
