/*
 * Copyright 2026 PrathxmOp
 * https://github.com/PrathxmOp/Prathxm-Patches
 */

package app.prathxm.chess.patches.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object Constants {
    const val CHESSCOM_PACKAGE = "com.chess"

    // The only version the fingerprints are verified against (versionCode 280131).
    const val CHESSCOM_VERSION = "4.10.29-googleplay"

    val COMPATIBILITY_CHESS = Compatibility(
        name = "Chess.com",
        packageName = CHESSCOM_PACKAGE,
        apkFileType = ApkFileType.APKM,
        appIconColor = 0x81B64C, // Chess.com green
        signatures = setOf("aa8c9ff93efbdc4226a113e49fc9645b2c02092a314305da2d76be6cdf8abfc3"),
        targets = listOf(
            AppTarget(version = CHESSCOM_VERSION)
        )
    )

    val COMPATIBILITY = COMPATIBILITY_CHESS

    const val EXTENSION_FILE = "extensions/extension.mpe"
    const val EXTENSION_PACKAGE = "Lapp/prathxm/chess/extension"

    const val UTILS = "$EXTENSION_PACKAGE/Utils;"
    const val FEATURES = "$EXTENSION_PACKAGE/Features;"
    const val SETTINGS_ACTIVITY = "app.prathxm.chess.extension.settings.MorpheSettingsActivity"
    const val UPSELLS = "$EXTENSION_PACKAGE/upsell/Upsells;"
}
