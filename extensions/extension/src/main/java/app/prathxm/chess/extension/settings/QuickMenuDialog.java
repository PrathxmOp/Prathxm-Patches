package app.prathxm.chess.extension.settings;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import app.prathxm.chess.extension.BuildConfig;
import app.prathxm.chess.extension.Features;
import app.prathxm.chess.extension.arrows.Arrows;
import app.prathxm.chess.extension.board.Blindfold;
import app.prathxm.chess.extension.board.Coordinates;
import app.prathxm.chess.extension.board.Speech;
import app.prathxm.chess.extension.misc.KeepScreenOn;
import app.prathxm.chess.extension.stockfish.Analysis;
import app.prathxm.chess.extension.theme.Accent;
import app.prathxm.chess.extension.theme.Amoled;

/**
 * Polished tabbed quick settings dialog shown on long-press of the top bar.
 */
public final class QuickMenuDialog {
    private static final int CHESS_GREEN = 0xFF81B64C;
    private static final int DIALOG_BG = 0xFF211F1C;
    private static final int CARD_BG = 0xFF2B2825;
    private static final int CARD_STROKE = 0xFF3A3733;
    private static final int TEXT_PRIMARY = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFFCCCCCC;
    private static final int TEXT_MUTED = 0xFF888888;

    private QuickMenuDialog() {}

