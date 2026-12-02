package app.prathxm.chess.extension.misc;

import app.prathxm.chess.extension.Features;

/** Hides player and opponent ratings during live games. */
public final class ZenMode {
    private ZenMode() {}

    public static boolean enabled() {
        return Features.zenModePatched() && Features.isEnabled(Features.ZEN_MODE);
    }

    public static void setEnabled(boolean on) {
        Features.setEnabled(Features.ZEN_MODE, on);
    }
}
