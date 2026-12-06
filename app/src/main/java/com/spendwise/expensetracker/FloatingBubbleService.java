package com.spendwise.expensetracker;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.Toast;

public class FloatingBubbleService extends Service {
    public static volatile boolean isRunning = false;
    private WindowManager windowManager;
    private View bubbleView;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
            if (windowManager == null) {
                stopSelf();
                return;
            }

            float density = getResources().getDisplayMetrics().density;
            int sizePx = (int) (56 * density);
            int padPx = (int) (8 * density);

            ImageView iv = new ImageView(this);
            iv.setImageResource(R.mipmap.ic_launcher);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setPadding(padPx, padPx, padPx, padPx);

            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(Color.parseColor("#0D0E16"));
            bg.setStroke((int) (2 * density), Color.parseColor("#8B5CF6"));
            iv.setBackground(bg);
            iv.setElevation(14 * density);
            bubbleView = iv;

            int layoutType = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

            final WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                sizePx,
                sizePx,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            );
            params.gravity = Gravity.TOP | Gravity.START;
            params.x = 24;
            params.y = (int) (240 * density);

            bubbleView.setOnTouchListener(new View.OnTouchListener() {
                private int initialX, initialY;
                private float initialTouchX, initialTouchY;
                private long downTime;
                private boolean moved;

                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            initialX = params.x;
                            initialY = params.y;
                            initialTouchX = event.getRawX();
                            initialTouchY = event.getRawY();
                            downTime = System.currentTimeMillis();
                            moved = false;
                            return true;
                        case MotionEvent.ACTION_MOVE:
                            int dx = (int) (event.getRawX() - initialTouchX);
                            int dy = (int) (event.getRawY() - initialTouchY);
                            if (Math.abs(dx) > 10 || Math.abs(dy) > 10) moved = true;
                            params.x = initialX + dx;
                            params.y = initialY + dy;
                            try { windowManager.updateViewLayout(bubbleView, params); } catch (Exception ignored) {}
                            return true;
                        case MotionEvent.ACTION_UP:
                            long elapsed = System.currentTimeMillis() - downTime;
                            if (!moved) {
                                if (elapsed > 650) {
                                    Toast.makeText(FloatingBubbleService.this, "SpendZwise bubble closed", Toast.LENGTH_SHORT).show();
                                    stopSelf();
                                } else {
                                    Intent launch = new Intent(FloatingBubbleService.this, MainActivity.class);
                                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                                    launch.putExtra("OPEN_QUICK_ADD", true);
                                    startActivity(launch);
                                }
                            }
                            return true;
                    }
                    return false;
                }
            });

            windowManager.addView(bubbleView, params);
            isRunning = true;
        } catch (Exception e) {
            isRunning = false;
            stopSelf();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isRunning = false;
        if (windowManager != null && bubbleView != null) {
            try { windowManager.removeView(bubbleView); } catch (Exception ignored) {}
        }
    }
}