    public static void show(Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        try {
            final float d = activity.getResources().getDisplayMetrics().density;
            final int accent = Accent.enabled() ? Accent.color() : CHESS_GREEN;
            final boolean amoled = Amoled.enabled();
            final int bgColor = amoled ? 0xFF0C0C0C : DIALOG_BG;
            final int sectionBg = amoled ? 0xFF151515 : CARD_BG;
            final int sectionStroke = amoled ? 0xFF262626 : CARD_STROKE;

            Dialog dialog = new Dialog(activity);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

            LinearLayout outer = new LinearLayout(activity);
            outer.setOrientation(LinearLayout.VERTICAL);
            int pad = Math.round(16 * d);
            outer.setPadding(pad, Math.round(16 * d), pad, Math.round(12 * d));
            outer.setBackground(roundRect(bgColor, 18 * d, sectionStroke, Math.max(1, Math.round(1 * d))));

            // Title
            TextView title = new TextView(activity);
            title.setText("Engine Settings");
            title.setTextSize(18f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(TEXT_PRIMARY);
            title.setPadding(Math.round(2 * d), 0, Math.round(2 * d), Math.round(10 * d));
            outer.addView(title);

            // Quick Actions row (Copy FEN | Open in Lichess)
            if (Features.stockfishPatched()) {
                LinearLayout quickRow = new LinearLayout(activity);
                quickRow.setOrientation(LinearLayout.HORIZONTAL);
                quickRow.setPadding(0, 0, 0, Math.round(10 * d));

                TextView copyFenBtn = createPillButton(activity, "Copy FEN", d, sectionBg, sectionStroke);
                copyFenBtn.setOnClickListener(v -> Analysis.copyFen(activity));
                LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                copyLp.setMarginEnd(Math.round(5 * d));
                quickRow.addView(copyFenBtn, copyLp);

                TextView lichessBtn = createPillButton(activity, "Open in Lichess", d, sectionBg, sectionStroke);
                lichessBtn.setOnClickListener(v -> {
                    dialog.dismiss();
                    Analysis.openInLichess(activity);
                });
                LinearLayout.LayoutParams lichessLp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lichessLp.setMarginStart(Math.round(5 * d));
                quickRow.addView(lichessBtn, lichessLp);

                outer.addView(quickRow);

                // 1-Tap Presets row (Quick | Deep | Clean)
                int activePreset = Analysis.activePreset();
                LinearLayout presetRow = new LinearLayout(activity);
                presetRow.setOrientation(LinearLayout.HORIZONTAL);
                presetRow.setPadding(0, 0, 0, Math.round(8 * d));
                TextView[] presetBtns = new TextView[Analysis.PRESET_COUNT];
                for (int i = 0; i < Analysis.PRESET_COUNT; i++) {
                    final int presetIdx = i;
                    Analysis.PresetConfig cfg = Analysis.presetConfig(i);
                    TextView pBtn = createPillButton(activity, cfg.title, d, sectionBg, sectionStroke);
                    pBtn.setTextSize(12f);
                    pBtn.setPadding(0, Math.round(6 * d), 0, Math.round(6 * d));
                    boolean isActive = (i == activePreset);
                    pBtn.setTextColor(isActive ? Color.WHITE : accent);
                    pBtn.setBackground(isActive
                            ? roundRect(accent, 10 * d, 0, 0)
                            : roundRect(sectionBg, 10 * d, sectionStroke, Math.max(1, Math.round(1 * d))));
                    pBtn.setOnClickListener(v -> {
                        Analysis.applyPreset(presetIdx);
                        dialog.dismiss();
                        android.widget.Toast.makeText(activity, cfg.title + " preset applied", android.widget.Toast.LENGTH_SHORT).show();
                    });
                    LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    if (i > 0) pLp.setMarginStart(Math.round(4 * d));
                    if (i < Analysis.PRESET_COUNT - 1) pLp.setMarginEnd(Math.round(4 * d));
                    presetBtns[i] = pBtn;
                    presetRow.addView(pBtn, pLp);
                }
                outer.addView(presetRow);
            }

            // Tab bar: Dashboard | Engine | Extras
            LinearLayout tabBar = new LinearLayout(activity);
            tabBar.setOrientation(LinearLayout.HORIZONTAL);
            tabBar.setPadding(Math.round(3 * d), Math.round(3 * d), Math.round(3 * d), Math.round(3 * d));
            tabBar.setBackground(roundRect(sectionBg, 11 * d, sectionStroke, Math.max(1, Math.round(1 * d))));
            LinearLayout.LayoutParams tabBarLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tabBarLp.bottomMargin = Math.round(10 * d);
            outer.addView(tabBar, tabBarLp);

            ScrollView scroll = new ScrollView(activity);
            scroll.setVerticalScrollBarEnabled(true);
            int maxScrollH = Math.round(activity.getResources().getDisplayMetrics().heightPixels * 0.48f);
            LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, maxScrollH);

            LinearLayout pagesWrap = new LinearLayout(activity);
            pagesWrap.setOrientation(LinearLayout.VERTICAL);
            scroll.addView(pagesWrap);
            outer.addView(scroll, scrollLp);

            // ---------------- Tab 0: Dashboard ----------------
            final int[] selectedChartSlot = {0};
            LinearLayout dashPage = buildDashboardPage(activity, dialog, selectedChartSlot, sectionBg, sectionStroke, accent, d);
            pagesWrap.addView(dashPage);

            // ---------------- Tab 1: Engine ----------------
            LinearLayout enginePage = new LinearLayout(activity);
            enginePage.setOrientation(LinearLayout.VERTICAL);

            LinearLayout displayCard = makeSectionCard(activity, "ANALYSIS & DISPLAY", sectionBg, sectionStroke, accent, d);
            CheckBox masterCb = addStyledCheckbox(activity, displayCard, "Enable Stockfish Analysis",
                    Features.isEnabled(Features.STOCKFISH), accent, d);
            CheckBox arrowsCb = addStyledCheckbox(activity, displayCard, "Show Best Move Arrows",
                    Analysis.arrows(), accent, d);
            CheckBox evalBarCb = addStyledCheckbox(activity, displayCard, "Show Evaluation Bar",
                    Analysis.bar(), accent, d);
            enginePage.addView(displayCard);

            LinearLayout strengthCard = makeSectionCard(activity, "ENGINE STRENGTH", sectionBg, sectionStroke, accent, d);
            final int[] selectedDepthIdx = { Analysis.depthIndex() };
            if (selectedDepthIdx[0] < 0 || selectedDepthIdx[0] >= Analysis.DEPTHS.length) {
                selectedDepthIdx[0] = 2;
            }
            TextView depthLabel = addSmallLabel(activity, strengthCard, depthText(selectedDepthIdx[0]), d);
            SeekBar depthSeek = addStyledSeekBar(activity, strengthCard, Analysis.DEPTHS.length - 1,
                    selectedDepthIdx[0], accent, d);
            depthSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    selectedDepthIdx[0] = progress;
                    depthLabel.setText(depthText(progress));
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });

