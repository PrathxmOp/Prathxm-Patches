package app.prathxm.chess.extension.settings;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedDispatcher;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import app.prathxm.chess.extension.Features;
import app.prathxm.chess.extension.Utils;
import app.prathxm.chess.extension.arcade.ArcadePreview;
import app.prathxm.chess.extension.board.BoardColors;
import app.prathxm.chess.extension.gamereview.GameReview;
import app.prathxm.chess.extension.home.HomeLayout;
import app.prathxm.chess.extension.home.HomeTabs;
import app.prathxm.chess.extension.lichesspuzzle.LichessPuzzles;
import app.prathxm.chess.extension.stockfish.Analysis;
import app.prathxm.chess.extension.theme.Accent;
import app.prathxm.chess.extension.theme.Amoled;

/**
 * The Prathxm Patches screens, built in code in chess.com's dark settings style. Features with
 * options open their own page (Intent extra {@link #EXTRA_PAGE}).
 */
public final class MorpheSettingsActivity extends Activity {
    public static final String EXTRA_PAGE = "morphe_page";

    private static final String TITLE = "Prathxm Patches";
    private static final int TEXT = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFFB4B2B0;
    /** Features that take effect when the app starts. */
    private static final List<String> NEED_RESTART = Arrays.asList(
        Features.AMOLED, Features.ACCENT, Features.NO_ADS, Features.CUSTOM_TABS);

    /** A change waits for the app to restart; kept across these screens until it does. */
    private static boolean restartPending;

