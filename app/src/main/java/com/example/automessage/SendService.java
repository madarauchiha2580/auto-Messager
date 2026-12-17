package com.example.automessage;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Shows the floating controls, types the message and taps the marked Send button. */
public class SendService extends AccessibilityService {
    static SendService instance;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager windows;
    private TextView marker;
    private LinearLayout panel;
    private WindowManager.LayoutParams markerParams;
    private String message, targetApp;
    private int total, sent;
    private boolean sending;

    @Override
    protected void onServiceConnected() {
        instance = this;
        windows = (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) { }

    @Override
    public void onInterrupt() {
        close();
    }

    @Override
    public void onDestroy() {
        close();
        instance = null;
        super.onDestroy();
    }

    void show(String body, int count) {
        close();
        message = body;
        total = count;

        marker = new TextView(this);
        marker.setText("SEND");
        marker.setTextColor(Color.WHITE);
        marker.setGravity(Gravity.CENTER);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(0xAAF43F5E);
        circle.setStroke(dp(2), Color.WHITE);
        marker.setBackground(circle);
        markerParams = params(dp(56), dp(56), dp(150), dp(300));
        marker.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_MOVE) {
                markerParams.x = (int) event.getRawX() - view.getWidth() / 2;
                markerParams.y = (int) event.getRawY() - view.getHeight() / 2;
                windows.updateViewLayout(view, markerParams);
            }
            return true;
        });

        panel = new LinearLayout(this);
        panel.setBackgroundColor(0xEE111827);
        Button go = new Button(this);
        go.setText("Go");
        go.setOnClickListener(v -> begin());
        Button stop = new Button(this);
        stop.setText("Stop");
        stop.setOnClickListener(v -> finish("Stopped after " + sent));
        panel.addView(go);
        panel.addView(stop);

        windows.addView(marker, markerParams);
        windows.addView(panel, params(-2, -2, dp(8), dp(48)));
    }

    private void begin() {
        if (sending) return;
        AccessibilityNodeInfo box = findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (box == null || !box.isEditable()) {
            toast("Tap the chat's typing box first.");
            return;
        }
        targetApp = String.valueOf(box.getPackageName());
        if (targetApp.equals(getPackageName())) {
            toast("Open the chat app first.");
            return;
        }
        sent = 0;
        sending = true;
        // Let taps pass through the circle to the Send button underneath.
        markerParams.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        windows.updateViewLayout(marker, markerParams);
        handler.postDelayed(this::typeMessage, 300);
    }

    private void typeMessage() {
        if (!sending) return;
        AccessibilityNodeInfo box = findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (box == null || !box.isEditable() || !targetApp.contentEquals(box.getPackageName())) {
            finish("Chat box lost. Stopped after " + sent);
            return;
        }
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, message);
        if (!box.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
            finish("This app did not accept the text.");
            return;
        }
        handler.postDelayed(this::tapSend, 350);
    }

    private void tapSend() {
        if (!sending) return;
        AccessibilityNodeInfo box = findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (box == null || !targetApp.contentEquals(box.getPackageName())) {
            finish("Window changed. Stopped after " + sent);
            return;
        }
        int[] at = new int[2];
        marker.getLocationOnScreen(at);
        Path tap = new Path();
        tap.moveTo(at[0] + marker.getWidth() / 2f, at[1] + marker.getHeight() / 2f);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(tap, 0, 60))
                .build();
        dispatchGesture(gesture, new GestureResultCallback() {
            @Override
            public void onCompleted(GestureDescription g) {
                if (!sending) return;
                if (++sent >= total) finish("Done. Sent " + sent);
                else handler.postDelayed(SendService.this::typeMessage, 500);
            }

            @Override
            public void onCancelled(GestureDescription g) {
                finish("Tap cancelled. Stopped after " + sent);
            }
        }, null);
    }

    private void finish(String why) {
        close();
        toast(why);
    }

    private void close() {
        sending = false;
        handler.removeCallbacksAndMessages(null);
        if (marker != null) windows.removeView(marker);
        if (panel != null) windows.removeView(panel);
        marker = null;
        panel = null;
    }

    private WindowManager.LayoutParams params(int width, int height, int x, int y) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(width, height,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.LEFT;
        p.x = x;
        p.y = y;
        return p;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
