package app.prathxm.chess.extension.settings;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import app.prathxm.chess.extension.Features;
import app.prathxm.chess.extension.arcade.ArcadePreview;
import app.prathxm.chess.extension.board.BoardColors;
import app.prathxm.chess.extension.board.Speech;
import app.prathxm.chess.extension.gamereview.GameReview;
import app.prathxm.chess.extension.home.HomeLayout;
import app.prathxm.chess.extension.home.HomeTabs;
import app.prathxm.chess.extension.lichesspuzzle.LichessPuzzles;
import app.prathxm.chess.extension.stockfish.Analysis;
import app.prathxm.chess.extension.theme.Accent;

/** Individual sub-pages rendered inside {@link MorpheSettingsActivity}. */
final class SettingsPages {
    private SettingsPages() {}

    static void renderAbout(MorpheSettingsActivity a) {
        String patchVersion = "";
        try {
            Class<?> bc = Class.forName("app.prathxm.chess.extension.BuildConfig");
            patchVersion = "v" + bc.getField("PATCH_VERSION").get(null);
        } catch (Throwable ignored) {
        }

        LinearLayout brand = a.card();
        brand.setPadding(a.dp(20), a.dp(20), a.dp(20), a.dp(20));
        brand.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView name = a.text("Prathxm Patches", 22, MorpheSettingsActivity.TEXT);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setGravity(Gravity.CENTER);
        brand.addView(name);

        if (!patchVersion.isEmpty()) {
            TextView ver = a.text(patchVersion + " · Chess.com 4.10.29", 12, a.contrast(a.accent));
            ver.setTypeface(Typeface.DEFAULT_BOLD);
            ver.setPadding(a.dp(12), a.dp(4), a.dp(12), a.dp(4));
            GradientDrawable pillBg = new GradientDrawable();
            pillBg.setColor(a.accent | 0xFF000000);
            pillBg.setCornerRadius(a.dp(12));
            ver.setBackground(pillBg);
            LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            vp.topMargin = a.dp(8);
            brand.addView(ver, vp);
        }

        TextView desc = a.text("Custom Morphe patches for Chess.com — ad-free experience, offline Stockfish 19 analysis, Lichess Puzzles, and UI customization.", 13, MorpheSettingsActivity.TEXT_SECONDARY);
        desc.setGravity(Gravity.CENTER);
        desc.setPadding(0, a.dp(12), 0, 0);
        brand.addView(desc);
        a.list.addView(brand, a.cardParams(8));

        addGesturesSection(a);

        a.list.addView(a.header("Links"));
        LinearLayout links = a.card();
        links.addView(urlRow(a, "GitHub Repository", "github.com/PrathxmOp/Prathxm-Patches", "https://github.com/PrathxmOp/Prathxm-Patches"));
        links.addView(a.divider(16));
        links.addView(urlRow(a, "Report an Issue", "Submit bugs or feature requests on GitHub", "https://github.com/PrathxmOp/Prathxm-Patches/issues/new"));
        links.addView(a.divider(16));
        links.addView(urlRow(a, "Morphe", "morphe.software", "https://morphe.software"));
        a.list.addView(links, a.cardParams());

        a.list.addView(a.header("Credits"));
        LinearLayout credits = a.card();
        credits.addView(infoRow(a, "PrathxmOp", "Original creator & maintainer (Base repo, Stockfish 19 NNUE, Crash Handler & Quick Menu)"));
        credits.addView(a.divider(16));
        credits.addView(infoRow(a, "ImNoammm", "Additional Chess.com patches & 4.10.29 updates (Board Colors, AMOLED, Accent, Arcade, Arrows & Custom Home) — GPL-3.0"));
        credits.addView(a.divider(16));
        credits.addView(infoRow(a, "MorpheApp", "Morphe Patcher & extension framework"));
        credits.addView(a.divider(16));
        credits.addView(infoRow(a, "Stockfish & Lichess", "Stockfish 19 NNUE engine & Lichess puzzle/review APIs"));
        a.list.addView(credits, a.cardParams());
    }

    /** Adds the top-bar gestures & shortcuts card to the current settings/welcome page. */
    private static void addGesturesSection(MorpheSettingsActivity a) {
        a.list.addView(a.header("Gestures & Shortcuts"));
        LinearLayout gestures = a.card();
        gestures.addView(infoRow(a, "Long-press top bar", "Opens the floating Quick Menu dialog on any screen"));
        if (Features.stockfishPatched()) {
            gestures.addView(a.divider(16));
            gestures.addView(infoRow(a, "Double-tap top bar", "Quickly hides or shows Stockfish arrows and eval bar"));
        }
        a.list.addView(gestures, a.cardParams());
    }

