/*
 * Copyright 2026 PrathxmOp
 * https://github.com/PrathxmOp/Prathxm-Patches
 */

package app.prathxm.chess.patches.emoji

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.prathxm.chess.patches.misc.settings.settingsPatch
import app.prathxm.chess.patches.shared.Constants
import app.prathxm.chess.patches.shared.fieldForLabel
import app.prathxm.chess.patches.shared.filterStores
import app.prathxm.chess.patches.shared.markFeaturePatched
import com.android.tools.smali.dexlib2.AccessFlags

private const val EMOJI_UNLOCK = "${Constants.EXTENSION_PACKAGE}/emoji/EmojiUnlock;"

@Suppress("unused")
val emojiUnlockPatch = patch(
    name = "Unlock chat emojis",
    description = "Unlocks all premium emojis and stickers in game chat and comments.",
    default = true,
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("emojiUnlockPatched")

        // Clear the `premium` flag on every Emoji instance as it is constructed.
        EmojiToStringFingerprint.classDef.let { cls ->
            val premiumField = cls.fields.single {
                it.type == "Z" && !AccessFlags.STATIC.isSet(it.accessFlags)
            }
            mutableClassDefBy(cls.type).filterStores(
                premiumField,
                "$EMOJI_UNLOCK->isPremium(Z)Z",
            )
        }

        // Force `isAtLeastGold` to true in ChatSendView.setAtLeastGold(Z).
        ChatSendViewSetAtLeastGoldFingerprint.method.addInstructions(
            0,
            """
                invoke-static { p1 }, $EMOJI_UNLOCK->isAtLeastGold(Z)Z
                move-result p1
            """,
        )

        // Force `isAtLeastGold` to true on TileRowsChat if present.
        TileRowsChatToStringFingerprint.classDefOrNull?.let { cls ->
            mutableClassDefBy(cls.type).filterStores(
                cls.fieldForLabel(", isAtLeastGold=", "Z"),
                "$EMOJI_UNLOCK->isAtLeastGold(Z)Z",
            )
        }
    }
}
