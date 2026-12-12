package app.prathxm.chess.extension;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** A feature shows in Prathxm Patches only when its patch was applied, which makes its marker below return true. */
public final class Features {
    public static final String LIMIT_TOASTS = "limit_toasts";
    public static final String SHORT_TIME_CONTROLS = "short_time_controls";
    public static final String HIDE_PREMIUM = "hide_premium";
    public static final String CUSTOM_HOME = "custom_home";
    public static final String CUSTOM_TABS = "custom_tabs";
    public static final String ARCADE = "arcade";
    public static final String ARROWS = "arrows";
    public static final String BOARD_COLORS = "board_colors";
    public static final String AMOLED = "amoled";
    public static final String ACCENT = "accent";
    public static final String NO_ADS = "no_ads";
    public static final String NO_RATING_PROMPTS = "no_rating_prompts";
    public static final String STOCKFISH = "stockfish";
    public static final String LICHESS_PUZZLES = "lichess_puzzles";
    public static final String BOT_UNLOCK = "bot_unlock";
    public static final String EMOJI_UNLOCK = "emoji_unlock";
    public static final String UNLIMITED_COACH = "unlimited_coach";
    public static final String PREMIUM_UNLOCK = "premium_unlock";
    public static final String GAME_REVIEW = "game_review";
    public static final String CUSTOM_TITLES = "custom_titles";
    public static final String BLINDFOLD = "blindfold";
    public static final String KEEP_SCREEN_ON = "keep_screen_on";
    public static final String COORDINATES = "coordinates";

    public static final String PAGE_HOME = "home";
    public static final String PAGE_TABS = "tabs";
    public static final String PAGE_BOARD_COLORS = "board_colors";
    public static final String PAGE_ARCADE = "arcade";
    public static final String PAGE_ACCENT = "accent";
    public static final String PAGE_STOCKFISH = "stockfish";
    public static final String PAGE_PUZZLES = "lichess_puzzles";
    public static final String PAGE_GAME_REVIEW = "game_review";
    /** The screens shown the first time the patched app opens. */
    public static final String PAGE_WELCOME = "welcome";

    public static final String[] SECTIONS = {"Board", "Look", "Games", "Less clutter"};

    private static final String PREFERENCES = "morphe_chesscom";

    /** java.util.function needs API 24; the extension supports 23. */
    interface Marker {
        boolean patched();
    }

    public static final class Feature {
        public final String id;
        public final String title;
        public final String summary;
        public final String page;
        public final String section;
        public final String icon;
        private final Marker marker;

        Feature(String id, String section, String icon, String title, String summary, String page, Marker marker) {
            this.id = id;
            this.section = section;
            this.icon = icon;
            this.title = title;
            this.summary = summary;
            this.page = page;
            this.marker = marker;
        }

        public boolean isPatched() {
            return marker.patched();
        }
    }

