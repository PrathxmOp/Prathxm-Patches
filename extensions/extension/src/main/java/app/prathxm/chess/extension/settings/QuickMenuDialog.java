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
import app.prathxm.chess.extension.misc.KeepScreenOn;
import app.prathxm.chess.extension.stockfish.Analysis;
import app.prathxm.chess.extension.theme.Accent;
import app.prathxm.chess.extension.theme.Amoled;

/**
 * Refined quick settings dialog shown on long-press of the top bar,
 * styled after the classic Chess.com dark Engine Settings dialog.
 */
public final class QuickMenuDialog {
    private static final int CHESS_GREEN = 0xFF81B64C;
    private static final int DIALOG_BG = 0xFF262421;
    private static final int TEXT_PRIMARY = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFFBBBBBB;
    private static final int TEXT_MUTED = 0xFF888888;
    private static final int DIVIDER = 0xFF3A3835;

    private QuickMenuDialog() {}

    public static void show(Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        try {
            final float d = activity.getResources().getDisplayMetrics().density;
            final int accent = Accent.enabled() ? Accent.color() : CHESS_GREEN;
            final int bgColor = Amoled.enabled() ? 0xFF0E0E0E : DIALOG_BG;

            Dialog dialog = new Dialog(activity);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

            ScrollView scroll = new ScrollView(activity);
            scroll.setVerticalScrollBarEnabled(true);
            scroll.setScrollbarFadingEnabled(false);

            LinearLayout root = new LinearLayout(activity);
            root.setOrientation(LinearLayout.VERTICAL);
            int pad = Math.round(20 * d);
            root.setPadding(pad, Math.round(18 * d), pad, Math.round(16 * d));

            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setColor(bgColor);
            cardBg.setCornerRadius(16 * d);
            if (Amoled.enabled()) {
                cardBg.setStroke(Math.round(1 * d), 0xFF222222);
            }
            root.setBackground(cardBg);

            // Title
            TextView title = new TextView(activity);
            title.setText("Engine Settings");
            title.setTextSize(20f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(TEXT_PRIMARY);
            title.setPadding(0, 0, 0, Math.round(8 * d));
            root.addView(title);

            // Quick Actions row (Copy FEN | Open in Lichess)
            if (Features.stockfishPatched()) {
                LinearLayout quickRow = new LinearLayout(activity);
                quickRow.setOrientation(LinearLayout.HORIZONTAL);
                quickRow.setPadding(0, 0, 0, Math.round(8 * d));

                TextView copyFenBtn = createPillButton(activity, "Copy FEN", d, Amoled.enabled());
                copyFenBtn.setOnClickListener(v -> Analysis.copyFen(activity));
                LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                copyLp.setMargins(0, 0, Math.round(6 * d), 0);
                quickRow.addView(copyFenBtn, copyLp);

                TextView lichessBtn = createPillButton(activity, "Open in Lichess", d, Amoled.enabled());
                lichessBtn.setOnClickListener(v -> {
                    dialog.dismiss();
                    Analysis.openInLichess(activity);
                });
                LinearLayout.LayoutParams lichessLp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lichessLp.setMargins(Math.round(6 * d), 0, 0, 0);
                quickRow.addView(lichessBtn, lichessLp);

                root.addView(quickRow);
            }

            // Section 1: Analysis & Display
            addSectionHeader(activity, root, "ANALYSIS & DISPLAY", accent, d);

            CheckBox masterCb = addStyledCheckbox(activity, root, "Enable Stockfish Analysis",
                    Features.isEnabled(Features.STOCKFISH), accent, d);
            CheckBox arrowsCb = addStyledCheckbox(activity, root, "Show Best Move Arrows",
                    Analysis.arrows(), accent, d);
            CheckBox evalBarCb = addStyledCheckbox(activity, root, "Show Evaluation Bar",
                    Analysis.bar(), accent, d);

            // Section 2: Engine Configuration
            addSectionHeader(activity, root, "ENGINE CONFIGURATION", accent, d);

            final int[] selectedDepthIdx = { Analysis.depthIndex() };
            if (selectedDepthIdx[0] < 0 || selectedDepthIdx[0] >= Analysis.DEPTHS.length) {
                selectedDepthIdx[0] = 2;
            }
            TextView depthLabel = new TextView(activity);
            depthLabel.setText(depthText(selectedDepthIdx[0]));
            depthLabel.setTextSize(14f);
            depthLabel.setTextColor(TEXT_PRIMARY);
            depthLabel.setPadding(0, Math.round(6 * d), 0, Math.round(4 * d));
            root.addView(depthLabel);

            SeekBar depthSeek = addStyledSeekBar(activity, root, Analysis.DEPTHS.length - 1,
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

            // Collapsible Advanced Settings
            LinearLayout advContainer = new LinearLayout(activity);
            advContainer.setOrientation(LinearLayout.VERTICAL);
            advContainer.setVisibility(View.GONE);

            TextView advToggle = new TextView(activity);
            advToggle.setText("Show Advanced Settings");
            advToggle.setTextSize(14f);
            advToggle.setTypeface(Typeface.DEFAULT_BOLD);
            advToggle.setTextColor(accent);
            advToggle.setPadding(0, Math.round(12 * d), 0, Math.round(4 * d));
            advToggle.setOnClickListener(v -> {
                if (advContainer.getVisibility() == View.GONE) {
                    advContainer.setVisibility(View.VISIBLE);
                    advToggle.setText("Hide Advanced Settings");
                } else {
                    advContainer.setVisibility(View.GONE);
                    advToggle.setText("Show Advanced Settings");
                }
            });
            root.addView(advToggle);

            // MultiPV SeekBar inside Advanced Settings
            final int[] selectedLines = { Math.max(1, Math.min(3, Analysis.lines())) };
            TextView linesLabel = new TextView(activity);
            linesLabel.setText("Analysis Lines (MultiPV): " + selectedLines[0]);
            linesLabel.setTextSize(14f);
            linesLabel.setTextColor(TEXT_PRIMARY);
            linesLabel.setPadding(0, Math.round(8 * d), 0, Math.round(4 * d));
            advContainer.addView(linesLabel);

            SeekBar linesSeek = addStyledSeekBar(activity, advContainer, 2, selectedLines[0] - 1, accent, d);
            linesSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    selectedLines[0] = progress + 1;
                    linesLabel.setText("Analysis Lines (MultiPV): " + selectedLines[0]);
                }

                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });

            CheckBox hideOppoCb = addStyledCheckbox(activity, advContainer, "Hide Opponent Arrows",
                    Analysis.hideOpponentArrows(), accent, d);

            CheckBox threatArrowCb = addStyledCheckbox(activity, advContainer, "Show Opponent Threat Arrow",
                    Analysis.threatArrow(), accent, d);

            CheckBox mateBannerCb = addStyledCheckbox(activity, advContainer, "Show Mate Announcement",
                    Analysis.mateAnnouncement(), accent, d);

            CheckBox userArrowsCb = Features.arrowsPatched()
                    ? addStyledCheckbox(activity, advContainer, "Custom Arrows & Marks",
                    Features.isEnabled(Features.ARROWS), accent, d)
                    : null;

            CheckBox coachCb = Features.unlimitedCoachPatched()
                    ? addStyledCheckbox(activity, advContainer, "Unlimited Coach",
                    Features.isEnabled(Features.UNLIMITED_COACH), accent, d)
                    : null;

            CheckBox blindfoldCb = Features.blindfoldPatched()
                    ? addStyledCheckbox(activity, advContainer, "Blindfold Mode",
                    Blindfold.enabled(), accent, d)
                    : null;

            CheckBox keepAwakeCb = Features.keepScreenOnPatched()
                    ? addStyledCheckbox(activity, advContainer, "Keep Screen On",
                    KeepScreenOn.enabled(), accent, d)
                    : null;

            CheckBox coordsCb = Features.coordinatesPatched()
                    ? addStyledCheckbox(activity, advContainer, "All-Square Coordinates",
                    Coordinates.enabled(), accent, d)
                    : null;

            TextView allSettingsLink = new TextView(activity);
            allSettingsLink.setText("Open All Patch Settings →");
            allSettingsLink.setTextSize(13f);
            allSettingsLink.setTypeface(Typeface.DEFAULT_BOLD);
            allSettingsLink.setTextColor(accent);
            allSettingsLink.setPadding(0, Math.round(10 * d), 0, Math.round(4 * d));
            allSettingsLink.setOnClickListener(v -> {
                dialog.dismiss();
                activity.startActivity(new Intent(activity, MorpheSettingsActivity.class));
            });
            advContainer.addView(allSettingsLink);

            root.addView(advContainer);

            // Section 3: Credits
            addSectionHeader(activity, root, "CREDITS", accent, d);

            TextView devText = new TextView(activity);
            devText.setText("Developed by PrathxmOp");
            devText.setTextSize(13f);
            devText.setTypeface(Typeface.DEFAULT_BOLD);
            devText.setTextColor(TEXT_PRIMARY);
            devText.setPadding(0, Math.round(2 * d), 0, Math.round(2 * d));
            root.addView(devText);

            TextView engineText = new TextView(activity);
            engineText.setText("Engine: Stockfish 19 NNUE");
            engineText.setTextSize(12f);
            engineText.setTextColor(TEXT_SECONDARY);
            engineText.setPadding(0, 0, 0, Math.round(2 * d));
            root.addView(engineText);

            TextView versionText = new TextView(activity);
            versionText.setText("Patch Version: v" + BuildConfig.PATCH_VERSION);
            versionText.setTextSize(12f);
            versionText.setTextColor(TEXT_MUTED);
            versionText.setPadding(0, 0, 0, Math.round(12 * d));
            root.addView(versionText);

            // Divider
            View divider = new View(activity);
            divider.setBackgroundColor(DIVIDER);
            LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Math.round(1 * d)));
            divLp.setMargins(0, 0, 0, Math.round(12 * d));
            root.addView(divider, divLp);

            // Bottom Button Row: All Settings | Cancel | Save
            LinearLayout btnRow = new LinearLayout(activity);
            btnRow.setOrientation(LinearLayout.HORIZONTAL);
            btnRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView allBtn = new TextView(activity);
            allBtn.setText("All Settings");
            allBtn.setTextSize(14f);
            allBtn.setTextColor(TEXT_SECONDARY);
            allBtn.setPadding(0, Math.round(10 * d), Math.round(12 * d), Math.round(10 * d));
            allBtn.setOnClickListener(v -> {
                dialog.dismiss();
                activity.startActivity(new Intent(activity, MorpheSettingsActivity.class));
            });
            btnRow.addView(allBtn);

            View spacer = new View(activity);
            btnRow.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

            TextView cancelBtn = new TextView(activity);
            cancelBtn.setText("Cancel");
            cancelBtn.setTextSize(14f);
            cancelBtn.setTypeface(Typeface.DEFAULT_BOLD);
            cancelBtn.setTextColor(TEXT_SECONDARY);
            cancelBtn.setPadding(Math.round(14 * d), Math.round(10 * d), Math.round(14 * d), Math.round(10 * d));
            cancelBtn.setOnClickListener(v -> dialog.dismiss());
            btnRow.addView(cancelBtn);

            TextView saveBtn = new TextView(activity);
            saveBtn.setText("Save");
            saveBtn.setTextSize(14f);
            saveBtn.setTypeface(Typeface.DEFAULT_BOLD);
            saveBtn.setTextColor(Color.WHITE);
            saveBtn.setPadding(Math.round(20 * d), Math.round(10 * d), Math.round(20 * d), Math.round(10 * d));
            GradientDrawable saveBg = new GradientDrawable();
            saveBg.setColor(accent);
            saveBg.setCornerRadius(8 * d);
            saveBtn.setBackground(saveBg);
            saveBtn.setOnClickListener(v -> {
                Features.setEnabled(Features.STOCKFISH, masterCb.isChecked());
                Analysis.setArrows(arrowsCb.isChecked());
                Analysis.setHideOpponentArrows(hideOppoCb.isChecked());
                Analysis.setThreatArrow(threatArrowCb.isChecked());
                Analysis.setMateAnnouncement(mateBannerCb.isChecked());
                Analysis.setBar(evalBarCb.isChecked());
                Arrows.invalidateAll();
                Analysis.setDepthIndex(selectedDepthIdx[0]);
                Analysis.setLines(selectedLines[0]);
                if (userArrowsCb != null) Features.setEnabled(Features.ARROWS, userArrowsCb.isChecked());
                if (coachCb != null) Features.setEnabled(Features.UNLIMITED_COACH, coachCb.isChecked());
                if (blindfoldCb != null) Blindfold.setEnabled(blindfoldCb.isChecked());
                if (keepAwakeCb != null) KeepScreenOn.setEnabled(keepAwakeCb.isChecked());
                if (coordsCb != null) Coordinates.setEnabled(coordsCb.isChecked());
                dialog.dismiss();
            });
            btnRow.addView(saveBtn);

            root.addView(btnRow);
            scroll.addView(root);
            dialog.setContentView(scroll);

            Window w = dialog.getWindow();
            if (w != null) {
                w.setBackgroundDrawableResource(android.R.color.transparent);
                int width = Math.min(Math.round(activity.getResources().getDisplayMetrics().widthPixels * 0.90f),
                        Math.round(380 * d));
                w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            dialog.show();
        } catch (Throwable ignored) {}
    }

    private static TextView createPillButton(Activity activity, String label, float d, boolean amoled) {
        TextView btn = new TextView(activity);
        btn.setText(label);
        btn.setTextSize(13f);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setTextColor(TEXT_PRIMARY);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(Math.round(12 * d), Math.round(8 * d), Math.round(12 * d), Math.round(8 * d));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(amoled ? 0xFF1A1A1A : 0xFF312E2B);
        bg.setCornerRadius(8 * d);
        bg.setStroke(Math.max(1, Math.round(1 * d)), DIVIDER);
        btn.setBackground(bg);
        return btn;
    }

    private static String depthText(int idx) {
        if (idx < 0 || idx >= Analysis.DEPTHS.length) idx = 0;
        return "Search Depth: " + Analysis.DEPTH_NAMES[idx] + " (Depth " + Analysis.DEPTHS[idx] + ")";
    }

    private static void addSectionHeader(Activity activity, LinearLayout parent, String title, int color, float d) {
        TextView tv = new TextView(activity);
        tv.setText(title);
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(color);
        tv.setLetterSpacing(0.08f);
        tv.setPadding(0, Math.round(10 * d), 0, Math.round(4 * d));
        parent.addView(tv);
    }

    private static CheckBox addStyledCheckbox(Activity activity, LinearLayout parent, String label,
                                              boolean checked, int accent, float d) {
        CheckBox cb = new CheckBox(activity);
        cb.setText(" " + label);
        cb.setTextSize(14f);
        cb.setTextColor(TEXT_PRIMARY);
        cb.setChecked(checked);
        cb.setButtonTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{accent, 0xFF777777}
        ));
        cb.setPadding(Math.round(4 * d), Math.round(4 * d), 0, Math.round(4 * d));
        parent.addView(cb);
        return cb;
    }

    private static SeekBar addStyledSeekBar(Activity activity, LinearLayout parent, int max,
                                            int progress, int accent, float d) {
        SeekBar seek = new SeekBar(activity);
        seek.setMax(max);
        seek.setProgress(progress);
        seek.setProgressTintList(ColorStateList.valueOf(accent));
        seek.setThumbTintList(ColorStateList.valueOf(accent));
        seek.setPadding(Math.round(4 * d), Math.round(4 * d), Math.round(4 * d), Math.round(6 * d));
        parent.addView(seek);
        return seek;
    }
}
