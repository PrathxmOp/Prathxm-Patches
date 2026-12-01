/*
 * Copyright 2026 PrathxmOp
 * https://github.com/PrathxmOp/Prathxm-Patches
 */

package app.prathxm.chess.extension.crash;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

public class CrashActivity extends Activity {

    private static final int BG_DARK = Color.parseColor("#0F1115");
    private static final int CARD_BG = Color.parseColor("#171A21");
    private static final int CARD_BORDER = Color.parseColor("#262B36");
    private static final int CODE_BG = Color.parseColor("#12141A");
    private static final int TEXT_PRIMARY = Color.parseColor("#F1F5F9");
    private static final int TEXT_SECONDARY = Color.parseColor("#94A3B8");
    private static final int TEXT_CODE = Color.parseColor("#CBD5E1");
    private static final int ACCENT_RED = Color.parseColor("#F87171");
    private static final int ACCENT_RED_BG = Color.parseColor("#2A1619");
    private static final int ACCENT_GREEN = Color.parseColor("#81B64C");
    private static final int BTN_SECONDARY_BG = Color.parseColor("#222733");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Window window = getWindow();
        if (window != null) {
            window.setStatusBarColor(BG_DARK);
            window.setNavigationBarColor(BG_DARK);
        }

        String errorLog = getIntent().getStringExtra("error_log");
        if (errorLog == null || errorLog.trim().isEmpty()) {
            errorLog = "No crash log found.";
        }

        String appVersion = "Unknown";
        try {
            appVersion = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
        }

        String patchVersion = "1.14.0";
        try {
            Class<?> buildConfigClass = Class.forName("app.prathxm.chess.extension.BuildConfig");
            patchVersion = (String) buildConfigClass.getField("PATCH_VERSION").get(null);
        } catch (Exception ignored) {
        }

        String deviceModel = Build.MODEL;
        String androidVersion = Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")";

