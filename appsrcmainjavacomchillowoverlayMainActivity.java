package com.chillow.overlay;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setGravity(Gravity.CENTER);
        ll.setPadding(60, 100, 60, 60);
        ll.setBackgroundColor(0xFF0D1117);

        TextView t = new TextView(this);
        t.setText("CHILLOW OVERLAY\nбез root");
        t.setTextColor(0xFF00FF88);
        t.setTextSize(22);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, 0, 0, 60);
        ll.addView(t);

        ll.addView(mk("1. Разрешить поверх других приложений", v -> {
            if (!Settings.canDrawOverlays(this))
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            else toast("Уже разрешено");
        }));

        ll.addView(mk("2. Включить спец. возможности (тапы)", v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));

        ll.addView(mk("3. Запустить оверлей", v -> {
            if (!Settings.canDrawOverlays(this)) { toast("Сначала пункт 1"); return; }
            Intent i = new Intent(this, OverlayService.class);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
            else startService(i);
            toast("Оверлей запущен");
            finish();
        }));

        ll.addView(mk("Стоп / убрать оверлей", v -> {
            stopService(new Intent(this, OverlayService.class));
            toast("Остановлено");
        }));

        setContentView(ll);
    }

    private Button mk(String s, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, 16, 0, 0);
        b.setLayoutParams(p);
        return b;
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
        }