    private static final Feature[] ALL = {
        new Feature(ARCADE, "Board", "glyph_element_spark_trio", "Arcade animations",
            "The website's Arcade piece animations: light trails, bursts when a piece is picked up, "
                + "dropped or captured, a flash on check and animated move hints.",
            PAGE_ARCADE, Features::arcadePatched),
        new Feature(BOARD_COLORS, "Board", "glyph_board_simple_brush", "Board colors",
            "Your own light and dark square colors on every board, or one of chess.com's color themes.",
            PAGE_BOARD_COLORS, Features::boardColorsPatched),
        new Feature(ARROWS, "Board", "glyph_arrow_line_diagonal_top_right", "Arrows in games",
            "An Arrows button in games: while it is on, dragging on the board draws an arrow and "
                + "tapping marks a square, instead of moving pieces. Clear removes them.",
            null, Features::arrowsPatched),
        new Feature(AMOLED, "Look", "glyph_circle_fill_contrast", "AMOLED black",
            "Pure black backgrounds instead of chess.com's dark gray. Restart the app after switching it.",
            null, Features::amoledPatched),
        new Feature(ACCENT, "Look", "glyph_element_droplet", "Accent color",
            "Your own color in place of chess.com's green: buttons, highlights, icons and text. "
                + "Restart the app after changing it.",
            PAGE_ACCENT, Features::accentPatched),
        new Feature(CUSTOM_HOME, "Look", "glyph_dots_grid_3x3", "Home screen",
            "Choose which tiles and sections the Home screen shows, and the order of the tiles.",
            PAGE_HOME, Features::customHomePatched),
        new Feature(CUSTOM_TABS, "Look", "glyph_layout_list_bullet", "Bottom bar",
            "Choose the tabs between Home and More, and their order.",
            PAGE_TABS, Features::customTabsPatched),
        new Feature(CUSTOM_TITLES, "Look", "glyph_membership_tier_diamond", "Custom titles",
            "Applies custom chess titles (GM, IM, BM, etc.) and verified badges from the remote database.",
            null, Features::customTitlesPatched),
        new Feature(SHORT_TIME_CONTROLS, "Games", "glyph_board_simple_badge_clock", "Time controls under a minute",
            "The custom time slider goes below one minute: 10, 15, 20, 30 and 45 seconds, with or "
                + "without increment.",
            null, Features::shortTimeControlsPatched),
        new Feature(STOCKFISH, "Games", "glyph_device_chip", "Stockfish analysis",
            "Stockfish 19 offline: 3-color MultiPV arrows and eval bar on analysis boards, bot games, "
                + "archived games, game explorer and Game Review. Long-press or double-tap the top bar.",
            PAGE_STOCKFISH, Features::stockfishPatched),
        new Feature(LICHESS_PUZZLES, "Games", "glyph_game_type_puzzle", "Lichess Puzzles",
            "Puzzles from Lichess is the Puzzles tab's big button: Lichess's puzzles in chess.com's "
                + "own puzzle screen, rated on your phone the way Lichess rates them.",
            PAGE_PUZZLES, Features::lichessPuzzlesPatched),
        new Feature(BOT_UNLOCK, "Games", "glyph_device_computer_versus", "Unlock all bots",
            "Every bot in Versus Bots can be played, including ones only Premium members may play.",
            null, Features::botUnlockPatched),
        new Feature(EMOJI_UNLOCK, "Games", "glyph_message_bubble_fill_pair", "Unlock chat emojis",
            "Every emoji and sticker in game chat and comments can be used, including ones only Gold+ members may send.",
            null, Features::emojiUnlockPatched),
        new Feature(UNLIMITED_COACH, "Games", "glyph_game_lesson_student", "Unlimited Play Coach",
            "Removes the one-free-game-per-day limit on Play Coach, a bot-only practice mode.",
            null, Features::unlimitedCoachPatched),
        new Feature(PREMIUM_UNLOCK, "Games", "glyph_membership_tier_diamond", "Unlock Premium content",
            "The app's own premium-tier check always answers with the top tier, so content gated "
                + "on it treats the account as a member. The server still decides what you may "
                + "actually play online.",
            null, Features::premiumUnlockPatched),
        new Feature(GAME_REVIEW, "Games", "glyph_board_analysis", "Unlimited Game Review",
            "Game Review asks who reviews: chess.com, Lichess's servers (with your Lichess account) or, "
                + "with Stockfish analysis, Stockfish on your phone. The phone and Lichess both judge moves "
                + "the Lichess way: ?! ? ??, accuracy and centipawn loss. The phone also marks the moves "
                + "Lichess leaves unmarked Best, Excellent or Good, as chess.com does. Reviews are saved, so a game opens "
                + "straight away the next time.",
            PAGE_GAME_REVIEW, Features::gameReviewPatched),
        new Feature(LIMIT_TOASTS, "Less clutter", "glyph_message_bubble_fill_pair", "Limits as toasts",
            "When you reach a free limit (Game Review, puzzles, lessons, drills…) a short toast says "
                + "so instead of a full-screen Premium offer. Promotional pop-ups are not shown.",
            null, Features::limitToastsPatched),
        new Feature(HIDE_PREMIUM, "Less clutter", "glyph_game_suit_diamonds", "Hide Premium-only content",
            "Bots only Premium members can play are not listed, and the Premium diamond, banners, "
                + "Membership and Upgrade rows are gone. Free accounts see exactly what they can use.",
            null, Features::hidePremiumPatched),
        new Feature(NO_ADS, "Less clutter", "glyph_circle_block_megaphone", "No ads",
            "Banner, full-screen and game-over ads are not loaded or shown, as for members, and "
                + "neither are their Remove Ads links. Restart the app after switching it.",
            null, Features::noAdsPatched),
        new Feature(NO_RATING_PROMPTS, "Less clutter", "glyph_element_star_hollow", "No rating prompts",
            "The app doesn't ask you to rate it on Google Play.",
            null, Features::noRatingPromptsPatched),
        new Feature(BLINDFOLD, "Board", "glyph_board_simple_brush", "Blindfold mode",
            "Hides all pieces on the board while keeping squares, coordinates, highlights and moves active.",
            null, Features::blindfoldPatched),
        new Feature(KEEP_SCREEN_ON, "Games", "glyph_board_simple_badge_clock", "Keep screen on",
            "Keeps the screen awake whenever Chess.com is open.",
            null, Features::keepScreenOnPatched),
        new Feature(COORDINATES, "Board", "glyph_board_simple_brush", "All-square coordinates",
            "Shows subtle a1–h8 notation on every square of the board.",
            null, Features::coordinatesPatched),
    };