        final String diagnosticInfo = "--- DIAGNOSTIC INFO ---\n"
                + "App Version: " + appVersion + "\n"
                + "Patch Version: " + patchVersion + "\n"
                + "Device: " + deviceModel + "\n"
                + "Android: " + androidVersion + "\n"
                + "-----------------------\n\n"
                + errorLog;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG_DARK);
        root.setPadding(dp(20), dp(24), dp(20), dp(20));
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT_WATCH) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                int top = insets.getSystemWindowInsetTop();
                int bottom = insets.getSystemWindowInsetBottom();
                v.setPadding(dp(20), Math.max(dp(24), top + dp(16)), dp(20), Math.max(dp(20), bottom + dp(12)));
                return insets.consumeSystemWindowInsets();
            });
        }

        // Top badge + title
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        headerLp.bottomMargin = dp(16);
        header.setLayoutParams(headerLp);

        TextView badge = new TextView(this);
        badge.setText("APP CRASHED");
        badge.setTextColor(ACCENT_RED);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setLetterSpacing(0.08f);
        badge.setPadding(dp(12), dp(5), dp(12), dp(5));
        badge.setBackground(roundedRect(ACCENT_RED_BG, Color.parseColor("#4D2328"), dp(20)));
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        badgeLp.bottomMargin = dp(10);
        badge.setLayoutParams(badgeLp);
        header.addView(badge);

        TextView title = new TextView(this);
        title.setText("Something went wrong");
        title.setTextColor(TEXT_PRIMARY);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        title.setGravity(Gravity.CENTER);
        header.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("An unexpected error stopped Chess.com. You can copy or report the diagnostic log below.");
        subtitle.setTextColor(TEXT_SECONDARY);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(dp(8), dp(6), dp(8), 0);
        header.addView(subtitle);

        root.addView(header);

        // Diagnostic info summary card
        LinearLayout infoCard = new LinearLayout(this);
        infoCard.setOrientation(LinearLayout.VERTICAL);
        infoCard.setBackground(roundedRect(CARD_BG, CARD_BORDER, dp(12)));
        infoCard.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        infoLp.bottomMargin = dp(12);
        infoCard.setLayoutParams(infoLp);

        infoCard.addView(createInfoRow("App", appVersion, "Patches", patchVersion));
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6)));
        infoCard.addView(spacer);
        infoCard.addView(createInfoRow("Device", deviceModel, "Android", androidVersion));
        root.addView(infoCard);

        // Stack trace container
        LinearLayout logCard = new LinearLayout(this);
        logCard.setOrientation(LinearLayout.VERTICAL);
        logCard.setBackground(roundedRect(CODE_BG, CARD_BORDER, dp(12)));
        LinearLayout.LayoutParams logCardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f
        );
        logCardLp.bottomMargin = dp(16);
        logCard.setLayoutParams(logCardLp);

        TextView logHeader = new TextView(this);
        logHeader.setText("STACK TRACE");
        logHeader.setTextColor(TEXT_SECONDARY);
        logHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        logHeader.setTypeface(Typeface.DEFAULT_BOLD);
        logHeader.setLetterSpacing(0.08f);
        logHeader.setPadding(dp(14), dp(10), dp(14), dp(8));
        logCard.addView(logHeader);

        View divider = new View(this);
        divider.setBackgroundColor(CARD_BORDER);
        divider.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
        logCard.addView(divider);

        ScrollView vScroll = new ScrollView(this);
        vScroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f
        ));
        vScroll.setPadding(dp(14), dp(10), dp(14), dp(12));

        HorizontalScrollView hScroll = new HorizontalScrollView(this);
        hScroll.setLayoutParams(new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        TextView logView = new TextView(this);
        logView.setText(errorLog);
        logView.setTextColor(TEXT_CODE);
        logView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        logView.setTypeface(Typeface.MONOSPACE);
        logView.setLineSpacing(dp(2), 1.0f);
        logView.setTextIsSelectable(true);

        hScroll.addView(logView);
        vScroll.addView(hScroll);
        logCard.addView(vScroll);
        root.addView(logCard);

        // Primary actions row
        LinearLayout actionsRow = new LinearLayout(this);
        actionsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        actionsLp.bottomMargin = dp(10);
        actionsRow.setLayoutParams(actionsLp);

        Button btnCopy = createButton("Copy Logs", BTN_SECONDARY_BG, TEXT_PRIMARY, CARD_BORDER);
        LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(0, dp(46), 1.0f);
        copyLp.rightMargin = dp(6);
        btnCopy.setLayoutParams(copyLp);
        btnCopy.setOnClickListener(v -> {
            copyToClipboard(diagnosticInfo);
            btnCopy.setText("Copied!");
            v.postDelayed(() -> btnCopy.setText("Copy Logs"), 1800);
            Toast.makeText(this, "Crash log copied to clipboard", Toast.LENGTH_SHORT).show();
        });
        actionsRow.addView(btnCopy);

        Button btnReport = createButton("Report Issue", ACCENT_GREEN, Color.parseColor("#0F1115"), 0);
        LinearLayout.LayoutParams reportLp = new LinearLayout.LayoutParams(0, dp(46), 1.2f);
        reportLp.leftMargin = dp(6);
        btnReport.setLayoutParams(reportLp);
        final String finalAppVersion = appVersion;
        btnReport.setOnClickListener(v -> {
            copyToClipboard(diagnosticInfo);
            String githubUrl = "https://github.com/PrathxmOp/Prathxm-Patches/issues/new";
            String titleParam = "[Crash Report] " + finalAppVersion + " Unexpected Crash";
            try {
                githubUrl += "?template=bug_report.yml&title=" + URLEncoder.encode(titleParam, "UTF-8");
            } catch (UnsupportedEncodingException ignored) {
            }
            Toast.makeText(this, "Logs copied! Paste into \"Error logs\" on GitHub.", Toast.LENGTH_LONG).show();
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(githubUrl));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        });
        actionsRow.addView(btnReport);
        root.addView(actionsRow);

        // Restart button
        Button btnRestart = createButton("Restart Chess.com", Color.TRANSPARENT, TEXT_SECONDARY, CARD_BORDER);
        btnRestart.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(42)
        ));
        btnRestart.setOnClickListener(v -> {
            Intent launch = getPackageManager().getLaunchIntentForPackage(getPackageName());
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(launch);
            }
            finish();
        });
        root.addView(btnRestart);

        setContentView(root);
    }

    private LinearLayout createInfoRow(String leftLabel, String leftVal, String rightLabel, String rightVal) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        row.addView(createInfoCell(leftLabel, leftVal));
        row.addView(createInfoCell(rightLabel, rightVal));
        return row;
    }

    private LinearLayout createInfoCell(String label, String value) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f));

        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextColor(TEXT_SECONDARY);
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        cell.addView(lbl);

        TextView val = new TextView(this);
        val.setText(value);
        val.setTextColor(TEXT_PRIMARY);
        val.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        val.setTypeface(Typeface.DEFAULT_BOLD);
        cell.addView(val);

        return cell;
    }

    private Button createButton(String text, int bgColor, int textColor, int strokeColor) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextColor(textColor);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setStateListAnimator(null);

        GradientDrawable base = roundedRect(bgColor, strokeColor, dp(10));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Drawable ripple = new RippleDrawable(
                    ColorStateList.valueOf(Color.parseColor("#33FFFFFF")),
                    base,
                    roundedRect(Color.WHITE, 0, dp(10))
            );
            button.setBackground(ripple);
        } else {
            button.setBackground(base);
        }
        return button;
    }

    private GradientDrawable roundedRect(int fillColor, int strokeColor, int radiusPx) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fillColor);
        drawable.setCornerRadius(radiusPx);
        if (strokeColor != 0) {
            drawable.setStroke(dp(1), strokeColor);
        }
        return drawable;
    }

    private void copyToClipboard(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Chess App Crash Log", text));
        }
    }

    private int dp(float dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics()
        );
    }
}