            final int[] selectedLines = { Math.max(1, Math.min(3, Analysis.lines())) };
            TextView linesLabel = addSmallLabel(activity, strengthCard, "Analysis Lines (MultiPV): " + selectedLines[0], d);
            SeekBar linesSeek = addStyledSeekBar(activity, strengthCard, 2, selectedLines[0] - 1, accent, d);
            linesSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    selectedLines[0] = progress + 1;
                    linesLabel.setText("Analysis Lines (MultiPV): " + selectedLines[0]);
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });

            final int[] selectedSfElo = { Math.max(1300, Math.min(3200, (Analysis.stockfishElo() / 100) * 100)) };
            TextView sfEloLabel = addSmallLabel(activity, strengthCard, sfEloText(selectedSfElo[0]), d);
            SeekBar sfEloSeek = addStyledSeekBar(activity, strengthCard, 19, (selectedSfElo[0] - 1300) / 100, accent, d);
            sfEloSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    selectedSfElo[0] = 1300 + progress * 100;
                    sfEloLabel.setText(sfEloText(selectedSfElo[0]));
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });
            enginePage.addView(strengthCard);
            pagesWrap.addView(enginePage);

            // ---------------- Tab 2: Extras ----------------
            LinearLayout extrasPage = new LinearLayout(activity);
            extrasPage.setOrientation(LinearLayout.VERTICAL);
            extrasPage.setVisibility(View.GONE);

            LinearLayout overlaysCard = makeSectionCard(activity, "BOARD & OVERLAYS", sectionBg, sectionStroke, accent, d);
            CheckBox hideOppoCb = addStyledCheckbox(activity, overlaysCard, "Hide Opponent Arrows",
                    Analysis.hideOpponentArrows(), accent, d);
            CheckBox threatArrowCb = addStyledCheckbox(activity, overlaysCard, "Show Opponent Threat Arrow",
                    Analysis.threatArrow(), accent, d);
            CheckBox mateBannerCb = addStyledCheckbox(activity, overlaysCard, "Show Mate Announcement",
                    Analysis.mateAnnouncement(), accent, d);
            CheckBox userArrowsCb = Features.arrowsPatched()
                    ? addStyledCheckbox(activity, overlaysCard, "Custom Arrows & Marks",
                    Features.isEnabled(Features.ARROWS), accent, d) : null;
            CheckBox coachCb = Features.unlimitedCoachPatched()
                    ? addStyledCheckbox(activity, overlaysCard, "Unlimited Coach",
                    Features.isEnabled(Features.UNLIMITED_COACH), accent, d) : null;
            CheckBox blindfoldCb = Features.blindfoldPatched()
                    ? addStyledCheckbox(activity, overlaysCard, "Blindfold Mode",
                    Blindfold.enabled(), accent, d) : null;
            CheckBox keepAwakeCb = Features.keepScreenOnPatched()
                    ? addStyledCheckbox(activity, overlaysCard, "Keep Screen On",
                    KeepScreenOn.enabled(), accent, d) : null;
            CheckBox coordsCb = Features.coordinatesPatched()
                    ? addStyledCheckbox(activity, overlaysCard, "All-Square Coordinates",
                    Coordinates.enabled(), accent, d) : null;
            CheckBox speakCoordsCb = addStyledCheckbox(activity, overlaysCard, "Speak Coordinates (On Tap)",
                    Speech.speakCoordinates(), accent, d);
            CheckBox speakNotationCb = addStyledCheckbox(activity, overlaysCard, "Speak Notation (On Move)",
                    Speech.speakNotation(), accent, d);
            extrasPage.addView(overlaysCard);

            TextView allSettingsLink = createPillButton(activity, "Open All Patch Settings →", d, sectionBg, sectionStroke);
            allSettingsLink.setTextColor(accent);
            LinearLayout.LayoutParams linkLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            linkLp.bottomMargin = Math.round(6 * d);
            allSettingsLink.setOnClickListener(v -> {
                dialog.dismiss();
                activity.startActivity(new Intent(activity, MorpheSettingsActivity.class));
            });
            extrasPage.addView(allSettingsLink, linkLp);

            TextView versionText = new TextView(activity);
            versionText.setText("Stockfish 19 NNUE • v" + BuildConfig.PATCH_VERSION);
            versionText.setTextSize(11.5f);
            versionText.setTextColor(TEXT_MUTED);
            versionText.setGravity(Gravity.CENTER);
            versionText.setPadding(0, Math.round(2 * d), 0, Math.round(4 * d));
            extrasPage.addView(versionText);
            pagesWrap.addView(extrasPage);

            // Wire up 3 tabs
            final View[] pages = { dashPage, enginePage, extrasPage };
            final String[] tabNames = { "Dashboard", "Engine", "Extras" };
            final TextView[] tabBtns = new TextView[3];
            for (int i = 0; i < 3; i++) {
                final int idx = i;
                TextView tb = new TextView(activity);
                tb.setText(tabNames[i]);
                tb.setTextSize(13f);
                tb.setTypeface(Typeface.DEFAULT_BOLD);
                tb.setGravity(Gravity.CENTER);
                tb.setPadding(0, Math.round(8 * d), 0, Math.round(8 * d));
                tb.setOnClickListener(v -> selectTab(idx, tabBtns, pages, accent, d));
                tabBtns[i] = tb;
                tabBar.addView(tb, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            selectTab(0, tabBtns, pages, accent, d);

            // Sticky footer: Cancel | Save
            LinearLayout btnRow = new LinearLayout(activity);
            btnRow.setOrientation(LinearLayout.HORIZONTAL);
            btnRow.setPadding(0, Math.round(10 * d), 0, 0);

            TextView cancelBtn = new TextView(activity);
            cancelBtn.setText("Cancel");
            cancelBtn.setTextSize(14.5f);
            cancelBtn.setTypeface(Typeface.DEFAULT_BOLD);
            cancelBtn.setTextColor(TEXT_SECONDARY);
            cancelBtn.setGravity(Gravity.CENTER);
            cancelBtn.setPadding(0, Math.round(11 * d), 0, Math.round(11 * d));
            cancelBtn.setBackground(roundRect(sectionBg, 10 * d, sectionStroke, Math.max(1, Math.round(1 * d))));
            LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cancelLp.setMarginEnd(Math.round(6 * d));
            cancelBtn.setOnClickListener(v -> dialog.dismiss());
            btnRow.addView(cancelBtn, cancelLp);

            TextView saveBtn = new TextView(activity);
            saveBtn.setText("Save");
            saveBtn.setTextSize(14.5f);
            saveBtn.setTypeface(Typeface.DEFAULT_BOLD);
            saveBtn.setTextColor(Color.WHITE);
            saveBtn.setGravity(Gravity.CENTER);
            saveBtn.setPadding(0, Math.round(11 * d), 0, Math.round(11 * d));
            saveBtn.setBackground(roundRect(accent, 10 * d, 0, 0));
            LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            saveLp.setMarginStart(Math.round(6 * d));
            saveBtn.setOnClickListener(v -> {
                Features.setEnabled(Features.STOCKFISH, masterCb.isChecked());
                Analysis.setArrows(arrowsCb.isChecked());
                Analysis.setHideOpponentArrows(hideOppoCb.isChecked());
                Analysis.setThreatArrow(threatArrowCb.isChecked());
                Analysis.setMateAnnouncement(mateBannerCb.isChecked());
                Analysis.setBar(evalBarCb.isChecked());
                Arrows.invalidateAll();
                Analysis.setDepthIndex(selectedDepthIdx[0]);
                Analysis.setStockfishElo(selectedSfElo[0]);
                Analysis.setLines(selectedLines[0]);
                if (userArrowsCb != null) Features.setEnabled(Features.ARROWS, userArrowsCb.isChecked());
                if (coachCb != null) Features.setEnabled(Features.UNLIMITED_COACH, coachCb.isChecked());
                if (blindfoldCb != null) Blindfold.setEnabled(blindfoldCb.isChecked());
                if (keepAwakeCb != null) KeepScreenOn.setEnabled(keepAwakeCb.isChecked());
                if (coordsCb != null) Coordinates.setEnabled(coordsCb.isChecked());
                Speech.setSpeakCoordinates(speakCoordsCb.isChecked());
                Speech.setSpeakNotation(speakNotationCb.isChecked());
                dialog.dismiss();
            });
            btnRow.addView(saveBtn, saveLp);
            outer.addView(btnRow);

            // Persistent credit line visible across all tabs
            TextView devText = new TextView(activity);
            devText.setText("Developed by PrathxmOp");
            devText.setTextSize(11.5f);
            devText.setTextColor(TEXT_MUTED);
            devText.setGravity(Gravity.CENTER);
            devText.setPadding(0, Math.round(8 * d), 0, Math.round(2 * d));
            outer.addView(devText);

            dialog.setContentView(outer);

            Window w = dialog.getWindow();
            if (w != null) {
                w.setBackgroundDrawableResource(android.R.color.transparent);
                int width = Math.min(Math.round(activity.getResources().getDisplayMetrics().widthPixels * 0.92f),
                        Math.round(420 * d));
                w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            dialog.show();
        } catch (Throwable ignored) {}
    }

    private static void selectTab(int active, TextView[] tabs, View[] pages, int accent, float d) {
        for (int i = 0; i < tabs.length; i++) {
            boolean on = (i == active);
            pages[i].setVisibility(on ? View.VISIBLE : View.GONE);
            tabs[i].setTextColor(on ? Color.WHITE : TEXT_SECONDARY);
            tabs[i].setBackground(on ? roundRect(accent, 8 * d, 0, 0) : null);
        }
    }

    private static LinearLayout makeSectionCard(Activity activity, String header, int cardBg,
                                                int strokeColor, int accent, float d) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = Math.round(12 * d);
        card.setPadding(p, Math.round(10 * d), p, Math.round(10 * d));
        card.setBackground(roundRect(cardBg, 12 * d, strokeColor, Math.max(1, Math.round(1 * d))));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Math.round(10 * d);
        card.setLayoutParams(lp);

        TextView tv = new TextView(activity);
        tv.setText(header);
        tv.setTextSize(11f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(accent);
        tv.setLetterSpacing(0.08f);
        tv.setPadding(0, 0, 0, Math.round(6 * d));
        card.addView(tv);
        return card;
    }

    private static String sfEloText(int elo) {
        return elo >= Analysis.SF_ELO_MAX ? "Stockfish Elo: Max (Full)" : "Stockfish Elo: " + elo;
    }

    private static String depthText(int idx) {
        if (idx < 0 || idx >= Analysis.DEPTHS.length) idx = 0;
        return "Search Depth: " + Analysis.DEPTH_NAMES[idx] + " (Depth " + Analysis.DEPTHS[idx] + ")";
    }

    private static SeekBar addStyledSeekBar(Activity activity, LinearLayout parent, int max,
                                            int progress, int accent, float d) {
        SeekBar seek = new SeekBar(activity);
        seek.setMax(max);
        seek.setProgress(progress);
        seek.setProgressTintList(ColorStateList.valueOf(accent));
        seek.setThumbTintList(ColorStateList.valueOf(accent));
        seek.setPadding(Math.round(4 * d), Math.round(2 * d), Math.round(4 * d), Math.round(6 * d));
        parent.addView(seek);
        return seek;
    }

    private static GradientDrawable roundRect(int fill, float radiusPx, int strokeColor, int strokePx) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(fill);
        bg.setCornerRadius(radiusPx);
        if (strokePx > 0 && strokeColor != 0) bg.setStroke(strokePx, strokeColor);
        return bg;
    }

    private static TextView createPillButton(Activity activity, String label, float d, int fill, int stroke) {
        TextView btn = new TextView(activity);
        btn.setText(label);
        btn.setTextSize(13f);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setTextColor(TEXT_PRIMARY);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(Math.round(12 * d), Math.round(9 * d), Math.round(12 * d), Math.round(9 * d));
        btn.setBackground(roundRect(fill, 10 * d, stroke, Math.max(1, Math.round(1 * d))));
        return btn;
    }

    private static TextView addSmallLabel(Activity activity, LinearLayout parent, String text, float d) {
        TextView tv = new TextView(activity);
        tv.setText(text);
        tv.setTextSize(12.5f);
        tv.setTextColor(TEXT_SECONDARY);
        tv.setPadding(0, Math.round(4 * d), 0, Math.round(4 * d));
        parent.addView(tv);
        return tv;
    }

    private static CheckBox addStyledCheckbox(Activity activity, LinearLayout parent, String label,
                                              boolean checked, int accent, float d) {
        CheckBox cb = new CheckBox(activity);
        cb.setText(" " + label);
        cb.setTextSize(13.5f);
        cb.setTextColor(TEXT_PRIMARY);
        cb.setChecked(checked);
        cb.setButtonTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{accent, 0xFF777777}
        ));
        cb.setPadding(Math.round(4 * d), Math.round(3 * d), 0, Math.round(3 * d));
        parent.addView(cb);
        return cb;
    }

    private static LinearLayout buildDashboardPage(Activity activity, Dialog dialog, int[] selectedChartSlot,
                                                   int sectionBg, int sectionStroke, int accent, float d) {
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);

        // 1. Evaluation Chart Card
        LinearLayout chartCard = makeSectionCard(activity, "EVALUATION CHART", sectionBg, sectionStroke, accent, d);
        LinearLayout chartHdr = new LinearLayout(activity);
        chartHdr.setOrientation(LinearLayout.HORIZONTAL);
        chartHdr.setGravity(Gravity.CENTER_VERTICAL);
        chartHdr.setPadding(0, 0, 0, Math.round(6 * d));

        TextView chartSub = new TextView(activity);
        chartSub.setTextSize(12f);
        chartSub.setTextColor(TEXT_SECONDARY);
        chartHdr.addView(chartSub, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView evalPill = new TextView(activity);
        evalPill.setTextSize(13f);
        evalPill.setTypeface(Typeface.DEFAULT_BOLD);
        evalPill.setPadding(Math.round(8 * d), Math.round(3 * d), Math.round(8 * d), Math.round(3 * d));
        evalPill.setBackground(roundRect(0xFF1A1816, 8 * d, sectionStroke, Math.max(1, Math.round(1 * d))));
        chartHdr.addView(evalPill);
        chartCard.addView(chartHdr);

        EvalSparklineView sparkline = new EvalSparklineView(activity, accent, d);
        LinearLayout.LayoutParams sparkLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(92 * d));
        chartCard.addView(sparkline, sparkLp);

        java.util.List<Analysis.GameRecord> recent = Analysis.recentGames();
        if (!recent.isEmpty()) {
            LinearLayout histRow = new LinearLayout(activity);
            histRow.setOrientation(LinearLayout.HORIZONTAL);
            histRow.setPadding(0, Math.round(6 * d), 0, 0);
            int totalSlots = 1 + recent.size();
            TextView[] slotBtns = new TextView[totalSlots];
            for (int i = 0; i < totalSlots; i++) {
                final int slot = i;
                String lbl = i == 0 ? "Now" : ("G" + i + " (" + recent.get(i - 1).evals.length + "m)");
                TextView sb = createPillButton(activity, lbl, d, sectionBg, sectionStroke);
                sb.setTextSize(11f);
                sb.setPadding(0, Math.round(4 * d), 0, Math.round(4 * d));
                sb.setOnClickListener(v -> {
                    selectedChartSlot[0] = slot;
                    for (int k = 0; k < slotBtns.length; k++) {
                        boolean on = (k == slot);
                        slotBtns[k].setTextColor(on ? Color.WHITE : TEXT_SECONDARY);
                        slotBtns[k].setBackground(on
                                ? roundRect(accent, 8 * d, 0, 0)
                                : roundRect(0xFF1A1816, 8 * d, sectionStroke, Math.max(1, Math.round(1 * d))));
                    }
                });
                slotBtns[i] = sb;
                boolean on = (i == selectedChartSlot[0]);
                sb.setTextColor(on ? Color.WHITE : TEXT_SECONDARY);
                sb.setBackground(on
                        ? roundRect(accent, 8 * d, 0, 0)
                        : roundRect(0xFF1A1816, 8 * d, sectionStroke, Math.max(1, Math.round(1 * d))));
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (i > 0) slp.setMarginStart(Math.round(4 * d));
                histRow.addView(sb, slp);
            }
            chartCard.addView(histRow);
        }
        page.addView(chartCard);

        // 2. Live Position Intel Card
        LinearLayout intelCard = makeSectionCard(activity, "POSITION INTEL", sectionBg, sectionStroke, accent, d);
        TextView posTv = new TextView(activity);
        posTv.setTextSize(13f);
        posTv.setTypeface(Typeface.DEFAULT_BOLD);
        posTv.setTextColor(TEXT_PRIMARY);
        posTv.setPadding(0, 0, 0, Math.round(4 * d));
        intelCard.addView(posTv);

        TextView phaseAccTv = new TextView(activity);
        phaseAccTv.setTextSize(12f);
        phaseAccTv.setTextColor(TEXT_SECONDARY);
        intelCard.addView(phaseAccTv);
        page.addView(intelCard);

        final android.os.Handler dashHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable[] ticker = new Runnable[1];
        Runnable updateDash = () -> {
            int slot = selectedChartSlot[0];
            Analysis.GameRecord rec = (slot > 0 && slot - 1 < recent.size()) ? recent.get(slot - 1) : null;
            boolean flipped = rec != null
                    ? !rec.playerIsWhite
                    : (activity.getWindow() != null && Arrows.isBoardFlipped(activity.getWindow().getDecorView()));
            float[] rawHist = rec != null ? (rec.evals != null ? rec.evals : new float[0]) : Analysis.evalHistory();
            int acc = Analysis.estimatedAccuracyPercent(rawHist, !flipped);
            float[] hist = rawHist.clone();
            if (flipped) {
                for (int i = 0; i < hist.length; i++) hist[i] = -hist[i];
            }
            String prefix = rec != null ? ("Game " + slot + " · ") : "Full game · ";
            String accStr = acc >= 0 ? (" · " + acc + "% Acc") : "";
            chartSub.setText(prefix + hist.length + "m" + accStr + " (" + (flipped ? "Black" : "White") + ")");
            float eval = rec != null ? (flipped ? -rec.lastEval : rec.lastEval)
                    : (flipped ? -Analysis.lastEvalScore() : Analysis.lastEvalScore());
            int mate = rec != null ? (flipped ? -rec.lastMate : rec.lastMate)
                    : (flipped ? -Analysis.lastMate() : Analysis.lastMate());
            String evalStr = mate != 0 ? (mate > 0 ? "+M" + mate : "-M" + (-mate))
                    : String.format(java.util.Locale.ROOT, "%+.2f", eval);
            int evalColor = (mate > 0 || (mate == 0 && eval > 0.2f)) ? 0xFF81B64C
                    : ((mate < 0 || (mate == 0 && eval < -0.2f)) ? 0xFFE57373 : TEXT_PRIMARY);
            evalPill.setText(evalStr);
            evalPill.setTextColor(evalColor);
            sparkline.updateData(hist);

            String fen = Analysis.currentFen();
            boolean analysisActive = Analysis.isAnalysisScreenActive();
            if (fen == null) {
                posTv.setText("Open a board or game to view intel");
                posTv.setTextColor(TEXT_SECONDARY);
                phaseAccTv.setText("");
            } else {
                boolean whiteTurn = fen.indexOf(" b ") < 0;
                String turnStr = (whiteTurn ? "White" : "Black") + " to move";
                int mat = Analysis.materialBalance(fen, !flipped);
                String matStr = mat == 0 ? "Even" : (mat > 0 ? ("+" + mat + " Mat") : (mat + " Mat"));
                String tail;
                if (!analysisActive) {
                    tail = "Live Board";
                } else if (!Analysis.enabled()) {
                    tail = "Engine Off";
                } else {
                    String best = Analysis.lastBestMove();
                    tail = best.isEmpty() ? "Analyzing..." : ("Best: " + best + " · D" + Analysis.lastDepth());
                }
                posTv.setText(turnStr + " · " + matStr + " · " + tail);
                posTv.setTextColor(TEXT_PRIMARY);

                String phase = Analysis.gamePhaseLabel(fen);
                if (!analysisActive) {
                    phaseAccTv.setText(phase + " · Engine disabled on live games");
                    phaseAccTv.setTextColor(TEXT_SECONDARY);
                } else {
                    String accLabel = acc >= 0 ? (acc + "% Acc") : "Acc --";
                    if (Analysis.isRecentBlunder()) {
                        String who = Analysis.lastBlunderByPlayer() ? "You" : "Opp";
                        phaseAccTv.setText(phase + " · " + accLabel + " · Blunder (" + who + " -"
                                + String.format(java.util.Locale.ROOT, "%.1f", Analysis.lastBlunderLoss()) + ")");
                        phaseAccTv.setTextColor(Analysis.lastBlunderByPlayer() ? 0xFFE57373 : 0xFFFFB74D);
                    } else {
                        phaseAccTv.setText(phase + " · " + accLabel);
                        phaseAccTv.setTextColor(TEXT_SECONDARY);
                    }
                }
            }
        };

        updateDash.run();
        ticker[0] = () -> {
            if (!dialog.isShowing()) return;
            updateDash.run();
            dashHandler.postDelayed(ticker[0], 500L);
        };
        dashHandler.postDelayed(ticker[0], 500L);
        dialog.setOnDismissListener(dInterface -> dashHandler.removeCallbacks(ticker[0]));

        return page;
    }

    private static final class EvalSparklineView extends View {
        private float[] data = new float[0];
        private final int accent;
        private final float d;
        private final android.graphics.Paint gridPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint linePaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint fillPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint dotPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint textPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path linePath = new android.graphics.Path();
        private final android.graphics.Path fillPath = new android.graphics.Path();

        EvalSparklineView(Activity activity, int accent, float d) {
            super(activity);
            this.accent = accent;
            this.d = d;
            gridPaint.setColor(0x33FFFFFF);
            gridPaint.setStrokeWidth(Math.max(1f, d));
            linePaint.setStyle(android.graphics.Paint.Style.STROKE);
            linePaint.setStrokeWidth(2.4f * d);
            linePaint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            linePaint.setStrokeJoin(android.graphics.Paint.Join.ROUND);
            linePaint.setColor(accent);
            fillPaint.setStyle(android.graphics.Paint.Style.FILL);
            textPaint.setColor(0x88FFFFFF);
            textPaint.setTextSize(11f * d);
            textPaint.setTextAlign(android.graphics.Paint.Align.CENTER);
        }

        void updateData(float[] next) {
            this.data = next != null ? next : new float[0];
            invalidate();
        }

        @Override
        protected void onDraw(android.graphics.Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float padX = 6f * d, padY = 8f * d;
            float usableW = Math.max(1f, w - 2f * padX);
            float usableH = Math.max(1f, h - 2f * padY);
            float midY = padY + usableH * 0.5f;

            canvas.drawLine(padX, midY, w - padX, midY, gridPaint);
            if (data.length < 2) {
                String msg = !Analysis.isAnalysisScreenActive()
                        ? "Engine chart disabled in live games"
                        : (data.length == 1 ? "Step to next move for chart…" : "Waiting for analysis…");
                canvas.drawText(msg, w * 0.5f, midY + 4f * d, textPaint);
                return;
            }
            linePath.reset();
            fillPath.reset();
            float lastX = padX, lastY = midY;
            for (int i = 0; i < data.length; i++) {
                float x = padX + (usableW * i) / (data.length - 1);
                float clamped = Math.max(-10f, Math.min(10f, data[i]));
                float y = midY - (clamped / 10f) * (usableH * 0.46f);
                if (i == 0) {
                    linePath.moveTo(x, y);
                    fillPath.moveTo(x, midY);
                    fillPath.lineTo(x, y);
                } else {
                    linePath.lineTo(x, y);
                    fillPath.lineTo(x, y);
                }
                lastX = x;
                lastY = y;
            }
            fillPath.lineTo(lastX, midY);
            fillPath.close();

            boolean winning = data[data.length - 1] >= 0f;
            int strokeCol = winning ? accent : 0xFFE57373;
            linePaint.setColor(strokeCol);
            fillPaint.setColor((strokeCol & 0x00FFFFFF) | 0x30000000);
            dotPaint.setColor(strokeCol);
            canvas.drawPath(fillPath, fillPaint);
            canvas.drawPath(linePath, linePaint);
            canvas.drawCircle(lastX, lastY, 4f * d, dotPaint);
        }
    }
}
