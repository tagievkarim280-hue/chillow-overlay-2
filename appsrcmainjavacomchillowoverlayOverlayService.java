package com.chillow.overlay;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class OverlayService extends Service {

    private WindowManager wm;
    private SharedPreferences prefs;

    private View cross;
    private LinearLayout panel;
    private View marker;

    private WindowManager.LayoutParams crossLp, panelLp, markerLp;

    private int fx, fy, markerSize;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        prefs = getSharedPreferences("cfg", MODE_PRIVATE);

        int[] s = screen();
        fx = prefs.getInt("fx", (int) (s[0] * 0.78f));
        fy = prefs.getInt("fy", (int) (s[1] * 0.72f));
        markerSize = (int) dp(44);

        startFg();
        addCross();
        addMarker();
        addPanel();
    }

    @Override public void onDestroy() {
        try { if (cross != null) wm.removeView(cross); } catch (Exception ignored) { }
        try { if (marker != null) wm.removeView(marker); } catch (Exception ignored) { }
        try { if (panel != null) wm.removeView(panel); } catch (Exception ignored) { }
        super.onDestroy();
    }

    /* ---------------- окна ---------------- */

    private int type() {
        return Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private int flags() {
        return WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
    }

    private void addCross() {
        int size = (int) dp(110);
        CrossView cv = new CrossView(this);
        crossLp = new WindowManager.LayoutParams(size, size, type(),
                flags() | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
        crossLp.gravity = Gravity.TOP | Gravity.START;
        int[] s = screen();
        crossLp.x = s[0] / 2 - size / 2;
        crossLp.y = s[1] / 2 - size / 2;
        cross = cv;
        wm.addView(cross, crossLp);
    }

    private void addMarker() {
        Marker m = new Marker(this);
        m.setVisibility(View.GONE);
        markerLp = new WindowManager.LayoutParams(markerSize, markerSize, type(),
                flags() | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        markerLp.gravity = Gravity.TOP | Gravity.START;
        markerLp.x = fx - markerSize / 2;
        markerLp.y = fy - markerSize / 2;
        marker = m;
        wm.addView(marker, markerLp);
        markerDrag();
    }

    private void addPanel() {
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) dp(6);
        panel.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xCC101820);
        bg.setCornerRadius(dp(12));
        bg.setStroke((int) dp(1), 0x55FFFFFF);
        panel.setBackground(bg);

        TextView title = btn("⠿ ЧИЛЛОВ", 0x00000000);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                (int) dp(84), (int) dp(24));
        panel.addView(title, tp);
        draggable(title, () -> panelLp, panel);

        addBtn("СПРЕЙ", 0xE01E7A45, v -> {
            if (TapService.inst == null) { toast("Включи спец. возможности"); return; }
            TapService.inst.spray(fx, fy, 1400, dp(90));
            toast("Спрей");
        });

        addBtn("ТАП ×5", 0xE01F6FB5, v -> {
            if (TapService.inst == null) { toast("Включи спец. возможности"); return; }
            TapService.inst.taps(fx, fy, 5, 70);
            toast("5 тапов");
        });

        addBtn("ПРИЦЕЛ", 0xE0554A8A, v ->
                cross.setVisibility(cross.getVisibility() == View.VISIBLE
                        ? View.GONE : View.VISIBLE));

        addBtn("ТОЧКА", 0xE08A6D1F, v -> {
            boolean show = marker.getVisibility() != View.VISIBLE;
            marker.setVisibility(show ? View.VISIBLE : View.GONE);
            if (show) toast("Перетащи кружок на кнопку огня");
        });

        addBtn("×", 0xE08A1F1F, v -> stopSelf());

        panelLp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type(), flags(), PixelFormat.TRANSLUCENT);
        panelLp.gravity = Gravity.TOP | Gravity.START;
        panelLp.x = (int) dp(10);
        panelLp.y = (int) dp(120);
        wm.addView(panel, panelLp);
    }

    /* ---------------- перетаскивание ---------------- */

    private interface LpRef { WindowManager.LayoutParams get(); }

    private void draggable(View v, LpRef ref, View target) {
        v.setOnTouchListener(new View.OnTouchListener() {
            float sx, sy; int ox, oy;
            @Override public boolean onTouch(View view, MotionEvent e) {
                WindowManager.LayoutParams lp = ref.get();
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = e.getRawX(); sy = e.getRawY();
                        ox = lp.x; oy = lp.y;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        lp.x = ox + (int) (e.getRawX() - sx);
                        lp.y = oy + (int) (e.getRawY() - sy);
                        wm.updateViewLayout(target, lp);
                        return true;
                }
                return false;
            }
        });
    }

    private void markerDrag() {
        marker.setOnTouchListener(new View.OnTouchListener() {
            float sx, sy; int ox, oy;
            @Override public boolean onTouch(View view, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = e.getRawX(); sy = e.getRawY();
                        ox = markerLp.x; oy = markerLp.y;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        markerLp.x = ox + (int) (e.getRawX() - sx);
                        markerLp.y = oy + (int) (e.getRawY() - sy);
                        wm.updateViewLayout(marker, markerLp);
                        return true;
                    case MotionEvent.ACTION_UP:
                        fx = markerLp.x + markerSize / 2;
                        fy = markerLp.y + markerSize / 2;
                        prefs.edit().putInt("fx", fx).putInt("fy", fy).apply();
                        toast("Точка огня: " + fx + ", " + fy);
                        return true;
                }
                return false;
            }
        });
    }

    /* ---------------- виджеты ---------------- */

    private TextView btn(String text, int bgColor) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(12);
        t.setTextColor(Color.WHITE);
        t.setTypeface(null, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(bgColor);
        g.setCornerRadius(dp(8));
        g.setStroke((int) dp(1), 0x33FFFFFF);
        t.setBackground(g);
        t.setPadding((int) dp(8), (int) dp(6), (int) dp(8), (int) dp(6));
        return t;
    }

    private void addBtn(String text, int bg, View.OnClickListener l) {
        TextView t = btn(text, bg);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                (int) dp(84), (int) dp(30));
        p.setMargins(0, (int) dp(4), 0, 0);
        panel.addView(t, p);
        t.setOnClickListener(l);
    }

    private class CrossView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        CrossView(Context c) {
            super(c);
            p.setColor(0xFF00FF88);
            p.setStyle(Paint.Style.FILL);
        }
        @Override protected void onDraw(Canvas cv) {
            float x = getWidth() / 2f, y = getHeight() / 2f;
            float len = dp(9), gap = dp(4), th = dp(2);
            cv.drawRect(x + gap, y - th / 2, x + gap + len, y + th / 2, p);
            cv.drawRect(x - gap - len, y - th / 2, x - gap, y + th / 2, p);
            cv.drawRect(x - th / 2, y + gap, x + th / 2, y + gap + len, p);
            cv.drawRect(x - th / 2, y - gap - len, x + th / 2, y - gap, p);
        }
    }

    private class Marker extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Marker(Context c) {
            super(c);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(2));
            p.setColor(0xFFFFC400);
        }
        @Override protected void onDraw(Canvas cv) {
            float x = getWidth() / 2f, y = getHeight() / 2f;
            float r = Math.min(getWidth(), getHeight()) / 2f - dp(3);
            cv.drawCircle(x, y, r, p);
            p.setStyle(Paint.Style.FILL);
            cv.drawCircle(x, y, dp(3), p);
            p.setStyle(Paint.Style.STROKE);
        }
    }

    /* ---------------- служебное ---------------- */

    private void startFg() {
        String ch = "ov";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm =
                    (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel(ch, "Overlay",
                    NotificationManager.IMPORTANCE_LOW));
            startForeground(1, new Notification.Builder(this, ch)
                    .setContentTitle("Chillow Overlay")
                    .setContentText("оверлей активен")
                    .setSmallIcon(android.R.drawable.ic_menu_view)
                    .build());
        } else {
            startForeground(1, new Notification.Builder(this)
                    .setContentTitle("Chillow Overlay")
                    .setContentText("оверлей активен")
                    .setSmallIcon(android.R.drawable.ic_menu_view)
                    .build());
        }
    }

    private int[] screen() {
        Display d = wm.getDefaultDisplay();
        Point pt = new Point();
        d.getRealSize(pt);
        return new int[]{pt.x, pt.y};
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
  }