    private Features() {}

    // Patch markers: the matching patch replaces each body with "return true".
    public static boolean limitToastsPatched() { return false; }
    public static boolean shortTimeControlsPatched() { return false; }
    public static boolean hidePremiumPatched() { return false; }
    public static boolean customHomePatched() { return false; }
    public static boolean customTabsPatched() { return false; }
    public static boolean arcadePatched() { return false; }
    public static boolean arrowsPatched() { return false; }
    public static boolean boardColorsPatched() { return false; }
    public static boolean amoledPatched() { return false; }
    public static boolean accentPatched() { return false; }
    public static boolean noAdsPatched() { return false; }
    public static boolean noRatingPromptsPatched() { return false; }
    public static boolean stockfishPatched() { return false; }
    public static boolean lichessPuzzlesPatched() { return false; }
    public static boolean botUnlockPatched() { return false; }
    public static boolean emojiUnlockPatched() { return false; }
    public static boolean unlimitedCoachPatched() { return false; }
    public static boolean premiumUnlockPatched() { return false; }
    public static boolean gameReviewPatched() { return false; }
    public static boolean customTitlesPatched() { return false; }
    public static boolean blindfoldPatched() { return false; }
    public static boolean keepScreenOnPatched() { return false; }
    public static boolean coordinatesPatched() { return false; }

    public static List<Feature> patched() {
        List<Feature> list = new ArrayList<>();
        for (Feature feature : ALL) if (feature.isPatched()) list.add(feature);
        return list;
    }

    public static boolean isEnabled(String id) {
        boolean defaultValue = !BLINDFOLD.equals(id) && !COORDINATES.equals(id);
        SharedPreferences preferences = preferences();
        return preferences == null ? defaultValue : preferences.getBoolean(id, defaultValue);
    }

    public static void setEnabled(String id, boolean enabled) {
        SharedPreferences preferences = preferences();
        if (preferences != null) preferences.edit().putBoolean(id, enabled).apply();
    }

    private static SharedPreferences preferences;

    /** The bundle's own preferences inside the app; null before the app has started. */
    public static SharedPreferences preferences() {
        if (preferences == null) {
            Context context = Utils.context();
            if (context != null) preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        }
        return preferences;
    }
}
