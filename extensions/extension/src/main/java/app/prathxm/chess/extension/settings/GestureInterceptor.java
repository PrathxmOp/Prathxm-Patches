/*
 * Copyright 2026 PrathxmOp
 * https://github.com/PrathxmOp/Prathxm-Patches
 */

package app.prathxm.chess.extension.settings;

import android.app.Activity;
import android.view.GestureDetector;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import app.prathxm.chess.extension.Utils;
import app.prathxm.chess.extension.stockfish.Analysis;

/**
 * Opens Prathxm Patches settings when the user long-presses the top bar / Chess.com logo area.
 */
public final class GestureInterceptor {

    private static final float TOP_BAR_HEIGHT_DP = 100f;

    private GestureInterceptor() {
    }

    public static void attach(Activity activity) {
        if (activity == null || activity instanceof MorpheSettingsActivity) return;
        String name = activity.getClass().getName();
        if (name.startsWith("app.prathxm.chess.extension.")) return;

        try {
            Window window = activity.getWindow();
            if (window == null) return;
            Window.Callback original = window.getCallback();
            if (original == null) return;

            if (Proxy.isProxyClass(original.getClass())
                    && Proxy.getInvocationHandler(original) instanceof GestureHandler) {
                return;
            }

            GestureDetector detector = new GestureDetector(activity, new GestureDetector.SimpleOnGestureListener() {
                @Override
                public void onLongPress(MotionEvent e) {
                    if (isInTopBar(activity, e)) {
                        View decor = window.getDecorView();
                        if (decor != null) {
                            decor.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                        }
                        QuickMenuDialog.show(activity);
                    }
                }

                @Override
                public boolean onDoubleTap(MotionEvent e) {
                    if (isInTopBar(activity, e)) {
                        Analysis.toggleEverything(activity);
                        return true;
                    }
                    return false;
                }
            });

            Window.Callback proxy = (Window.Callback) Proxy.newProxyInstance(
                    Window.Callback.class.getClassLoader(),
                    new Class<?>[]{Window.Callback.class},
                    new GestureHandler(original, detector)
            );
            window.setCallback(proxy);
        } catch (Throwable t) {
            Utils.logError("GestureInterceptor attach failed", t);
        }
    }

    private static boolean isInTopBar(Activity activity, MotionEvent e) {
        float maxY = TOP_BAR_HEIGHT_DP * activity.getResources().getDisplayMetrics().density;
        float y = e.getY();
        return y >= 0 && y <= maxY;
    }

    private static final class GestureHandler implements InvocationHandler {
        private final Window.Callback delegate;
        private final GestureDetector detector;

        GestureHandler(Window.Callback delegate, GestureDetector detector) {
            this.delegate = delegate;
            this.detector = detector;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if ("dispatchTouchEvent".equals(method.getName()) && args != null && args.length > 0
                    && args[0] instanceof MotionEvent event) {
                detector.onTouchEvent(event);
            }
            try {
                return method.invoke(delegate, args);
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        }
    }
}
