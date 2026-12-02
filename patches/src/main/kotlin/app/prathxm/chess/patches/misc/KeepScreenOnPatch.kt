package app.prathxm.chess.patches.misc

import app.morphe.patcher.patch.patch
import app.prathxm.chess.patches.misc.settings.settingsPatch
import app.prathxm.chess.patches.shared.Constants
import app.prathxm.chess.patches.shared.markFeaturePatched

@Suppress("unused")
val keepScreenOnPatch = patch(
    name = "Keep screen on",
    description = "Keeps the screen awake whenever Chess.com is open. Switch it in Prathxm Patches.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("keepScreenOnPatched")
    }
}
