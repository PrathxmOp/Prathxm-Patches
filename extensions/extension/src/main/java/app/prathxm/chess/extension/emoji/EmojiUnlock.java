/*
 * Copyright 2026 PrathxmOp
 * https://github.com/PrathxmOp/Prathxm-Patches
 */

package app.prathxm.chess.extension.emoji;

import app.prathxm.chess.extension.Features;

/** Game chat & comments: every emoji/sticker can be selected and sent, including Gold+ ones. */
public final class EmojiUnlock {
    private EmojiUnlock() {}

    public static boolean enabled() {
        return Features.emojiUnlockPatched() && Features.isEnabled(Features.EMOJI_UNLOCK);
    }

    /** An Emoji's `premium` flag: false when unlocked. */
    public static boolean isPremium(boolean premium) {
        return premium && !enabled();
    }

    /** ChatSendView / TileRowsChat `isAtLeastGold` flag: true when unlocked. */
    public static boolean isAtLeastGold(boolean isAtLeastGold) {
        return isAtLeastGold || enabled();
    }
}
