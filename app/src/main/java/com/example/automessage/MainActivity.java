package com.example.automessage;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(24), dp(48), dp(24), dp(24));

        TextView title = text("Auto Message", 30, Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        page.addView(title);
        page.addView(text("Type it, mark the Send button, and go", 14, 0xFF9CA3AF));

        EditText message = field(page, "MESSAGE", "Hello!", InputType.TYPE_CLASS_TEXT);
        message.setId(1);
        EditText times = field(page, "TIMES (1-1000)", "5", InputType.TYPE_CLASS_NUMBER);
        times.setId(2);
        times.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});

        button(page, "Start", 0xFF6366F1, v -> {
            String body = message.getText().toString();
            int count;
            try {
                count = Integer.parseInt(times.getText().toString());
            } catch (NumberFormatException e) {
                count = 0;
            }
            if (body.isEmpty() || count < 1 || count > 1000) {
                toast("Enter a message and a number from 1 to 1000.");
            } else if (SendService.instance == null) {
                toast("First turn on Auto Message in Accessibility.");
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            } else {
                SendService.instance.show(body, count);
                moveTaskToBack(true);
            }
        });
        button(page, "Accessibility settings", 0xFF1F2937,
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        page.addView(text("After Start: open the chat, tap its typing box, drag the red circle "
                + "onto the Send button, then press Go.", 14, 0xFF9CA3AF));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF111827);
        scroll.addView(page);
        setContentView(scroll);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    private TextView text(String s, int size, int color) {
        TextView view = new TextView(this);
        view.setText(s);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0, dp(8), 0, dp(4));
        return view;
    }

    private GradientDrawable rounded(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(14));
        return shape;
    }

    private EditText field(LinearLayout page, String label, String value, int type) {
        page.addView(text(label, 12, 0xFF9CA3AF));
        EditText input = new EditText(this);
        input.setText(value);
        input.setInputType(type);
        input.setTextColor(Color.WHITE);
        input.setBackground(rounded(0xFF1F2937));
        input.setPadding(dp(16), dp(14), dp(16), dp(14));
        page.addView(input);
        return input;
    }

    private void button(LinearLayout page, String label, int color, View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackground(rounded(color));
        b.setOnClickListener(action);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(52));
        lp.setMargins(0, dp(16), 0, 0);
        page.addView(b, lp);
    }
}
