package app.prathxm.chess.patches.board

import app.morphe.patcher.patch.patch
import app.prathxm.chess.patches.arrows.arrowsPatch
import app.prathxm.chess.patches.misc.settings.settingsPatch
import app.prathxm.chess.patches.shared.Constants
import app.prathxm.chess.patches.shared.markFeaturePatched

@Suppress("unused")
val coordinatesPatch = patch(
    name = "All-square coordinates",
    description = "Adds an All-square coordinates toggle in Prathxm Patches and the Quick Menu " +
        "that shows subtle a1–h8 notation on every square of the board.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(settingsPatch, arrowsPatch)

    execute {
        markFeaturePatched("coordinatesPatched")
    }
}
