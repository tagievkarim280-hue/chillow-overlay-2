package com.chillow.overlay;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;

public class TapService extends AccessibilityService {

    public static TapService inst;
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        inst = this;
    }

    @Override public void onDestroy() {
        inst = null;
        super.onDestroy();
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }

    @Override public void onInterrupt() { }

    /** удержание с протяжкой вниз — спрей / компенсация отдачи */
    public void spray(float x, float y, long durMs, float dy) {
        Path p = new Path();
        p.moveTo(x, y);
        p.lineTo(x + 0.7f, y + dy);
        GestureDescription.StrokeDescription st =
                new GestureDescription.StrokeDescription(p, 0, Math.max(30, durMs));
        dispatchGesture(new GestureDescription.Builder().addStroke(st).build(), null, null);
    }

    /** серия одиночных тапов */
    public void taps(final float x, final float y, final int count, final long gapMs) {
        for (int i = 0; i < count; i++) {
            final int n = i;
            h.postDelayed(() -> spray(x, y, 45, 1f), gapMs * n);
        }
    }
}
