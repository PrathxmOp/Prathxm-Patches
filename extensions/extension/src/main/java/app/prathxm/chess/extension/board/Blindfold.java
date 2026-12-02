package app.prathxm.chess.extension.board;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;

import app.prathxm.chess.extension.Features;
import app.prathxm.chess.extension.Utils;

/** Hides all piece sprites on the board while keeping squares, coordinates and moves active. */
public final class Blindfold {
    private Blindfold() {}

    public static boolean enabled() {
        return Features.blindfoldPatched() && Features.isEnabled(Features.BLINDFOLD);
    }

    public static void setEnabled(boolean on) {
        Features.setEnabled(Features.BLINDFOLD, on);
        Activity activity = Utils.topActivity();
        if (activity != null && activity.getWindow() != null) {
            invalidateTree(activity.getWindow().getDecorView());
        }
    }

    private static void invalidateTree(View view) {
        if (view == null) return;
        view.invalidate();
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                invalidateTree(group.getChildAt(i));
            }
        }
    }
}
