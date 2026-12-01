package app.prathxm.chess.extension.misc;

import app.prathxm.chess.extension.Features;

public final class RatingPrompts {
    private RatingPrompts() {}

    /** False while No rating prompts is on: the app then never decides to ask. */
    public static boolean allowed() {
        return !(Features.noRatingPromptsPatched() && Features.isEnabled(Features.NO_RATING_PROMPTS));
    }
}
