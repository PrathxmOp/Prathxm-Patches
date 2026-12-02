package app.prathxm.chess.extension.board;

import app.prathxm.chess.extension.Features;
import app.prathxm.chess.extension.arrows.Arrows;

/** Draws subtle algebraic coordinates (a1–h8) in the corner of every square for notation & blindfold training. */
public final class Coordinates {
    private Coordinates() {}

    public static boolean enabled() {
        return Features.coordinatesPatched() && Features.isEnabled(Features.COORDINATES);
    }

    public static void setEnabled(boolean on) {
        Features.setEnabled(Features.COORDINATES, on);
        Arrows.invalidateAll();
    }
}