    private int backgroundColor, cardColor, lineColor, accent;
    private String page;
    private LinearLayout root, bar, list;
    private View restartBar;
    private TextView restartButton;
    private ValueAnimator glow;
    /** The welcome screens: which one is showing, and the button that goes on. */
    private int welcomeStep;
    private LinearLayout welcomeBar;
    private TextView welcomeButton;
    private static final String WELCOME_THANKS = "thanks", WELCOME_REVIEWS = "reviews", WELCOME_PUZZLES = "puzzles";
    private static final String PAGE_ABOUT = "about";
    private String selectedSection = "All";
    private String searchQuery = "";
    private boolean searchVisible = false;
    private boolean tipDismissed = false;
    private LinearLayout searchBar;
    private EditText searchInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        page = getIntent().getStringExtra(EXTRA_PAGE);
        if (savedInstanceState != null) welcomeStep = savedInstanceState.getInt("welcome_step");

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        bar = toolbar(title());
        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));

        searchBar = buildSearchBar();
        searchBar.setVisibility(View.GONE);
        root.addView(searchBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, 0, 0, dp(16));
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        welcomeBar = new LinearLayout(this);
        welcomeBar.setPadding(dp(16), dp(10), dp(16), dp(14));
        welcomeButton = text("", 16, TEXT);
        welcomeButton.setTypeface(Typeface.DEFAULT_BOLD);
        welcomeButton.setGravity(Gravity.CENTER);
        welcomeButton.setPadding(0, dp(14), 0, dp(14));
        welcomeBar.addView(welcomeButton, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(welcomeBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));

        restartBar = restartBar();
        root.addView(restartBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));

        // The app targets an SDK where activities draw edge to edge: keep content off the bars.
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            int top;
            int bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                top = bars.top;
                bottom = bars.bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            bar.setPadding(bar.getPaddingLeft(), top, bar.getPaddingRight(), 0);
            root.setPadding(0, 0, 0, bottom);
            return insets;
        });
        setContentView(root);
        // The system back goes a welcome screen back too (Android 13 and later; before that it closes them).
        if (Features.PAGE_WELCOME.equals(page) && Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                this::goBack);
        }
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
        if (glow != null) glow.resume();
    }

    @Override
    protected void onPause() {
        if (glow != null) glow.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (glow != null) glow.cancel();
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("welcome_step", welcomeStep);
    }

    /** Back: a screen back on the welcome screens, otherwise this page closes. */
    private void goBack() {
        if (Features.PAGE_WELCOME.equals(page) && welcomeStep > 0) {
            welcomeStep--;
            render();
        } else {
            finish();
        }
    }

    private String title() {
        if (Features.PAGE_HOME.equals(page)) return "Home screen";
        if (Features.PAGE_TABS.equals(page)) return "Bottom bar";
        if (Features.PAGE_BOARD_COLORS.equals(page)) return "Board colors";
        if (Features.PAGE_ARCADE.equals(page)) return "Arcade animations";
        if (Features.PAGE_ACCENT.equals(page)) return "Accent color";
        if (Features.PAGE_STOCKFISH.equals(page)) return "Stockfish analysis";
        if (Features.PAGE_PUZZLES.equals(page)) return "Lichess Puzzles";
        if (Features.PAGE_GAME_REVIEW.equals(page)) return "Game Review";
        if (Features.PAGE_WELCOME.equals(page)) return "Welcome";
        if (PAGE_ABOUT.equals(page)) return "About";
        return TITLE;
    }

    private void render() {
        if (list == null) return;
        boolean amoled = Amoled.enabled();
        backgroundColor = amoled ? 0xFF000000 : 0xFF262421;
        cardColor = amoled ? 0xFF161616 : 0xFF312E2B;
        lineColor = amoled ? 0xFF262626 : 0xFF3C3A37;
        accent = Accent.current();
        root.setBackgroundColor(backgroundColor);
        bar.setBackgroundColor(backgroundColor);
        restartBar.setBackgroundColor(cardColor);
        restartBar.setVisibility(restartPending ? View.VISIBLE : View.GONE);
        welcomeBar.setBackgroundColor(backgroundColor);
        welcomeBar.setVisibility(Features.PAGE_WELCOME.equals(page) ? View.VISIBLE : View.GONE);
        GradientDrawable next = new GradientDrawable();
        next.setColor(accent | 0xFF000000);
        next.setCornerRadius(dp(14));
        welcomeButton.setBackground(next);
        welcomeButton.setTextColor(contrast(accent));
        GradientDrawable button = new GradientDrawable();
        button.setColor(accent | 0xFF000000);
        button.setCornerRadius(dp(18));
        restartButton.setBackground(button);
        restartButton.setTextColor(contrast(accent));
        getWindow().setStatusBarColor(backgroundColor);
        getWindow().setNavigationBarColor(restartPending ? cardColor : backgroundColor);

        list.removeAllViews();
        if (Features.PAGE_HOME.equals(page)) renderHome();
        else if (Features.PAGE_TABS.equals(page)) renderTabs();
        else if (Features.PAGE_BOARD_COLORS.equals(page)) renderBoardColors();
        else if (Features.PAGE_ARCADE.equals(page)) renderArcade();
        else if (Features.PAGE_ACCENT.equals(page)) renderAccent();
        else if (Features.PAGE_STOCKFISH.equals(page)) renderStockfish();
        else if (Features.PAGE_PUZZLES.equals(page)) renderPuzzles();
        else if (Features.PAGE_GAME_REVIEW.equals(page)) renderGameReview();
        else if (Features.PAGE_WELCOME.equals(page)) renderWelcome();
        else if (PAGE_ABOUT.equals(page)) renderAbout();
        else renderMain();
    }

    private void open(String target) {
        startActivity(new Intent(this, MorpheSettingsActivity.class).putExtra(EXTRA_PAGE, target));
    }

    private void restartNeeded() {
        restartPending = true;
        render();
    }

    /** Starts the app afresh, as Settings would after a force stop. */
    private void restartApp() {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(getPackageName());
            if (launch == null || launch.getComponent() == null) return;
            Intent restart = Intent.makeRestartActivityTask(launch.getComponent());
            restart.setPackage(getPackageName());
            startActivity(restart);
            Runtime.getRuntime().exit(0);
        } catch (Throwable throwable) {
            Utils.logError("Restart failed", throwable);
        }
    }

    private void renderMain() {
        List<Features.Feature> features = Features.patched();
        if (features.isEmpty()) {
            list.addView(caption("No features were selected when this app was patched."));
            return;
        }
        list.addView(heroCard(features), cardParams(8));
        list.addView(chipBar(features));

        String q = searchQuery.trim().toLowerCase(Locale.ROOT);
        for (String section : Features.SECTIONS) {
            if (!"All".equals(selectedSection) && !section.equals(selectedSection)) continue;
            LinearLayout group = null;
            for (Features.Feature feature : features) {
                if (!section.equals(feature.section)) continue;
                if (!q.isEmpty()) {
                    String t = feature.title == null ? "" : feature.title.toLowerCase(Locale.ROOT);
                    String s = feature.summary == null ? "" : feature.summary.toLowerCase(Locale.ROOT);
                    if (!t.contains(q) && !s.contains(q)) continue;
                }
                if (group == null) {
                    list.addView(header(section));
                    group = card();
                    list.addView(group, cardParams());
                } else {
                    group.addView(divider(72));
                }
                group.addView(featureRow(feature));
            }
        }
        list.addView(aboutEntryCard(), cardParams(16));
        list.addView(caption("Only the features selected when the app was patched are listed."));

        list.addView(header("Diagnostics"));
        LinearLayout diag = card();
        diag.addView(actionRow("Force Crash", "Test crash handler screen", () -> {
            throw new RuntimeException("Test crash triggered from Prathxm Patches settings");
        }));
        list.addView(diag, cardParams());
    }

    private LinearLayout aboutEntryCard() {
        LinearLayout card = card();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        row.setBackground(ripple());

        View badge = iconBadge("glyph_info", accent);
        row.addView(badge);

        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.setMarginStart(dp(14));
        row.addView(texts("About Prathxm Patches", "Version, shortcuts, links & credits"), tp);

        View chevron = icon("glyph_arrow_chevron_right", TEXT_SECONDARY);
        if (chevron == null) chevron = text("›", 22, TEXT_SECONDARY);
        row.addView(chevron, new LinearLayout.LayoutParams(dp(20), dp(20)));

        row.setOnClickListener(v -> open(PAGE_ABOUT));
        card.addView(row);
        return card;
    }

    private void renderAbout() {
        String patchVersion = "";
        try {
            Class<?> bc = Class.forName("app.prathxm.chess.extension.BuildConfig");
            patchVersion = "v" + bc.getField("PATCH_VERSION").get(null);
        } catch (Throwable ignored) {
        }

        LinearLayout brand = card();
        brand.setPadding(dp(20), dp(20), dp(20), dp(20));
        brand.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView name = text("Prathxm Patches", 22, TEXT);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setGravity(Gravity.CENTER);
        brand.addView(name);

        if (!patchVersion.isEmpty()) {
            TextView ver = text(patchVersion + " · Chess.com 4.10.29", 12, contrast(accent));
            ver.setTypeface(Typeface.DEFAULT_BOLD);
            ver.setPadding(dp(12), dp(4), dp(12), dp(4));
            GradientDrawable pillBg = new GradientDrawable();
            pillBg.setColor(accent | 0xFF000000);
            pillBg.setCornerRadius(dp(12));
            ver.setBackground(pillBg);
            LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            vp.topMargin = dp(8);
            brand.addView(ver, vp);
        }

        TextView desc = text("Custom Morphe patches for Chess.com — ad-free experience, offline Stockfish 19 analysis, Lichess Puzzles, and UI customization.", 13, TEXT_SECONDARY);
        desc.setGravity(Gravity.CENTER);
        desc.setPadding(0, dp(12), 0, 0);
        brand.addView(desc);
        list.addView(brand, cardParams(8));

        list.addView(header("Gestures & Shortcuts"));
        LinearLayout gestures = card();
        gestures.addView(infoRow("Long-press top bar", "Opens the floating Quick Menu dialog on any screen"));
        gestures.addView(divider(16));
        gestures.addView(infoRow("Double-tap top bar", "Quickly hides or shows Stockfish arrows and eval bar"));
        list.addView(gestures, cardParams());

        list.addView(header("Links"));
        LinearLayout links = card();
        links.addView(urlRow("GitHub Repository", "github.com/PrathxmOp/Prathxm-Patches", "https://github.com/PrathxmOp/Prathxm-Patches"));
        links.addView(divider(16));
        links.addView(urlRow("Report an Issue", "Submit bugs or feature requests on GitHub", "https://github.com/PrathxmOp/Prathxm-Patches/issues/new"));
        links.addView(divider(16));
        links.addView(urlRow("Morphe", "morphe.software", "https://morphe.software"));
        list.addView(links, cardParams());

        list.addView(header("Credits"));
        LinearLayout credits = card();
        credits.addView(infoRow("PrathxmOp", "Original creator & maintainer (Base repo, Stockfish 19 NNUE, Crash Handler & Quick Menu)"));
        credits.addView(divider(16));
        credits.addView(infoRow("ImNoammm", "Additional Chess.com patches & 4.10.29 updates (Board Colors, AMOLED, Accent, Arcade, Arrows & Custom Home) — GPL-3.0"));
        credits.addView(divider(16));
        credits.addView(infoRow("MorpheApp", "Morphe Patcher & extension framework"));
        credits.addView(divider(16));
        credits.addView(infoRow("Stockfish & Lichess", "Stockfish 19 NNUE engine & Lichess puzzle/review APIs"));
        list.addView(credits, cardParams());
    }

    private View infoRow(String title, String subtitle) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        row.addView(texts(title, subtitle));
        return row;
    }

    private View urlRow(String title, String subtitle, String url) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        row.setBackground(ripple());
        row.addView(texts(title, subtitle), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View chevron = icon("glyph_arrow_chevron_right", TEXT_SECONDARY);
        if (chevron == null) chevron = text("›", 22, TEXT_SECONDARY);
        row.addView(chevron, new LinearLayout.LayoutParams(dp(20), dp(20)));
        row.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Throwable ignored) {
            }
        });
        return row;
    }

    private View iconBadge(String iconName, int tint) {
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor((tint & 0x00FFFFFF) | 0x22000000);
        bg.setCornerRadius(dp(10));
        box.setBackground(bg);
        box.setLayoutParams(new LinearLayout.LayoutParams(dp(36), dp(36)));
        View ic = icon(iconName, tint);
        if (ic != null) {
            box.addView(ic, new LinearLayout.LayoutParams(dp(20), dp(20)));
        } else {
            TextView fallback = text("★", 16, tint);
            fallback.setGravity(Gravity.CENTER);
            box.addView(fallback);
        }
        return box;
    }

    private LinearLayout heroCard(List<Features.Feature> features) {
        int activeCount = 0;
        for (Features.Feature f : features) {
            if (Features.isEnabled(f.id)) activeCount++;
        }

        String patchVersion = "";
        try {
            Class<?> bc = Class.forName("app.prathxm.chess.extension.BuildConfig");
            patchVersion = "v" + bc.getField("PATCH_VERSION").get(null);
        } catch (Throwable ignored) {
        }

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setClipToOutline(true);

        GradientDrawable baseBg = new GradientDrawable();
        baseBg.setColor(cardColor);
        baseBg.setCornerRadius(dp(20));
        baseBg.setStroke(Math.max(1, dp(1)), lineColor);

        Drawable checkerBg = new Drawable() {
            private final Paint paint = new Paint();
            @Override
            public void draw(Canvas canvas) {
                android.graphics.Rect b = getBounds();
                int sq = dp(16);
                int startX = b.width() / 3;
                for (int y = b.top; y < b.bottom; y += sq) {
                    int row = (y - b.top) / sq;
                    for (int x = startX; x < b.right; x += sq) {
                        int col = (x - startX) / sq;
                        if (((row + col) & 1) == 0) {
                            float t = (float) (x - startX) / Math.max(1, b.width() - startX);
                            int alpha = Math.round(14 * Math.min(1f, t * 1.4f));
                            paint.setColor((alpha << 24) | 0xFFFFFF);
                            canvas.drawRect(x, y, Math.min(x + sq, b.right), Math.min(y + sq, b.bottom), paint);
                        }
                    }
                }
            }
            @Override public void setAlpha(int alpha) {}
            @Override public void setColorFilter(android.graphics.ColorFilter cf) {}
            @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
        };
        hero.setBackground(new LayerDrawable(new Drawable[]{baseBg, checkerBg}));
        hero.setPadding(dp(18), dp(16), dp(18), dp(14));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.TOP);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView label = text("PATCH STATUS", 11, TEXT_SECONDARY);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setLetterSpacing(0.08f);
        titleCol.addView(label);

        TextView status = text(activeCount + " of " + features.size() + " patches active", 20, TEXT);
        status.setTypeface(Typeface.DEFAULT_BOLD);
        status.setPadding(0, dp(4), dp(12), 0);
        titleCol.addView(status);
        topRow.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (!patchVersion.isEmpty()) {
            TextView pill = text(patchVersion, 12, contrast(accent));
            pill.setTypeface(Typeface.DEFAULT_BOLD);
            pill.setPadding(dp(12), dp(5), dp(12), dp(5));
            GradientDrawable pillBg = new GradientDrawable();
            pillBg.setColor(accent | 0xFF000000);
            pillBg.setCornerRadius(dp(14));
            pill.setBackground(pillBg);
            topRow.addView(pill);
        }
        hero.addView(topRow);

        // Progress bar
        LinearLayout track = new LinearLayout(this);
        track.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable trackBg = new GradientDrawable();
        trackBg.setColor(0xFF2C2C2E);
        trackBg.setCornerRadius(dp(3));
        track.setBackground(trackBg);
        LinearLayout.LayoutParams trackLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(5));
        trackLp.setMargins(0, dp(14), 0, 0);
        View fill = new View(this);
        GradientDrawable fillBg = new GradientDrawable();
        fillBg.setColor(accent | 0xFF000000);
        fillBg.setCornerRadius(dp(3));
        fill.setBackground(fillBg);
        float ratio = features.isEmpty() ? 0f : (float) activeCount / features.size();
        track.addView(fill, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, Math.max(0.02f, ratio)));
        if (ratio < 1f) {
            View rest = new View(this);
            track.addView(rest, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f - ratio));
        }
        hero.addView(track, trackLp);

        if (!tipDismissed) {
            View sep = new View(this);
            sep.setBackgroundColor(lineColor);
            LinearLayout.LayoutParams sepLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
            sepLp.setMargins(0, dp(14), 0, dp(10));
            hero.addView(sep, sepLp);

            LinearLayout tipRow = new LinearLayout(this);
            tipRow.setOrientation(LinearLayout.HORIZONTAL);
            tipRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView infoDot = text("ⓘ", 15, accent | 0xFF000000);
            infoDot.setPadding(0, 0, dp(8), 0);
            tipRow.addView(infoDot);

            TextView tip = text("Tip: Long-press the top bar anywhere to open quick menu", 12, TEXT_SECONDARY);
            tip.setSingleLine(true);
            tip.setEllipsize(TextUtils.TruncateAt.END);
            tipRow.addView(tip, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView closeTip = text("✕", 13, TEXT_SECONDARY);
            closeTip.setPadding(dp(10), dp(2), dp(2), dp(2));
            closeTip.setOnClickListener(v -> {
                tipDismissed = true;
                render();
            });
            tipRow.addView(closeTip);
            hero.addView(tipRow);
        }
        return hero;
    }

    private View chipBar(List<Features.Feature> features) {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setPadding(dp(12), dp(14), dp(12), dp(4));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(filterChip("All (" + features.size() + ")", "All"));
        for (String section : Features.SECTIONS) {
            boolean hasAny = false;
            for (Features.Feature f : features) {
                if (section.equals(f.section)) {
                    hasAny = true;
                    break;
                }
            }
            if (hasAny) row.addView(filterChip(section, section));
        }
        scroll.addView(row);
        return scroll;
    }

    private TextView filterChip(String label, String sectionKey) {
        boolean selected = sectionKey.equals(selectedSection);
        TextView chip = text(label, 13, selected ? (accent | 0xFF000000) : TEXT_SECONDARY);
        chip.setTypeface(selected ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        chip.setPadding(dp(16), dp(8), dp(16), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(20));
        if (selected) {
            bg.setColor((accent & 0x00FFFFFF) | 0x26000000);
            bg.setStroke(Math.max(1, dp(1)), accent | 0xFF000000);
        } else {
            bg.setColor(cardColor);
            bg.setStroke(Math.max(1, dp(1)), lineColor);
        }
        chip.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(dp(8));
        chip.setLayoutParams(lp);
        chip.setOnClickListener(v -> {
            selectedSection = sectionKey;
            render();
        });
        return chip;
    }

    private LinearLayout buildSearchBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(12), dp(6), dp(12), dp(6));

        searchInput = new EditText(this);
        searchInput.setHint("Search patches...");
        searchInput.setHintTextColor(TEXT_SECONDARY);
        searchInput.setTextColor(TEXT);
        searchInput.setTextSize(14f);
        searchInput.setSingleLine(true);
        searchInput.setPadding(dp(14), dp(10), dp(14), dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF1C1C1E);
        bg.setCornerRadius(dp(12));
        bg.setStroke(Math.max(1, dp(1)), 0xFF2C2C2E);
        searchInput.setBackground(bg);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString();
                if (page == null) render();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        bar.addView(searchInput, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return bar;
    }

    private void renderHome() {
        list.addView(header("Tiles"));
        LinearLayout tiles = card();
        list.addView(tiles, cardParams());
        List<String> order = HomeLayout.tileOrder();
        Set<String> hidden = HomeLayout.hiddenTiles();
        for (int i = 0; i < order.size(); i++) {
            String id = order.get(i);
            int index = i;
            if (i > 0) tiles.addView(divider(16));
            tiles.addView(reorderRow(HomeLayout.tileTitle(id), !hidden.contains(id),
                checked -> HomeLayout.setTileHidden(id, !checked),
                index > 0 ? () -> moveTile(order, index, -1) : null,
                index < order.size() - 1 ? () -> moveTile(order, index, 1) : null));
        }
        list.addView(header("Sections"));
        LinearLayout sections = card();
        list.addView(sections, cardParams());
        Set<String> hiddenSections = HomeLayout.hiddenSections();
        for (int i = 0; i < HomeLayout.SECTIONS.length; i++) {
            String id = HomeLayout.SECTIONS[i];
            if (i > 0) sections.addView(divider(16));
            sections.addView(switchRow(HomeLayout.SECTION_TITLES[i], null, !hiddenSections.contains(id),
                checked -> HomeLayout.setSectionHidden(id, !checked)));
        }
        list.addView(caption("Changes show when you go back to the Home screen. chess.com's own "
            + "Home settings (streak, Chess TV, recommendations) stay in its Settings."));
    }

    private void moveTile(List<String> order, int index, int delta) {
        List<String> moved = new ArrayList<>(order);
        String id = moved.remove(index);
        moved.add(index + delta, id);
        HomeLayout.setTileOrder(moved);
        render();
    }

    private void renderTabs() {
        list.addView(header("Between Home and More"));
        LinearLayout tabs = card();
        list.addView(tabs, cardParams());
        List<String> order = HomeTabs.order();
        List<String> shown = HomeTabs.shownTabs();
        for (int i = 0; i < order.size(); i++) {
            String name = order.get(i);
            int index = i;
            if (i > 0) tabs.addView(divider(16));
            tabs.addView(reorderRow(tabTitle(name), shown.contains(name),
                checked -> toggleTab(name, checked),
                index > 0 ? () -> moveTab(order, index, -1) : null,
                index < order.size() - 1 ? () -> moveTab(order, index, 1) : null));
        }
        list.addView(caption("Up to " + HomeTabs.MAX_MIDDLE_TABS + " tabs. Bots and Train are tabs "
            + "chess.com shows only in some experiments, and Openings appears only if chess.com offers it "
            + "to your account. The new bar shows after a restart."));
    }

    private String tabTitle(String name) {
        int index = Arrays.asList(HomeTabs.TABS).indexOf(name);
        return index < 0 ? name : HomeTabs.TAB_TITLES[index];
    }

    private void toggleTab(String name, boolean checked) {
        List<String> order = HomeTabs.order();
        List<String> shown = new ArrayList<>(HomeTabs.shownTabs());
        if (checked && !shown.contains(name)) {
            if (shown.size() >= HomeTabs.MAX_MIDDLE_TABS) {
                Toast.makeText(this, "Up to " + HomeTabs.MAX_MIDDLE_TABS + " tabs", Toast.LENGTH_SHORT).show();
                render();
                return;
            }
            shown.add(name);
        } else if (!checked) {
            shown.remove(name);
        }
        saveTabs(order, shown);
        restartNeeded();
    }

    private void moveTab(List<String> order, int index, int delta) {
        List<String> moved = new ArrayList<>(order);
        String name = moved.remove(index);
        moved.add(index + delta, name);
        saveTabs(moved, HomeTabs.shownTabs());
        restartNeeded();
    }

    /** Shown tabs follow the order of the full list. */
    private void saveTabs(List<String> order, List<String> shown) {
        List<String> ordered = new ArrayList<>();
        for (String name : order) if (shown.contains(name)) ordered.add(name);
        HomeTabs.save(order, ordered);
    }

    private void renderBoardColors() {
        int dark = BoardColors.dark(), light = BoardColors.light();
        LinearLayout preview = card();
        preview.setPadding(dp(12), dp(12), dp(12), dp(12));
        preview.addView(boardPreview(dark, light), new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(84)));
        list.addView(preview, cardParams(16));

        list.addView(header("chess.com colors"));
        List<View> presets = new ArrayList<>();
        for (String[] preset : BoardColors.PRESETS) {
            int presetDark = Color.parseColor(preset[1]), presetLight = Color.parseColor(preset[2]);
            boolean selected = presetDark == dark && presetLight == light;
            presets.add(choice(miniBoard(presetDark, presetLight, selected), 56, preset[0], selected, () -> {
                BoardColors.set(presetDark, presetLight);
                render();
            }));
        }
        list.addView(grid(4, presets), cardParams());

        list.addView(header("Your own"));
        LinearLayout custom = card();
        list.addView(custom, cardParams());
        custom.addView(colorRow("Light squares", light, color -> BoardColors.set(BoardColors.dark(), color)));
        custom.addView(divider(56));
        custom.addView(colorRow("Dark squares", dark, color -> BoardColors.set(color, BoardColors.light())));
        list.addView(caption("Every board uses these colors while Board colors is on. Boards already "
            + "open change when they next redraw."));
    }

    private void renderArcade() {
        LinearLayout preview = card();
        preview.setPadding(dp(12), dp(12), dp(12), dp(12));
        preview.addView(new ArcadePreview(this), new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(156)));
        list.addView(preview, cardParams(16));
        list.addView(caption("A light trail follows each move, the square lights up where the piece "
            + "lands and captures burst. In games, pieces also flash as you pick them up and drop "
            + "them, a king in check flashes and move hints are animated."));
        list.addView(caption("The effects are chess.com's own Arcade images from its website, "
            + "downloaded once and kept in the app."));
    }

    private void renderAccent() {
        int chosen = Accent.color();
        LinearLayout preview = card();
        preview.setPadding(dp(16), dp(16), dp(16), dp(16));
        preview.addView(accentPreview(chosen));
        list.addView(preview, cardParams(16));

        list.addView(header("Colors"));
        List<View> presets = new ArrayList<>();
        for (String[] preset : Accent.PRESETS) {
            int color = Color.parseColor(preset[1]);
            boolean selected = (color | 0xFF000000) == (chosen | 0xFF000000);
            presets.add(choice(dot(color, selected), 44, preset[0], selected, () -> setAccent(color)));
        }
        list.addView(grid(5, presets), cardParams());

        list.addView(header("Your own"));
        LinearLayout custom = card();
        list.addView(custom, cardParams());
        custom.addView(colorRow("Accent color", chosen, this::setAccent));

        String note = "chess.com's green becomes this color, with its lighter and darker shades: "
            + "buttons, highlights, icons and text. It shows everywhere after a restart.";
        if (!Features.isEnabled(Features.ACCENT)) note = "Accent color is switched off on the main page. " + note;
        list.addView(caption(note));
    }

    private void setAccent(int color) {
        Accent.setColor(color);
        restartNeeded();
    }

    private void renderStockfish() {
        list.addView(header("Show"));
        LinearLayout show = card();
        list.addView(show, cardParams());
        show.addView(switchRow("Best-move arrows", "Blue arrows for Stockfish's best lines.", Analysis.arrows(),
            Analysis::setArrows));
        show.addView(divider(16));
        show.addView(switchRow("Eval bar", "Who's better, and by how much, on the board's left edge.", Analysis.bar(),
            Analysis::setBar));
        show.addView(divider(16));
        show.addView(switchRow("Hide opponent arrows", "Hide Stockfish arrows on the opponent's turn.",
            Analysis.hideOpponentArrows(), Analysis::setHideOpponentArrows));
        show.addView(divider(16));
        show.addView(switchRow("Opponent threat arrow", "Show the opponent's top threat in red when opponent arrows are hidden.",
            Analysis.threatArrow(), Analysis::setThreatArrow));
        show.addView(divider(16));
        show.addView(switchRow("Mate announcement", "Show a banner when a forced checkmate is found.",
            Analysis.mateAnnouncement(), Analysis::setMateAnnouncement));

        list.addView(header("Lines"));
        list.addView(segments(new String[]{"1", "2", "3"}, Analysis.lines() - 1, index -> Analysis.setLines(index + 1)),
            cardParams());

        list.addView(header("Depth"));
        String[] depths = new String[Analysis.DEPTHS.length];
        for (int i = 0; i < depths.length; i++) depths[i] = Analysis.DEPTH_NAMES[i] + " (" + Analysis.DEPTHS[i] + ")";
        list.addView(segments(depths, Analysis.depthIndex(), Analysis::setDepthIndex), cardParams());

        list.addView(caption("Stockfish draws its arrows on finished games, the analysis boards, the game "
            + "explorer and Game Review; in a review by Lichess, on the moves Lichess didn't mark. Its eval "
            + "bar only shows where chess.com has none, so Game Review and the analysis board keep chess.com's "
            + "own. It never shows while a game is being played or in puzzles. Deeper searches take longer and "
            + "use more battery."));
    }

    private void renderGameReview() {
        lichessMethodChoice();
        // Local Stockfish needs the engine, which comes with the Stockfish analysis patch.
        boolean stockfish = Features.stockfishPatched();
        if (stockfish) {
            reviewDepthChoice();
            list.addView(header("Local Stockfish engines"));
            list.addView(segments(new String[]{"Auto", "1", "2", "3", "4"}, GameReview.reviewEnginesSetting(),
                GameReview::setReviewEngines), cardParams());
            list.addView(caption("Stockfish 19 engines working on a review at once. More finish sooner but use "
                + "more memory and battery; Auto runs " + GameReview.reviewEngines(this) + " on this phone. "
                + "chess.com's own Game Review settings (Chess Engine, Analysis Depth) only change Review on "
                + "chess.com; its Torch Human engine only runs on chess.com's servers."));
        }

        list.addView(header("Saved reviews"));
        int saved = GameReview.savedReviews();
        if (saved > 0) {
            LinearLayout reviews = card();
            list.addView(reviews, cardParams());
            reviews.addView(actionRow("Delete saved reviews", saved == 1 ? "1 game" : saved + " games", () -> {
                GameReview.deleteSavedReviews();
                render();
            }));
        }
        list.addView(caption(stockfish
            ? "A game you review with Local Stockfish or Lichess's servers is saved on this phone and opens "
                + "straight away the next time. Choosing a deeper depth than it was saved with analyzes it again."
            : "A game you review with Lichess's servers is saved on this phone and opens straight away the next time."));
    }

    private void lichessMethodChoice() {
        list.addView(header("Analyze with Lichess"));
        boolean board = GameReview.LICHESS_BOARD.equals(GameReview.lichessMethod());
        list.addView(segments(new String[]{"Lichess's servers", "Analysis board"}, board ? 1 : 0,
            index -> GameReview.setLichessMethod(index == 1 ? GameReview.LICHESS_BOARD : GameReview.LICHESS_SERVERS)),
            cardParams());
        list.addView(caption(board
            ? "Your game is imported to Lichess (no account needed) and opens on Lichess's own analysis "
                + "board inside the app, where Lichess's engine looks at it in your phone's browser."
            : "Lichess's servers analyze your game for your Lichess account and the review shows in "
                + "chess.com's own screen, with Lichess's marks. You log in to Lichess once. Lichess "
                + "allows 40 analyses a day."));
    }

    /** How hard Local Stockfish looks: each depth is a budget Lichess's own servers use. */
    private void reviewDepthChoice() {
        list.addView(header("Local Stockfish depth"));
        int depth = GameReview.reviewDepthIndex();
        list.addView(segments(GameReview.REVIEW_DEPTH_NAMES, depth, GameReview::setReviewDepthIndex), cardParams());
        String[] meaning = {
            "The quickest: 100,000 positions a move.",
            "300,000 positions a move, as Lichess's own automatic analysis.",
            "1,000,000 positions a move, what Lichess spends when you ask it to analyze, so the numbers "
                + "match Analyze with Lichess. About three times as long as Standard.",
            "5,000,000 positions a move, the most. About five times as long as Deep.",
        };
        list.addView(caption(meaning[depth] + " Local Stockfish works offline on this phone. It judges moves "
            + "the Lichess way and marks the rest Best, Excellent or Good, as chess.com does."));
    }

    private void renderPuzzles() {
        list.addView(header("Your rating"));
        LinearLayout rating = card();
        list.addView(rating, cardParams());
        TextView value = text(LichessPuzzles.ratingText(), 34, TEXT);
        value.setTypeface(Typeface.DEFAULT_BOLD);
        value.setPadding(dp(16), dp(14), dp(16), 0);
        rating.addView(value);
        TextView record = text(LichessPuzzles.solvedCount() + " solved, " + LichessPuzzles.failedCount() + " failed",
            13, TEXT_SECONDARY);
        record.setPadding(dp(16), dp(2), dp(16), dp(12));
        rating.addView(record);
        rating.addView(divider(16));
        rating.addView(actionRow("Reset rating", "Start over from 1500 and let it settle again, as on a new Lichess account.",
            () -> {
                LichessPuzzles.resetRating();
                render();
            }));

        list.addView(header("Puzzles"));
        int target = LichessPuzzles.targetRating();
        list.addView(segments(new String[]{"Match my rating", "Choose a rating"}, target > 0 ? 1 : 0,
            index -> LichessPuzzles.setTargetRating(index == 1 ? Math.max(target, LichessPuzzles.rating()) : 0)),
            cardParams());
        if (target > 0) list.addView(ratingSlider(target), cardParams(8));

        list.addView(header("Offline puzzles"));
        list.addView(offlinePuzzles(), cardParams());
        list.addView(caption("Puzzles come from Lichess's open puzzle database and are solved offline in "
            + "chess.com's own puzzle screen. Your rating is worked out on this phone the way Lichess "
            + "rates puzzles (Glicko-2); a ? means it is still settling. Nothing is sent to chess.com."));
    }

    /** What is on the phone, a download's progress, or the packs to download. */
    private LinearLayout offlinePuzzles() {
        LinearLayout offline = card();
        Integer progress = LichessPuzzles.downloadProgress();
        boolean deleting = LichessPuzzles.deleting();
        if (deleting) progress = -1;
        // Counted in the background: the page shows again once they are.
        int[] counts = progress == null ? LichessPuzzles.counts(this::render) : null;
        String status = deleting ? "Deleting…"
            : progress != null ? "Downloading…" + (progress >= 0 ? " " + progress + "%" : "")
            : counts == null ? "Counting the puzzles on this phone…"
            : counts[0] == 0 ? "None on this phone yet"
            : String.format(Locale.ROOT, "%,d puzzles on this phone, %,d solved", counts[0], counts[1]);
        TextView statusText = text(status, 15, TEXT);
        statusText.setPadding(dp(16), dp(14), dp(16), dp(14));
        offline.addView(statusText);
        if (progress != null) {
            ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            bar.setIndeterminate(progress < 0);
            bar.setMax(100);
            bar.setProgress(Math.max(0, progress));
            bar.setProgressTintList(ColorStateList.valueOf(accent | 0xFF000000));
            bar.setIndeterminateTintList(ColorStateList.valueOf(accent | 0xFF000000));
            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            barParams.setMargins(dp(16), 0, dp(16), dp(14));
            offline.addView(bar, barParams);
            list.postDelayed(this::render, 500);
        } else {
            String[] names = LichessPuzzles.packNames();
            String[] sizes = LichessPuzzles.packSizes();
            for (int i = 0; i < names.length; i++) {
                int pack = i;
                offline.addView(divider(16));
                offline.addView(actionRow("Download " + names[i] + " puzzles", sizes[i], () -> {
                    LichessPuzzles.download(pack);
                    render();
                }));
            }
            if (counts != null && counts[0] > 0) {
                offline.addView(divider(16));
                offline.addView(actionRow("Delete puzzles", "Frees the space; your rating stays.", () -> {
                    LichessPuzzles.deletePuzzles(this::render);
                    render();
                }));
            }
        }
        return offline;
    }

    /** The welcome screens' steps, for the features this app was patched with. */
    private List<String> welcomeSteps() {
        List<String> steps = new ArrayList<>();
        steps.add(WELCOME_THANKS);
        if (Features.gameReviewPatched()) steps.add(WELCOME_REVIEWS);
        if (Features.lichessPuzzlesPatched()) steps.add(WELCOME_PUZZLES);
        return steps;
    }

    private void renderWelcome() {
        List<String> steps = welcomeSteps();
        welcomeStep = Math.max(0, Math.min(welcomeStep, steps.size() - 1));
        String step = steps.get(welcomeStep);
        if (steps.size() > 1) list.addView(stepDots(steps.size(), welcomeStep));
        if (WELCOME_THANKS.equals(step)) {
            try {
                ImageView appIcon = new ImageView(this);
                appIcon.setImageDrawable(getPackageManager().getApplicationIcon(getApplicationInfo()));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(72), dp(72));
                params.setMargins(dp(28), dp(24), 0, 0);
                list.addView(appIcon, params);
            } catch (Throwable ignored) {
                // No icon to show.
            }
            list.addView(headline("Thanks for patching!"));
            list.addView(lead("Prathxm Patches is ready. Everything it adds is in More → Prathxm Patches, "
                + "where each part can be turned on or off and set up."));
            if (steps.size() > 1) list.addView(lead("First, a couple of quick choices."));
        } else if (WELCOME_REVIEWS.equals(step)) {
            // What these screens show is what is used, so the Lichess method is set from the start.
            if (GameReview.lichessMethod() == null) GameReview.setLichessMethod(GameReview.LICHESS_SERVERS);
            list.addView(headline("Game reviews"));
            if (Features.stockfishPatched()) {
                list.addView(lead("Game Review asks who reviews each game: chess.com, Local Stockfish on this "
                    + "phone (offline) or Lichess (online). Local Stockfish and Lichess judge moves the Lichess way."));
                reviewDepthChoice();
            } else {
                list.addView(lead("Game Review asks who reviews each game: chess.com or Lichess (online). Lichess's "
                    + "reviews show in chess.com's own screen, with Lichess's marks."));
            }
            lichessMethodChoice();
            list.addView(caption("You can change these any time in More → Prathxm Patches → Game Review."));
        } else {
            list.addView(headline("Lichess puzzles"));
            list.addView(lead("Puzzles from Lichess are solved offline in chess.com's own puzzle screen, with "
                + "a rating worked out on this phone. Download some now? You can also skip this."));
            list.addView(header("Offline puzzles"));
            list.addView(offlinePuzzles(), cardParams());
            list.addView(caption("You can download more or delete them any time in More → Prathxm "
                + "Patches → Lichess Puzzles."));
        }
        boolean last = welcomeStep == steps.size() - 1;
        welcomeButton.setText(last ? "Done" : "Next");
        welcomeButton.setOnClickListener(view -> {
            if (last) {
                finish();
            } else {
                welcomeStep++;
                render();
            }
        });
    }

    /** Where the welcome screens are: a dot for each, the current one in the accent colour. */
    private View stepDots(int count, int current) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, dp(8), 0, 0);
        for (int i = 0; i < count; i++) {
            View dot = new View(this);
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            shape.setColor(i == current ? accent | 0xFF000000 : lineColor);
            dot.setBackground(shape);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(8), dp(8));
            params.setMargins(dp(4), 0, dp(4), 0);
            row.addView(dot, params);
        }
        return row;
    }

    private TextView headline(String value) {
        TextView headline = text(value, 28, TEXT);
        headline.setTypeface(Typeface.DEFAULT_BOLD);
        headline.setPadding(dp(28), dp(20), dp(28), dp(6));
        return headline;
    }

    private TextView lead(String value) {
        TextView lead = text(value, 16, TEXT_SECONDARY);
        lead.setPadding(dp(28), dp(8), dp(28), dp(4));
        lead.setLineSpacing(dp(2), 1f);
        return lead;
    }

    /** A rating picker for the puzzles, 400 to 3000 in steps of 25. */
    private View ratingSlider(int rating) {
        LinearLayout row = card();
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        TextView label = text("Puzzles near " + rating, 15, TEXT);
        row.addView(label);
        SeekBar slider = new SeekBar(this);
        slider.setMax((3000 - 400) / 25);
        slider.setProgress((Math.max(400, Math.min(3000, rating)) - 400) / 25);
        slider.setProgressTintList(ColorStateList.valueOf(accent | 0xFF000000));
        slider.setThumbTintList(ColorStateList.valueOf(accent | 0xFF000000));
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
        params.topMargin = dp(8);
        row.addView(slider, params);
        return row;
    }

    private View actionRow(String title, String summary, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        row.setMinimumHeight(dp(56));
        row.setBackground(ripple());
        TextView titleText = text(title, 16, accent);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(titleText);
        if (summary != null) {
            TextView detail = text(summary, 13, TEXT_SECONDARY);
            detail.setPadding(0, dp(2), 0, 0);
            texts.addView(detail);
        }
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.setOnClickListener(view -> action.run());
        return row;
    }

    /** Two ranks of a board in the given colours. */
    private View boardPreview(int dark, int light) {
        return new View(this) {
            private final Paint paint = new Paint();
            private final Path clip = new Path();
            private final RectF bounds = new RectF();

            @Override
            protected void onDraw(Canvas canvas) {
                float size = Math.min(getWidth() / 8f, getHeight() / 2f);
                float left = (getWidth() - size * 8) / 2;
                bounds.set(left, 0, left + size * 8, size * 2);
                clip.reset();
                clip.addRoundRect(bounds, dp(6), dp(6), Path.Direction.CW);
                canvas.save();
                canvas.clipPath(clip);
                for (int row = 0; row < 2; row++) {
                    for (int column = 0; column < 8; column++) {
                        paint.setColor((row + column) % 2 == 0 ? light : dark);
                        canvas.drawRect(left + column * size, row * size, left + (column + 1) * size,
                            (row + 1) * size, paint);
                    }
                }
                canvas.restore();
            }
        };
    }

    /** A 3×3 corner of a board, ringed in the accent colour when chosen. */
    private View miniBoard(int dark, int light, boolean selected) {
        return new View(this) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path clip = new Path();
            private final RectF bounds = new RectF();

            @Override
            protected void onDraw(Canvas canvas) {
                float side = Math.min(getWidth(), getHeight());
                float ring = dp(3);
                float left = (getWidth() - side) / 2 + ring * 1.5f, top = (getHeight() - side) / 2 + ring * 1.5f;
                float inner = side - ring * 3, square = inner / 3;
                bounds.set(left, top, left + inner, top + inner);
                clip.reset();
                clip.addRoundRect(bounds, dp(6), dp(6), Path.Direction.CW);
                canvas.save();
                canvas.clipPath(clip);
                paint.setStyle(Paint.Style.FILL);
                for (int row = 0; row < 3; row++) {
                    for (int column = 0; column < 3; column++) {
                        paint.setColor((row + column) % 2 == 0 ? light : dark);
                        canvas.drawRect(left + column * square, top + row * square,
                            left + (column + 1) * square, top + (row + 1) * square, paint);
                    }
                }
                canvas.restore();
                if (selected) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(ring);
                    paint.setColor(accent);
                    bounds.inset(-ring, -ring);
                    canvas.drawRoundRect(bounds, dp(8), dp(8), paint);
                }
            }
        };
    }

    /** A round swatch, with a ring and a check when chosen. */
    private View dot(int color, boolean selected) {
        return new View(this) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path check = new Path();

            @Override
            protected void onDraw(Canvas canvas) {
                float cx = getWidth() / 2f, cy = getHeight() / 2f;
                float radius = Math.min(getWidth(), getHeight()) / 2f - dp(3);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(color | 0xFF000000);
                canvas.drawCircle(cx, cy, selected ? radius - dp(4) : radius, paint);
                if (!selected) return;
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(2.5f));
                paint.setColor(TEXT);
                canvas.drawCircle(cx, cy, radius, paint);
                float s = radius * 0.32f;
                check.reset();
                check.moveTo(cx - s, cy);
                check.lineTo(cx - s * 0.25f, cy + s * 0.75f);
                check.lineTo(cx + s * 1.1f, cy - s * 0.7f);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeJoin(Paint.Join.ROUND);
                paint.setColor(contrast(color));
                canvas.drawPath(check, paint);
            }
        };
    }

    /** What the accent looks like: a chess.com button, a switch, a link and the shades. */
    private View accentPreview(int color) {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int[] ladder = Accent.ladder(color);

        TextView button = text("Play", 17, contrast(color));
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.CENTER);
        GradientDrawable edge = new GradientDrawable();
        edge.setColor(ladder[7]);
        edge.setCornerRadius(dp(10));
        GradientDrawable face = new GradientDrawable();
        face.setColor(color | 0xFF000000);
        face.setCornerRadius(dp(10));
        LayerDrawable shape = new LayerDrawable(new Drawable[] {edge, face});
        shape.setLayerInset(1, 0, 0, 0, dp(4));
        button.setBackground(shape);
        button.setPadding(dp(28), dp(10), dp(28), dp(14));
        row.addView(button);

        LinearLayout side = new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setGravity(Gravity.END);
        Switch sample = new Switch(this);
        tint(sample, color);
        sample.setChecked(true);
        sample.setClickable(false);
        sample.setFocusable(false);
        side.addView(sample, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView link = text("Best move", 15, color | 0xFF000000);
        link.setTypeface(Typeface.DEFAULT_BOLD);
        link.setPadding(0, dp(6), 0, 0);
        side.addView(link, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(side, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        column.addView(row);

        LinearLayout strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable rounded = new GradientDrawable();
        rounded.setCornerRadius(dp(8));
        rounded.setColor(Color.TRANSPARENT);
        strip.setBackground(rounded);
        strip.setClipToOutline(true);
        for (int shade : ladder) {
            View swatch = new View(this);
            swatch.setBackgroundColor(shade);
            strip.addView(swatch, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        }
        LinearLayout.LayoutParams stripParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(20));
        stripParams.topMargin = dp(16);
        column.addView(strip, stripParams);
        return column;
    }

    /** Black or white, whichever reads better on the colour. */
    private static int contrast(int color) {
        double luminance = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255;
        return luminance > 0.62 ? 0xFF262421 : TEXT;
    }

    private interface OnChecked {
        void onChecked(boolean checked);
    }

    private interface OnIndex {
        void onIndex(int index);
    }

    /** One of a few choices, as a row of pills. */
    private View segments(String[] names, int selected, OnIndex onIndex) {
        LinearLayout row = card();
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(6), dp(6), dp(6), dp(6));
        for (int i = 0; i < names.length; i++) {
            int index = i;
            boolean chosen = i == selected;
            TextView pill = text(names[i], 14, chosen ? contrast(accent) : TEXT);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(dp(8), dp(10), dp(8), dp(10));
            if (chosen) {
                GradientDrawable shape = new GradientDrawable();
                shape.setColor(accent | 0xFF000000);
                shape.setCornerRadius(dp(10));
                pill.setBackground(shape);
            } else {
                pill.setBackground(ripple());
            }
            pill.setOnClickListener(view -> {
                onIndex.onIndex(index);
                render();
            });
            row.addView(pill, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        return row;
    }

    private View featureRow(Features.Feature feature) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(72));

        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.HORIZONTAL);
        main.setGravity(Gravity.CENTER_VERTICAL);
        main.setPadding(dp(16), dp(14), dp(10), dp(14));
        main.setMinimumHeight(dp(72));
        main.setBackground(ripple());

        View badge = iconBadge(feature.icon, accent);
        main.addView(badge);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView titleView = text(feature.title, 16, TEXT);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(titleView);

        if (NEED_RESTART.contains(feature.id)) {
            TextView restartBadge = text("↺ Restart", 11, 0xFFF5B041);
            restartBadge.setTypeface(Typeface.DEFAULT_BOLD);
            restartBadge.setPadding(dp(8), dp(2), dp(8), dp(2));
            GradientDrawable rbBg = new GradientDrawable();
            rbBg.setColor(0xFF3A290D);
            rbBg.setCornerRadius(dp(10));
            restartBadge.setBackground(rbBg);
            LinearLayout.LayoutParams rbLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rbLp.setMargins(0, dp(4), 0, dp(2));
            textCol.addView(restartBadge, rbLp);
        }

        if (feature.summary != null) {
            TextView detail = text(feature.summary, 13, TEXT_SECONDARY);
            detail.setMaxLines(2);
            detail.setEllipsize(TextUtils.TruncateAt.END);
            detail.setPadding(0, dp(3), 0, 0);
            textCol.addView(detail);
        }

        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textParams.setMarginStart(dp(14));
        main.addView(textCol, textParams);

        if (feature.page != null) {
            View chevron = icon("glyph_arrow_chevron_right", TEXT_SECONDARY);
            if (chevron == null) chevron = text("›", 22, TEXT_SECONDARY);
            LinearLayout.LayoutParams chevronParams = new LinearLayout.LayoutParams(dp(20), dp(20));
            chevronParams.setMarginStart(dp(8));
            main.addView(chevron, chevronParams);
        }
        row.addView(main, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        View separator = new View(this);
        separator.setBackgroundColor(lineColor);
        row.addView(separator, new LinearLayout.LayoutParams(Math.max(1, dp(1)), dp(36)));

        Switch toggle = toggle(Features.isEnabled(feature.id), checked -> {
            Features.setEnabled(feature.id, checked);
            if (NEED_RESTART.contains(feature.id)) restartNeeded();
            else renderMainRefreshHero();
        });
        if (feature.page != null) {
            main.setOnClickListener(view -> open(feature.page));
        } else {
            main.setOnClickListener(view -> toggle.toggle());
        }
        LinearLayout.LayoutParams switchParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        switchParams.setMarginStart(dp(12));
        switchParams.setMarginEnd(dp(14));
        row.addView(toggle, switchParams);
        return row;
    }

    private void renderMainRefreshHero() {
        if (page != null || list.getChildCount() == 0) return;
        List<Features.Feature> features = Features.patched();
        if (!features.isEmpty() && list.getChildAt(0) instanceof LinearLayout) {
            list.removeViewAt(0);
            list.addView(heroCard(features), 0, cardParams(8));
        }
    }

    private LinearLayout texts(String title, String summary) {
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(title, 16, TEXT));
        if (summary != null) {
            TextView detail = text(summary, 13, TEXT_SECONDARY);
            detail.setPadding(0, dp(2), 0, 0);
            texts.addView(detail);
        }
        return texts;
    }

    private View switchRow(String title, String summary, boolean checked, OnChecked onChecked) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(12), dp(12));
        row.setMinimumHeight(dp(56));
        row.setBackground(ripple());
        row.addView(texts(title, summary), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch toggle = toggle(checked, onChecked);
        LinearLayout.LayoutParams switchParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        switchParams.setMarginStart(dp(12));
        row.addView(toggle, switchParams);
        row.setOnClickListener(view -> toggle.toggle());
        return row;
    }

    private View reorderRow(String title, boolean checked, OnChecked onChecked, Runnable up, Runnable down) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(4), dp(8), dp(4));
        row.setMinimumHeight(dp(52));

        TextView label = text(title, 16, checked ? TEXT : TEXT_SECONDARY);
        Switch toggle = toggle(checked, isChecked -> {
            label.setTextColor(isChecked ? TEXT : TEXT_SECONDARY);
            onChecked.onChecked(isChecked);
        });
        row.addView(toggle);

        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        labelParams.setMarginStart(dp(12));
        row.addView(label, labelParams);
        label.setOnClickListener(view -> toggle.toggle());

        row.addView(arrow(true, up));
        row.addView(arrow(false, down));
        return row;
    }

    /** A colour with its hex value; tapping it opens the colour picker. */
    private View colorRow(String title, int color, ColorPicker.Listener onColor) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(8), dp(16), dp(8));
        row.setMinimumHeight(dp(56));
        row.setBackground(ripple());
        GradientDrawable swatch = new GradientDrawable();
        swatch.setColor(color | 0xFF000000);
        swatch.setCornerRadius(dp(6));
        swatch.setStroke(Math.max(1, dp(1)), 0x33FFFFFF);
        View box = new View(this);
        box.setBackground(swatch);
        row.addView(box, new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView label = text(title, 16, TEXT);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        labelParams.setMarginStart(dp(16));
        row.addView(label, labelParams);
        row.addView(text(String.format(Locale.ROOT, "#%06X", color & 0xFFFFFF), 15, TEXT_SECONDARY));
        row.setOnClickListener(view -> ColorPicker.show(this, title, color, picked -> {
            onColor.onColor(picked);
            render();
        }));
        return row;
    }

    /** A tappable swatch with its name below. */
    private View choice(View swatch, int sizeDp, String name, boolean selected, Runnable onClick) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(dp(4), dp(10), dp(4), dp(8));
        cell.setBackground(ripple());
        cell.addView(swatch, new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        TextView label = text(name, 12, selected ? accent : TEXT_SECONDARY);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(2);
        label.setPadding(0, dp(4), 0, 0);
        cell.addView(label, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));
        cell.setOnClickListener(view -> onClick.run());
        return cell;
    }

    /** Cells in rows of {@code columns}, on a card. */
    private LinearLayout grid(int columns, List<View> cells) {
        LinearLayout grid = card();
        grid.setPadding(dp(4), dp(4), dp(4), dp(4));
        LinearLayout row = null;
        for (int i = 0; i < cells.size(); i++) {
            if (i % columns == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                grid.addView(row);
            }
            row.addView(cells.get(i), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        // Keep the last row's cells the same width as the others.
        for (int i = cells.size() % columns; i > 0 && i < columns; i++) {
            row.addView(new View(this), new LinearLayout.LayoutParams(0, 0, 1f));
        }
        return grid;
    }

    private Switch toggle(boolean checked, OnChecked onChecked) {
        Switch toggle = new Switch(this);
        tint(toggle, accent);
        toggle.setChecked(checked);
        toggle.setOnCheckedChangeListener((button, isChecked) -> onChecked.onChecked(isChecked));
        return toggle;
    }

    private void tint(Switch toggle, int color) {
        int active = color | 0xFF000000;
        int pad = dp(4);
        GradientDrawable thumbOn = new GradientDrawable();
        thumbOn.setShape(GradientDrawable.OVAL);
        thumbOn.setColor(0xFF141414);
        thumbOn.setSize(dp(22), dp(22));

        GradientDrawable thumbOff = new GradientDrawable();
        thumbOff.setShape(GradientDrawable.OVAL);
        thumbOff.setColor(0xFF8E8E93);
        thumbOff.setSize(dp(22), dp(22));

        StateListDrawable thumb = new StateListDrawable();
        thumb.addState(new int[]{android.R.attr.state_checked}, new InsetDrawable(thumbOn, pad, pad, pad, pad));
        thumb.addState(new int[]{}, new InsetDrawable(thumbOff, pad, pad, pad, pad));
        toggle.setThumbDrawable(thumb);

        GradientDrawable trackOn = new GradientDrawable();
        trackOn.setColor(active);
        trackOn.setCornerRadius(dp(16));
        trackOn.setSize(dp(50), dp(30));

        GradientDrawable trackOff = new GradientDrawable();
        trackOff.setColor(0xFF2C2C2E);
        trackOff.setCornerRadius(dp(16));
        trackOff.setSize(dp(50), dp(30));

        StateListDrawable track = new StateListDrawable();
        track.addState(new int[]{android.R.attr.state_checked}, trackOn);
        track.addState(new int[]{}, trackOff);
        toggle.setTrackDrawable(track);
        toggle.setSwitchMinWidth(dp(50));
        toggle.setThumbTextPadding(0);
        toggle.setShowText(false);
    }

    private View arrow(boolean up, Runnable action) {
        int color = action == null ? 0x33FFFFFF : TEXT;
        View arrow = icon(up ? "glyph_arrow_chevron_top" : "glyph_arrow_chevron_bottom", color);
        if (arrow != null) {
            ((ImageView) arrow).setScaleType(ImageView.ScaleType.CENTER);
        } else {
            TextView text = text(up ? "▲" : "▼", 16, color);
            text.setGravity(Gravity.CENTER);
            arrow = text;
        }
        arrow.setContentDescription(up ? "Move up" : "Move down");
        arrow.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        if (action != null) {
            arrow.setBackground(ripple());
            arrow.setOnClickListener(view -> action.run());
        }
        return arrow;
    }

    private View restartBar() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(10), dp(12), dp(10));
        row.addView(text("Restart the app to apply your changes", 14, TEXT),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        restartButton = text("Restart", 15, TEXT);
        restartButton.setTypeface(Typeface.DEFAULT_BOLD);
        restartButton.setPadding(dp(18), dp(8), dp(18), dp(8));
        restartButton.setOnClickListener(view -> restartApp());
        row.addView(restartButton);
        return row;
    }

    private LinearLayout toolbar(String titleText) {
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.HORIZONTAL);
        content.setGravity(Gravity.CENTER_VERTICAL);
        content.setMinimumHeight(dp(56));
        content.setPadding(0, 0, dp(8), 0);

        View back = backButton();
        back.setOnClickListener(view -> goBack());
        content.addView(back, new LinearLayout.LayoutParams(dp(48), dp(56)));

        TextView title = text(titleText, 20, TEXT);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        content.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (page == null) {
            View searchBtn = vectorAction("search", TEXT);
            searchBtn.setBackground(ripple());
            searchBtn.setOnClickListener(v -> {
                searchVisible = !searchVisible;
                searchBar.setVisibility(searchVisible ? View.VISIBLE : View.GONE);
                if (!searchVisible && searchInput != null) {
                    searchInput.setText("");
                }
            });
            content.addView(searchBtn, new LinearLayout.LayoutParams(dp(44), dp(48)));

            View aboutBtn = vectorAction("info", TEXT);
            aboutBtn.setBackground(ripple());
            aboutBtn.setOnClickListener(v -> open(PAGE_ABOUT));
            content.addView(aboutBtn, new LinearLayout.LayoutParams(dp(44), dp(48)));
        }

        toolbar.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));
        return toolbar;
    }

    private View vectorAction(String kind, int color) {
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER);
        iv.setImageDrawable(new Drawable() {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override
            public void draw(Canvas c) {
                int w = getBounds().width();
                int h = getBounds().height();
                float cx = w / 2f;
                float cy = h / 2f;
                p.setColor(color);
                p.setStrokeCap(Paint.Cap.ROUND);
                if ("search".equals(kind)) {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(2));
                    float r = dp(7);
                    c.drawCircle(cx - dp(2), cy - dp(2), r, p);
                    c.drawLine(cx + dp(3), cy + dp(3), cx + dp(8), cy + dp(8), p);
                } else {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(1.8f));
                    c.drawCircle(cx, cy, dp(9), p);
                    p.setStyle(Paint.Style.FILL);
                    c.drawCircle(cx, cy - dp(4), dp(1.2f), p);
                    p.setStyle(Paint.Style.STROKE);
                    c.drawLine(cx, cy - dp(1), cx, cy + dp(5), p);
                }
            }
            @Override public int getIntrinsicWidth() { return dp(24); }
            @Override public int getIntrinsicHeight() { return dp(24); }
            @Override public void setAlpha(int alpha) {}
            @Override public void setColorFilter(android.graphics.ColorFilter cf) {}
            @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
        });
        return iv;
    }

    /** The main title glows in the accent colour, softly pulsing. */
    private void glow(TextView title) {
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        // Room around the text so the glow isn't cut off at the view's edges.
        title.setPadding(dp(12), dp(12), dp(24), dp(12));
        float low = dp(3), high = dp(13);
        title.setShadowLayer(high, 0, 0, 0xFF000000 | (Accent.current() & 0xFFFFFF));
        glow = ValueAnimator.ofFloat(0f, 1f);
        glow.setDuration(1600);
        glow.setRepeatMode(ValueAnimator.REVERSE);
        glow.setRepeatCount(ValueAnimator.INFINITE);
        glow.setInterpolator(new AccelerateDecelerateInterpolator());
        glow.addUpdateListener(animation -> {
            float amount = (float) animation.getAnimatedValue();
            int alpha = Math.round(150 + 105 * amount);
            title.setShadowLayer(low + (high - low) * amount, 0, 0, (alpha << 24) | (accent & 0xFFFFFF));
        });
        glow.start();
    }

    private View backButton() {
        View icon = icon("glyph_arrow_chevron_left", TEXT);
        if (icon instanceof ImageView) {
            ((ImageView) icon).setScaleType(ImageView.ScaleType.CENTER);
            icon.setContentDescription("Back");
            icon.setBackground(ripple());
            return icon;
        }
        TextView text = text("‹", 28, TEXT);
        text.setGravity(Gravity.CENTER);
        text.setContentDescription("Back");
        return text;
    }

    /** One of the app's own glyphs, tinted; null if the app doesn't have it. */
    private ImageView icon(String name, int tint) {
        int id = Utils.resourceId(name, "drawable");
        if (id == 0) return null;
        try {
            Drawable drawable = getDrawable(id);
            if (drawable == null) return null;
            drawable = drawable.mutate();
            drawable.setTint(tint);
            ImageView image = new ImageView(this);
            image.setImageDrawable(drawable);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            return image;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(cardColor);
        shape.setCornerRadius(dp(16));
        shape.setStroke(Math.max(1, dp(1)), lineColor);
        card.setBackground(shape);
        card.setClipToOutline(true);
        return card;
    }

    private LinearLayout.LayoutParams cardParams() {
        return cardParams(0);
    }

    private LinearLayout.LayoutParams cardParams(int topDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(dp(12), dp(topDp), dp(12), 0);
        return params;
    }

    private Drawable ripple() {
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, new ColorDrawable(Color.WHITE));
    }

    private TextView header(String value) {
        TextView header = text(value.toUpperCase(Locale.ROOT), 12, accent);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setLetterSpacing(0.06f);
        header.setPadding(dp(24), dp(20), dp(16), dp(8));
        return header;
    }

    private View divider(int startDp) {
        View divider = new View(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1) / 2));
        params.setMarginStart(dp(startDp));
        divider.setLayoutParams(params);
        divider.setBackgroundColor(lineColor);
        return divider;
    }

    private TextView caption(String value) {
        TextView caption = text(value, 13, TEXT_SECONDARY);
        caption.setPadding(dp(28), dp(14), dp(28), dp(4));
        return caption;
    }

    private TextView text(String value, int sp, int color) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextColor(color);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        return text;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
