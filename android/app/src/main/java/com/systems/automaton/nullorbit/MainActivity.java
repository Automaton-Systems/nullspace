package com.systems.automaton.nullorbit;

import android.app.NativeActivity;
import android.content.Context;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.DisplayCutout;
import android.view.RoundedCorner;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.inputmethod.InputMethodManager;

import java.util.concurrent.LinkedBlockingQueue;

public class MainActivity extends NativeActivity {
    static {
        System.loadLibrary("nullspace-android");
    }

    private static native void setSafeArea(int width, int height, int left, int top, int right, int bottom);

    LinkedBlockingQueue<Integer> unicodeCharacterQueue = new LinkedBlockingQueue<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        hideSystemUI();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            View decor = getWindow().getDecorView();
            decor.setOnApplyWindowInsetsListener((view, insets) -> {
                updateSafeArea(view, insets);
                return view.onApplyWindowInsets(insets);
            });
            decor.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) ->
                    updateSafeArea(v, v.getRootWindowInsets()));
            decor.requestApplyInsets();
        }
    }

    @android.annotation.TargetApi(28)
    private static void updateSafeArea(View view, WindowInsets insets) {
        int width = view.getWidth(), height = view.getHeight();
        if (insets == null || width == 0 || height == 0) return;
        Rect edges = new Rect();
        DisplayCutout cutout = insets.getDisplayCutout();
        if (cutout != null) {
            edges.set(cutout.getSafeInsetLeft(), cutout.getSafeInsetTop(),
                    cutout.getSafeInsetRight(), cutout.getSafeInsetBottom());
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            for (int i = RoundedCorner.POSITION_TOP_LEFT; i <= RoundedCorner.POSITION_BOTTOM_LEFT; i++) {
                RoundedCorner corner = insets.getRoundedCorner(i);
                if (corner == null) continue;
                Point center = corner.getCenter();
                // Place the safe rectangle's corner on the rounded arc at 45 degrees.
                int reach = (int) (corner.getRadius() / Math.sqrt(2));
                if (i == RoundedCorner.POSITION_TOP_LEFT || i == RoundedCorner.POSITION_BOTTOM_LEFT)
                    edges.left = Math.max(edges.left, center.x - reach);
                else edges.right = Math.max(edges.right, width - center.x - reach);
                if (i == RoundedCorner.POSITION_TOP_LEFT || i == RoundedCorner.POSITION_TOP_RIGHT)
                    edges.top = Math.max(edges.top, center.y - reach);
                else edges.bottom = Math.max(edges.bottom, height - center.y - reach);
            }
        }
        if (edges.left + edges.right < width && edges.top + edges.bottom < height)
            setSafeArea(width, height, edges.left, edges.top, edges.right, edges.bottom);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUI();
        }
    }

    private void hideSystemUI() {
        View decorView = getWindow().getDecorView();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = decorView.getWindowInsetsController();
            if (controller != null) {
                controller.hide(android.view.WindowInsets.Type.statusBars() | android.view.WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            int flags = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
            decorView.setSystemUiVisibility(flags);
        }
    }

    public void showSoftInput() {
        InputMethodManager inputMethodManager = (InputMethodManager)this.getSystemService(Context.INPUT_METHOD_SERVICE);

        inputMethodManager.showSoftInput(this.getWindow().getDecorView(), 0);
    }

    public void hideSoftInput() {
        InputMethodManager inputMethodManager = (InputMethodManager)this.getSystemService(Context.INPUT_METHOD_SERVICE);

        inputMethodManager.hideSoftInputFromWindow(this.getWindow().getDecorView().getWindowToken(), 0);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            unicodeCharacterQueue.offer(event.getUnicodeChar(event.getMetaState()));
        }

        return super.dispatchKeyEvent(event);
    }

    public int pollUnicodeChar() {
        Integer result = unicodeCharacterQueue.poll();

        return result == null ? 0 : result;
    }
}
