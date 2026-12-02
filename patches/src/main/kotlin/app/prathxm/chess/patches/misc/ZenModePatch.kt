package app.prathxm.chess.patches.misc

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.smali.ExternalLabel
import app.prathxm.chess.patches.misc.settings.settingsPatch
import app.prathxm.chess.patches.shared.Constants
import app.prathxm.chess.patches.shared.markFeaturePatched
import com.android.tools.smali.dexlib2.AccessFlags

private const val ZEN_MODE = "${Constants.EXTENSION_PACKAGE}/misc/ZenMode;"
private const val LIVE_GAME_PLAYER_V6 = "Lcom/chess/realchess/ui/game/LiveGamePlayerV6Kt;"
private const val APP_USERNAME_UI_STATE = "Lcom/chess/palette/components/AppUsernameUiState;"
private const val USERNAME_UI_STATE = "Lcom/chess/palette/compose/component/UsernameUiState;"
private const val PLAYERS_RATING_VISIBILITY = "Lcom/chess/features/playerstatus/utils/PlayersRatingVisibilityImpl;"

@Suppress("unused")
val zenModePatch = patch(
    name = "Zen mode",
    description = "Adds a Zen mode toggle in Prathxm Patches and the Quick Menu that hides player " +
        "and opponent ratings during live games.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("zenModePatched")

        // 1. Compose V6 live game player mapper: force showRating (boolean parameter) to false.
        classDefByOrNull(LIVE_GAME_PLAYER_V6)?.let { def ->
            mutableClassDefBy(def).methods.firstOrNull { method ->
                method.returnType == "Lcom/chess/palette/components/game/GamePlayerState;" &&
                    method.parameterTypes.any { it.toString() == "Z" }
            }?.let { method ->
                val impl = method.implementation!!
                var paramReg = impl.registerCount - method.parameterTypes.sumOf {
                    if (it.toString() == "J" || it.toString() == "D") 2 else 1
                }
                if ((method.accessFlags and AccessFlags.STATIC.value) == 0) paramReg--
                var zReg = -1
                for (p in method.parameterTypes) {
                    if (p.toString() == "Z") {
                        zReg = paramReg
                        break
                    }
                    paramReg += if (p.toString() == "J" || p.toString() == "D") 2 else 1
                }
                if (zReg >= 0) {
                    method.addInstructionsWithLabels(
                        0,
                        """
                            invoke-static {}, $ZEN_MODE->enabled()Z
                            move-result v0
                            if-eqz v0, :keep_rating
                            const/4 v0, 0x0
                            move/from16 v$zReg, v0
                        """,
                        ExternalLabel("keep_rating", method.getInstruction(0)),
                    )
                }
            }
        }

        // 2. UI state getShowRating()Z getters.
        for (type in listOf(APP_USERNAME_UI_STATE, USERNAME_UI_STATE)) {
            classDefByOrNull(type)?.let { def ->
                mutableClassDefBy(def).methods.firstOrNull {
                    it.name == "getShowRating" && it.returnType == "Z" && it.parameterTypes.isEmpty()
                }?.let { method ->
                    method.addInstructionsWithLabels(
                        0,
                        """
                            invoke-static {}, $ZEN_MODE->enabled()Z
                            move-result v0
                            if-eqz v0, :keep_rating
                            const/4 v0, 0x0
                            return v0
                        """,
                        ExternalLabel("keep_rating", method.getInstruction(0)),
                    )
                }
            }
        }

        // 3. Legacy PlayerStatusView default rating visibility.
        classDefByOrNull(PLAYERS_RATING_VISIBILITY)?.let { def ->
            mutableClassDefBy(def).methods.firstOrNull {
                it.returnType == "Z" && it.parameterTypes.isEmpty()
            }?.let { method ->
                method.addInstructionsWithLabels(
                    0,
                    """
                        invoke-static {}, $ZEN_MODE->enabled()Z
                        move-result v0
                        if-eqz v0, :keep_rating
                        const/4 v0, 0x0
                        return v0
                    """,
                    ExternalLabel("keep_rating", method.getInstruction(0)),
                )
            }
        }
    }
}
