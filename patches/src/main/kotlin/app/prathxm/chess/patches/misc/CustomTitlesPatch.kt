/*
 * Copyright 2026 PrathxmOp
 * https://github.com/PrathxmOp/Prathxm-Patches
 */

package app.prathxm.chess.patches.misc

import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.prathxm.chess.patches.misc.extension.extensionHookPatch
import app.prathxm.chess.patches.misc.settings.settingsPatch
import app.prathxm.chess.patches.shared.Constants
import app.prathxm.chess.patches.shared.markFeaturePatched
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

private const val EXT = "${Constants.EXTENSION_PACKAGE}/titles/CustomTitlesExtension;"

private object UserDataGetChessTitleFingerprint : Fingerprint(
    definingClass = "Lcom/chess/net/model/UserData;",
    name = "getChess_title",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
)

private object UserDataIsVerifiedFingerprint : Fingerprint(
    definingClass = "Lcom/chess/net/model/UserData;",
    name = "is_verified",
    parameters = listOf(),
    returnType = "Ljava/lang/Boolean;",
)

private object LoginDataGetChessTitleFingerprint : Fingerprint(
    definingClass = "Lcom/chess/net/model/LoginData;",
    name = "getChess_title",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
)

private object LeaderBoardUserGetChessTitleFingerprint : Fingerprint(
    definingClass = "Lcom/chess/net/model/LeaderBoardUser;",
    name = "getChess_title",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
)

private object CommentDataGetChessTitleFingerprint : Fingerprint(
    definingClass = "Lcom/chess/net/model/CommentData;",
    name = "getChess_title",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
)

private object LiveUserInfoGetChessTitleFingerprint : Fingerprint(
    definingClass = "Lcom/chess/entities/LiveUserInfo;",
    name = "getChessTitle",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
)

private object DailyUserInfoGetChessTitleFingerprint : Fingerprint(
    definingClass = "Lcom/chess/entities/DailyUserInfo;",
    name = "getChessTitle",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
)

private object UsernameUiStateToStringFingerprint : Fingerprint(
    name = "toString",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
    strings = listOf("UsernameUiState("),
)

private object UserProfileHeaderToStringFingerprint : Fingerprint(
    name = "toString",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
    strings = listOf("UserProfileHeader("),
)

private object AppUsernameUiStateToStringFingerprint : Fingerprint(
    name = "toString",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
    strings = listOf("AppUsernameUiState("),
)

private object AppUserProfileHeaderToStringFingerprint : Fingerprint(
    name = "toString",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
    strings = listOf("AppUserProfileHeader("),
)

@Suppress("unused")
val customTitlesPatch = patch(
    name = "Custom titles",
    description = "Applies custom chess titles (GM, IM, BM, etc.) and verified status from the remote " +
        "database. DM PrathxmOp to request yours.",
    default = true,
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(settingsPatch, extensionHookPatch)

    execute {
        markFeaturePatched("customTitlesPatched")

        val modelGetters = listOf(
            UserDataGetChessTitleFingerprint,
            LoginDataGetChessTitleFingerprint,
            LeaderBoardUserGetChessTitleFingerprint,
            CommentDataGetChessTitleFingerprint,
            LiveUserInfoGetChessTitleFingerprint,
            DailyUserInfoGetChessTitleFingerprint,
        )
        for (fp in modelGetters) {
            fp.method.addInstructions(
                0,
                """
                    invoke-static { p0 }, $EXT->overrideModelChessTitle(Ljava/lang/Object;)Ljava/lang/String;
                    move-result-object v0
                    return-object v0
                """,
            )
        }

        UserDataIsVerifiedFingerprint.method.apply {
            val retIdx = implementation!!.instructions.indexOfLast { it.opcode == Opcode.RETURN_OBJECT }
            val reg = getInstruction<OneRegisterInstruction>(retIdx).registerA
            addInstructions(
                retIdx,
                """
                    invoke-static { p0, v$reg }, $EXT->overrideUserVerified(Ljava/lang/Object;Ljava/lang/Boolean;)Ljava/lang/Boolean;
                    move-result-object v$reg
                """,
            )
        }

        val uiStateToStrings = listOf(
            UsernameUiStateToStringFingerprint,
            UserProfileHeaderToStringFingerprint,
            AppUsernameUiStateToStringFingerprint,
            AppUserProfileHeaderToStringFingerprint,
        )
        for (fp in uiStateToStrings) {
            val classDef = fp.classDefOrNull ?: continue
            val cls = mutableClassDefBy(classDef.type)
            for (ctor in cls.methods) {
                if (ctor.name != "<init>" || ctor.implementation == null) continue
                val retIdx = ctor.implementation!!.instructions.indexOfLast { it.opcode == Opcode.RETURN_VOID }
                if (retIdx >= 0) {
                    ctor.addInstructions(
                        retIdx,
                        "invoke-static { p0 }, $EXT->overrideUiState(Ljava/lang/Object;)V",
                    )
                }
            }
        }
    }
}