    static View infoRow(MorpheSettingsActivity a, String title, String subtitle) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(a.dp(16), a.dp(12), a.dp(16), a.dp(12));
        row.addView(a.texts(title, subtitle));
        return row;
    }

    static View urlRow(MorpheSettingsActivity a, String title, String subtitle, String url) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(a.dp(16), a.dp(12), a.dp(16), a.dp(12));
        row.setBackground(a.ripple());
        row.addView(a.texts(title, subtitle), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View chevron = a.icon("glyph_arrow_chevron_right", MorpheSettingsActivity.TEXT_SECONDARY);
        if (chevron == null) chevron = a.text("›", 22, MorpheSettingsActivity.TEXT_SECONDARY);
        row.addView(chevron, new LinearLayout.LayoutParams(a.dp(20), a.dp(20)));
        row.setOnClickListener(v -> {
            try {
                a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Throwable ignored) {
            }
        });
        return row;
    }


    static void renderHome(MorpheSettingsActivity a) {
        a.list.addView(a.header("Tiles"));
        LinearLayout tiles = a.card();
        a.list.addView(tiles, a.cardParams());
        List<String> order = HomeLayout.tileOrder();
        Set<String> hidden = HomeLayout.hiddenTiles();
        for (int i = 0; i < order.size(); i++) {
            String id = order.get(i);
            int index = i;
            if (i > 0) tiles.addView(a.divider(16));
            tiles.addView(a.reorderRow(HomeLayout.tileTitle(id), !hidden.contains(id),
                checked -> HomeLayout.setTileHidden(id, !checked),
                index > 0 ? () -> moveTile(a, order, index, -1) : null,
                index < order.size() - 1 ? () -> moveTile(a, order, index, 1) : null));
        }
        a.list.addView(a.header("Sections"));
        LinearLayout sections = a.card();
        a.list.addView(sections, a.cardParams());
        Set<String> hiddenSections = HomeLayout.hiddenSections();
        for (int i = 0; i < HomeLayout.SECTIONS.length; i++) {
            String id = HomeLayout.SECTIONS[i];
            if (i > 0) sections.addView(a.divider(16));
            sections.addView(a.switchRow(HomeLayout.SECTION_TITLES[i], null, !hiddenSections.contains(id),
                checked -> HomeLayout.setSectionHidden(id, !checked)));
        }
        a.list.addView(a.caption("Changes show when you go back to the Home screen. chess.com's own "
            + "Home settings (streak, Chess TV, recommendations) stay in its Settings."));
    }

    static void moveTile(MorpheSettingsActivity a, List<String> order, int index, int delta) {
        List<String> moved = new ArrayList<>(order);
        String id = moved.remove(index);
        moved.add(index + delta, id);
        HomeLayout.setTileOrder(moved);
        a.render();
    }

    static void renderTabs(MorpheSettingsActivity a) {
        a.list.addView(a.header("Between Home and More"));
        LinearLayout tabs = a.card();
        a.list.addView(tabs, a.cardParams());
        List<String> order = HomeTabs.order();
        List<String> shown = HomeTabs.shownTabs();
        for (int i = 0; i < order.size(); i++) {
            String name = order.get(i);
            int index = i;
            if (i > 0) tabs.addView(a.divider(16));
            tabs.addView(a.reorderRow(tabTitle(a, name), shown.contains(name),
                checked -> toggleTab(a, name, checked),
                index > 0 ? () -> moveTab(a, order, index, -1) : null,
                index < order.size() - 1 ? () -> moveTab(a, order, index, 1) : null));
        }
        a.list.addView(a.caption("Up to " + HomeTabs.MAX_MIDDLE_TABS + " tabs. Bots and Train are tabs "
            + "chess.com shows only in some experiments, and Openings appears only if chess.com offers it "
            + "to your account. The new bar shows after a restart."));
    }

    static String tabTitle(MorpheSettingsActivity a, String name) {
        int index = Arrays.asList(HomeTabs.TABS).indexOf(name);
        return index < 0 ? name : HomeTabs.TAB_TITLES[index];
    }

    static void toggleTab(MorpheSettingsActivity a, String name, boolean checked) {
        List<String> order = HomeTabs.order();
        List<String> shown = new ArrayList<>(HomeTabs.shownTabs());
        if (checked && !shown.contains(name)) {
            if (shown.size() >= HomeTabs.MAX_MIDDLE_TABS) {
                Toast.makeText(a, "Up to " + HomeTabs.MAX_MIDDLE_TABS + " tabs", Toast.LENGTH_SHORT).show();
                a.render();
                return;
            }
            shown.add(name);
        } else if (!checked) {
            shown.remove(name);
        }
        saveTabs(a, order, shown);
        a.restartNeeded();
    }

    static void moveTab(MorpheSettingsActivity a, List<String> order, int index, int delta) {
        List<String> moved = new ArrayList<>(order);
        String name = moved.remove(index);
        moved.add(index + delta, name);
        saveTabs(a, moved, HomeTabs.shownTabs());
        a.restartNeeded();
    }

    /** Shown tabs follow the order of the full a.list. */
    static void saveTabs(MorpheSettingsActivity a, List<String> order, List<String> shown) {
        List<String> ordered = new ArrayList<>();
        for (String name : order) if (shown.contains(name)) ordered.add(name);
        HomeTabs.save(order, ordered);
    }

    static void renderBoardColors(MorpheSettingsActivity a) {
        int dark = BoardColors.dark(), light = BoardColors.light();
        LinearLayout preview = a.card();
        preview.setPadding(a.dp(12), a.dp(12), a.dp(12), a.dp(12));
        preview.addView(a.boardPreview(dark, light), new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, a.dp(84)));
        a.list.addView(preview, a.cardParams(16));

        a.list.addView(a.header("chess.com colors"));
        List<View> presets = new ArrayList<>();
        for (String[] preset : BoardColors.PRESETS) {
            int presetDark = Color.parseColor(preset[1]), presetLight = Color.parseColor(preset[2]);
            boolean selected = presetDark == dark && presetLight == light;
            presets.add(a.choice(a.miniBoard(presetDark, presetLight, selected), 56, preset[0], selected, () -> {
                BoardColors.set(presetDark, presetLight);
                a.render();
            }));
        }
        a.list.addView(a.grid(4, presets), a.cardParams());

        a.list.addView(a.header("Your own"));
        LinearLayout custom = a.card();
        a.list.addView(custom, a.cardParams());
        custom.addView(a.colorRow("Light squares", light, color -> BoardColors.set(BoardColors.dark(), color)));
        custom.addView(a.divider(56));
        custom.addView(a.colorRow("Dark squares", dark, color -> BoardColors.set(color, BoardColors.light())));
        a.list.addView(a.caption("Every board uses these colors while Board colors is on. Boards already "
            + "open change when they next redraw."));
    }

    static void renderArcade(MorpheSettingsActivity a) {
        LinearLayout preview = a.card();
        preview.setPadding(a.dp(12), a.dp(12), a.dp(12), a.dp(12));
        preview.addView(new ArcadePreview(a), new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, a.dp(156)));
        a.list.addView(preview, a.cardParams(16));
        a.list.addView(a.caption("A light trail follows each move, the square lights up where the piece "
            + "lands and captures burst. In games, pieces also flash as you pick them up and drop "
            + "them, a king in check flashes and move hints are animated."));
        a.list.addView(a.caption("The effects are chess.com's own Arcade images from its website, "
            + "downloaded once and kept in the app."));
    }

    static void renderAccent(MorpheSettingsActivity a) {
        int chosen = Accent.color();
        LinearLayout preview = a.card();
        preview.setPadding(a.dp(16), a.dp(16), a.dp(16), a.dp(16));
        preview.addView(a.accentPreview(chosen));
        a.list.addView(preview, a.cardParams(16));

        a.list.addView(a.header("Colors"));
        List<View> presets = new ArrayList<>();
        for (String[] preset : Accent.PRESETS) {
            int color = Color.parseColor(preset[1]);
            boolean selected = (color | 0xFF000000) == (chosen | 0xFF000000);
            presets.add(a.choice(a.dot(color, selected), 44, preset[0], selected, () -> setAccent(a, color)));
        }
        a.list.addView(a.grid(5, presets), a.cardParams());

        a.list.addView(a.header("Your own"));
        LinearLayout custom = a.card();
        a.list.addView(custom, a.cardParams());
        custom.addView(a.colorRow("Accent color", chosen, c -> setAccent(a, c)));

        String note = "chess.com's green becomes this color, with its lighter and darker shades: "
            + "buttons, highlights, icons and text. It shows everywhere after a restart.";
        if (!Features.isEnabled(Features.ACCENT)) note = "Accent color is switched off on the main page. " + note;
        a.list.addView(a.caption(note));
    }

    static void setAccent(MorpheSettingsActivity a, int color) {
        Accent.setColor(color);
        a.restartNeeded();
    }

    static void renderStockfish(MorpheSettingsActivity a) {
        a.list.addView(a.header("Show"));
        LinearLayout show = a.card();
        a.list.addView(show, a.cardParams());
        show.addView(a.switchRow("Best-move arrows", "Blue arrows for Stockfish's best lines.", Analysis.arrows(),
            Analysis::setArrows));
        show.addView(a.divider(16));
        show.addView(a.switchRow("Eval bar", "Who's better, and by how much, on the board's left edge.", Analysis.bar(),
            Analysis::setBar));
        show.addView(a.divider(16));
        show.addView(a.switchRow("Hide opponent arrows", "Hide Stockfish arrows on the opponent's turn.",
            Analysis.hideOpponentArrows(), Analysis::setHideOpponentArrows));
        show.addView(a.divider(16));
        show.addView(a.switchRow("Opponent threat arrow", "Show the opponent's top threat in red when opponent arrows are hidden.",
            Analysis.threatArrow(), Analysis::setThreatArrow));
        show.addView(a.divider(16));
        show.addView(a.switchRow("Mate announcement", "Show a banner when a forced checkmate is found.",
            Analysis.mateAnnouncement(), Analysis::setMateAnnouncement));
        show.addView(a.divider(16));
        show.addView(a.switchRow("Speak coordinates", "Say the square name (e.g. e 4) whenever you tap a square.",
            Speech.speakCoordinates(), Speech::setSpeakCoordinates));
        show.addView(a.divider(16));
        show.addView(a.switchRow("Speak notation", "Speak played moves aloud (e.g. Knight f 3) to build notation memory.",
            Speech.speakNotation(), Speech::setSpeakNotation));

        a.list.addView(a.header("Lines"));
        a.list.addView(a.segments(new String[]{"1", "2", "3"}, Analysis.lines() - 1, index -> Analysis.setLines(index + 1)),
            a.cardParams());

        a.list.addView(a.header("Depth"));
        String[] depths = new String[Analysis.DEPTHS.length];
        for (int i = 0; i < depths.length; i++) depths[i] = Analysis.DEPTH_NAMES[i] + " (" + Analysis.DEPTHS[i] + ")";
        a.list.addView(a.segments(depths, Analysis.depthIndex(), Analysis::setDepthIndex), a.cardParams());

        a.list.addView(a.header("Stockfish Elo"));
        String[] sfLabels = new String[Analysis.SF_ELO_PRESETS.length];
        int sfIdx = Analysis.SF_ELO_PRESETS.length - 1;
        for (int i = 0; i < Analysis.SF_ELO_PRESETS.length; i++) {
            int v = Analysis.SF_ELO_PRESETS[i];
            sfLabels[i] = v >= Analysis.SF_ELO_MAX ? "Max" : String.valueOf(v);
            if (Math.abs(Analysis.stockfishElo() - v) <= 200) sfIdx = i;
        }
        a.list.addView(a.segments(sfLabels, sfIdx, idx -> Analysis.setStockfishElo(Analysis.SF_ELO_PRESETS[idx])),
            a.cardParams());

        a.list.addView(a.caption("Stockfish draws its arrows on finished games, the analysis boards, the game "
            + "explorer and Game Review; in a review by Lichess, on the moves Lichess didn't mark. Its eval "
            + "bar only shows where chess.com has none, so Game Review and the analysis board keep chess.com's "
            + "own. It never shows while a game is being played or in puzzles. Deeper searches take longer and "
            + "use more battery."));
    }

    static void renderGameReview(MorpheSettingsActivity a) {
        lichessMethodChoice(a);
        // Local Stockfish needs the engine, which comes with the Stockfish analysis patch.
        boolean stockfish = Features.stockfishPatched();
        if (stockfish) {
            reviewDepthChoice(a);
            a.list.addView(a.header("Local Stockfish engines"));
            a.list.addView(a.segments(new String[]{"Auto", "1", "2", "3", "4"}, GameReview.reviewEnginesSetting(),
                GameReview::setReviewEngines), a.cardParams());
            a.list.addView(a.caption("Stockfish 19 engines working on a review at once. More finish sooner but use "
                + "more memory and battery; Auto runs " + GameReview.reviewEngines(a) + " on this phone. "
                + "chess.com's own Game Review settings (Chess Engine, Analysis Depth) only change Review on "
                + "chess.com; its Torch Human engine only runs on chess.com's servers."));
        }

        a.list.addView(a.header("Saved reviews"));
        int saved = GameReview.savedReviews();
        if (saved > 0) {
            LinearLayout reviews = a.card();
            a.list.addView(reviews, a.cardParams());
            reviews.addView(a.actionRow("Delete saved reviews", saved == 1 ? "1 game" : saved + " games", () -> {
                GameReview.deleteSavedReviews();
                a.render();
            }));
        }
        a.list.addView(a.caption(stockfish
            ? "A game you review with Local Stockfish or Lichess's servers is saved on this phone and opens "
                + "straight away the next time. Choosing a deeper depth than it was saved with analyzes it again."
            : "A game you review with Lichess's servers is saved on this phone and opens straight away the next time."));
    }

    static void lichessMethodChoice(MorpheSettingsActivity a) {
        a.list.addView(a.header("Analyze with Lichess"));
        boolean board = GameReview.LICHESS_BOARD.equals(GameReview.lichessMethod());
        a.list.addView(a.segments(new String[]{"Lichess's servers", "Analysis board"}, board ? 1 : 0,
            index -> GameReview.setLichessMethod(index == 1 ? GameReview.LICHESS_BOARD : GameReview.LICHESS_SERVERS)),
            a.cardParams());
        a.list.addView(a.caption(board
            ? "Your game is imported to Lichess (no account needed) and opens on Lichess's own analysis "
                + "board inside the app, where Lichess's engine looks at it in your phone's browser."
            : "Lichess's servers analyze your game for your Lichess account and the review shows in "
                + "chess.com's own screen, with Lichess's marks. You log in to Lichess once. Lichess "
                + "allows 40 analyses a day."));
    }

    /** How hard Local Stockfish looks: each depth is a budget Lichess's own servers use. */
    static void reviewDepthChoice(MorpheSettingsActivity a) {
        a.list.addView(a.header("Local Stockfish depth"));
        int depth = GameReview.reviewDepthIndex();
        a.list.addView(a.segments(GameReview.REVIEW_DEPTH_NAMES, depth, GameReview::setReviewDepthIndex), a.cardParams());
        String[] meaning = {
            "The quickest: 100,000 positions a move.",
            "300,000 positions a move, as Lichess's own automatic analysis.",
            "1,000,000 positions a move, what Lichess spends when you ask it to analyze, so the numbers "
                + "match Analyze with Lichess. About three times as long as Standard.",
            "5,000,000 positions a move, the most. About five times as long as Deep.",
        };
        a.list.addView(a.caption(meaning[depth] + " Local Stockfish works offline on this phone. It judges moves "
            + "the Lichess way and marks the rest Best, Excellent or Good, as chess.com does."));
    }

    static void renderPuzzles(MorpheSettingsActivity a) {
        a.list.addView(a.header("Your rating"));
        LinearLayout rating = a.card();
        a.list.addView(rating, a.cardParams());
        TextView value = a.text(LichessPuzzles.ratingText(), 34, MorpheSettingsActivity.TEXT);
        value.setTypeface(Typeface.DEFAULT_BOLD);
        value.setPadding(a.dp(16), a.dp(14), a.dp(16), 0);
        rating.addView(value);
        TextView record = a.text(LichessPuzzles.solvedCount() + " solved, " + LichessPuzzles.failedCount() + " failed",
            13, MorpheSettingsActivity.TEXT_SECONDARY);
        record.setPadding(a.dp(16), a.dp(2), a.dp(16), a.dp(12));
        rating.addView(record);
        rating.addView(a.divider(16));
        rating.addView(a.actionRow("Reset rating", "Start over from 1500 and let it settle again, as on a new Lichess account.",
            () -> {
                LichessPuzzles.resetRating();
                a.render();
            }));

        a.list.addView(a.header("Puzzles"));
        int target = LichessPuzzles.targetRating();
        a.list.addView(a.segments(new String[]{"Match my rating", "Choose a rating"}, target > 0 ? 1 : 0,
            index -> LichessPuzzles.setTargetRating(index == 1 ? Math.max(target, LichessPuzzles.rating()) : 0)),
            a.cardParams());
        if (target > 0) a.list.addView(ratingSlider(a, target), a.cardParams(8));

        a.list.addView(a.header("Offline puzzles"));
        a.list.addView(offlinePuzzles(a), a.cardParams());
        a.list.addView(a.caption("Puzzles come from Lichess's open puzzle database and are solved offline in "
            + "chess.com's own puzzle screen. Your rating is worked out on this phone the way Lichess "
            + "rates puzzles (Glicko-2); a ? means it is still settling. Nothing is sent to chess.com."));
    }

    /** What is on the phone, a download's progress, or the packs to download. */
    static LinearLayout offlinePuzzles(MorpheSettingsActivity a) {
        LinearLayout offline = a.card();
        Integer progress = LichessPuzzles.downloadProgress();
        boolean deleting = LichessPuzzles.deleting();
        if (deleting) progress = -1;
        // Counted in the background: the page shows again once they are.
        int[] counts = progress == null ? LichessPuzzles.counts(a::render) : null;
        String status = deleting ? "Deleting…"
            : progress != null ? "Downloading…" + (progress >= 0 ? " " + progress + "%" : "")
            : counts == null ? "Counting the puzzles on this phone…"
            : counts[0] == 0 ? "None on this phone yet"
            : String.format(Locale.ROOT, "%,d puzzles on this phone, %,d solved", counts[0], counts[1]);
        TextView statusText = a.text(status, 15, MorpheSettingsActivity.TEXT);
        statusText.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(14));
        offline.addView(statusText);
        if (progress != null) {
            ProgressBar bar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
            bar.setIndeterminate(progress < 0);
            bar.setMax(100);
            bar.setProgress(Math.max(0, progress));
            bar.setProgressTintList(ColorStateList.valueOf(a.accent | 0xFF000000));
            bar.setIndeterminateTintList(ColorStateList.valueOf(a.accent | 0xFF000000));
            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            barParams.setMargins(a.dp(16), 0, a.dp(16), a.dp(14));
            offline.addView(bar, barParams);
            a.list.postDelayed(a::render, 500);
        } else {
            String[] names = LichessPuzzles.packNames();
            String[] sizes = LichessPuzzles.packSizes();
            for (int i = 0; i < names.length; i++) {
                int pack = i;
                offline.addView(a.divider(16));
                offline.addView(a.actionRow("Download " + names[i] + " puzzles", sizes[i], () -> {
                    LichessPuzzles.download(pack);
                    a.render();
                }));
            }
            if (counts != null && counts[0] > 0) {
                offline.addView(a.divider(16));
                offline.addView(a.actionRow("Delete puzzles", "Frees the space; your rating stays.", () -> {
                    LichessPuzzles.deletePuzzles(a::render);
                    a.render();
                }));
            }
        }
        return offline;
    }

    /** The welcome screens' steps, for the features this app was patched with. */
    static List<String> welcomeSteps(MorpheSettingsActivity a) {
        List<String> steps = new ArrayList<>();
        steps.add(MorpheSettingsActivity.WELCOME_THANKS);
        if (Features.gameReviewPatched()) steps.add(MorpheSettingsActivity.WELCOME_REVIEWS);
        if (Features.lichessPuzzlesPatched()) steps.add(MorpheSettingsActivity.WELCOME_PUZZLES);
        return steps;
    }

    static void renderWelcome(MorpheSettingsActivity a) {
        List<String> steps = welcomeSteps(a);
        a.welcomeStep = Math.max(0, Math.min(a.welcomeStep, steps.size() - 1));
        String step = steps.get(a.welcomeStep);
        if (steps.size() > 1) a.list.addView(stepDots(a, steps.size(), a.welcomeStep));
        if (MorpheSettingsActivity.WELCOME_THANKS.equals(step)) {
            try {
                ImageView appIcon = new ImageView(a);
                appIcon.setImageDrawable(a.getPackageManager().getApplicationIcon(a.getApplicationInfo()));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(a.dp(72), a.dp(72));
                params.setMargins(a.dp(28), a.dp(24), 0, 0);
                a.list.addView(appIcon, params);
            } catch (Throwable ignored) {
                // No icon to show.
            }
            a.list.addView(headline(a, "Thanks for patching!"));
            a.list.addView(lead(a, "Prathxm Patches is ready. Everything it adds is in More → Prathxm Patches, "
                + "where each part can be turned on or off and set up."));
            if (steps.size() > 1) a.list.addView(lead(a, "First, a couple of quick choices."));
            addGesturesSection(a);
        } else if (MorpheSettingsActivity.WELCOME_REVIEWS.equals(step)) {
            // What these screens show is what is used, so the Lichess method is set from the start.
            if (GameReview.lichessMethod() == null) GameReview.setLichessMethod(GameReview.LICHESS_SERVERS);
            a.list.addView(headline(a, "Game reviews"));
            if (Features.stockfishPatched()) {
                a.list.addView(lead(a, "Game Review asks who reviews each game: chess.com, Local Stockfish on this "
                    + "phone (offline) or Lichess (online). Local Stockfish and Lichess judge moves the Lichess way."));
                reviewDepthChoice(a);
            } else {
                a.list.addView(lead(a, "Game Review asks who reviews each game: chess.com or Lichess (online). Lichess's "
                    + "reviews show in chess.com's own screen, with Lichess's marks."));
            }
            lichessMethodChoice(a);
            a.list.addView(a.caption("You can change these any time in More → Prathxm Patches → Game Review."));
        } else {
            a.list.addView(headline(a, "Lichess puzzles"));
            a.list.addView(lead(a, "Puzzles from Lichess are solved offline in chess.com's own puzzle screen, with "
                + "a rating worked out on this phone. Download some now? You can also skip this."));
            a.list.addView(a.header("Offline puzzles"));
            a.list.addView(offlinePuzzles(a), a.cardParams());
            a.list.addView(a.caption("You can download more or delete them any time in More → Prathxm "
                + "Patches → Lichess Puzzles."));
        }
        boolean last = a.welcomeStep == steps.size() - 1;
        a.welcomeButton.setText(last ? "Done" : "Next");
        a.welcomeButton.setOnClickListener(view -> {
            if (last) {
                a.finish();
            } else {
                a.welcomeStep++;
                a.render();
            }
        });
    }

    /** Where the welcome screens are: a dot for each, the current one in the a.accent colour. */
    static View stepDots(MorpheSettingsActivity a, int count, int current) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, a.dp(8), 0, 0);
        for (int i = 0; i < count; i++) {
            View dot = new View(a);
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            shape.setColor(i == current ? a.accent | 0xFF000000 : a.lineColor);
            dot.setBackground(shape);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(a.dp(8), a.dp(8));
            params.setMargins(a.dp(4), 0, a.dp(4), 0);
            row.addView(dot, params);
        }
        return row;
    }

    static TextView headline(MorpheSettingsActivity a, String value) {
        TextView headline = a.text(value, 28, MorpheSettingsActivity.TEXT);
        headline.setTypeface(Typeface.DEFAULT_BOLD);
        headline.setPadding(a.dp(28), a.dp(20), a.dp(28), a.dp(6));
        return headline;
    }

    static TextView lead(MorpheSettingsActivity a, String value) {
        TextView lead = a.text(value, 16, MorpheSettingsActivity.TEXT_SECONDARY);
        lead.setPadding(a.dp(28), a.dp(8), a.dp(28), a.dp(4));
        lead.setLineSpacing(a.dp(2), 1f);
        return lead;
    }

    /** A rating picker for the puzzles, 400 to 3000 in steps of 25. */
    static View ratingSlider(MorpheSettingsActivity a, int rating) {
        LinearLayout row = a.card();
        row.setPadding(a.dp(16), a.dp(12), a.dp(16), a.dp(12));
        TextView label = a.text("Puzzles near " + rating, 15, MorpheSettingsActivity.TEXT);
        row.addView(label);
        SeekBar slider = new SeekBar(a);
        slider.setMax((3000 - 400) / 25);
        slider.setProgress((Math.max(400, Math.min(3000, rating)) - 400) / 25);
        slider.setProgressTintList(ColorStateList.valueOf(a.accent | 0xFF000000));
        slider.setThumbTintList(ColorStateList.valueOf(a.accent | 0xFF000000));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                label.setText("Puzzles near " + (400 + value * 25));
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                LichessPuzzles.setTargetRating(400 + bar.getProgress() * 25);
            }
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = a.dp(8);
        row.addView(slider, params);
        return row;
    }

}
