package app.prathxm.chess.patches.shared

import app.morphe.patcher.extensions.InstructionExtensions.replaceInstructions
import app.morphe.patcher.patch.mutableClassDefBy

/** Makes the extension's `Features.<marker>()` return true, so Prathxm Patches lists the feature. */
internal fun markFeaturePatched(marker: String) {
    mutableClassDefBy(Constants.FEATURES).methods.first { it.name == marker }
        .replaceInstructions(
            0,
            """
                const/4 v0, 0x1
                return v0
            """,
        )
}

/** "Lcom/example/Foo;" -> "com.example.Foo" */
internal fun String.toBinaryName() = substring(1, length - 1).replace('/', '.')
