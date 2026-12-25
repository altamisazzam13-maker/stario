package com.stario.launcher.ui.common;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.text.format.DateFormat;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class StylizedClockView extends View {
    public static final String BACKGROUND_ALPHA_KEY = "com.stario.BACKGROUND_ALPHA";
    public static final String IMPERIAL_KEY = "com.stario.IMPERIAL";
    public static final String DEPTH_ENABLED_KEY = "com.stario.DEPTH_ENABLED";
    private final Paint greetingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint datePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint timePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pillBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pillStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint secondPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringFgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint phoneOuterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint phoneInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint batteryTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF leftCard = new RectF();
    private final RectF rightCard = new RectF();
    private final RectF pillRect = new RectF();
    private final RectF ringRect = new RectF();
    private final RectF phoneBody = new RectF();
    private final RectF phoneScreen = new RectF();

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            invalidate();
            long now = System.currentTimeMillis();
            long delay = 1000L - (now % 1000L);
            postDelayed(this, delay);
        }
    };

    public StylizedClockView(Context context) {
        super(context);
        init();
    }

    public StylizedClockView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public StylizedClockView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        Typeface bold = Typeface.create("sans-serif", Typeface.BOLD);
        Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        Typeface regular = Typeface.create("sans-serif", Typeface.NORMAL);

        greetingPaint.setColor(Color.WHITE);
        greetingPaint.setTypeface(bold);
        greetingPaint.setTextAlign(Paint.Align.CENTER);
        greetingPaint.setLetterSpacing(-0.01f);
        greetingPaint.setShadowLayer(10f, 0f, 2f, Color.argb(110, 0, 0, 0));

        datePaint.setColor(Color.argb(230, 245, 240, 250));
        datePaint.setTypeface(medium);
        datePaint.setTextAlign(Paint.Align.CENTER);
        datePaint.setShadowLayer(6f, 0f, 2f, Color.argb(95, 0, 0, 0));

        cardPaint.setColor(Color.argb(228, 20, 17, 24));
        cardPaint.setStyle(Paint.Style.FILL);

        timePaint.setColor(Color.rgb(245, 242, 248));
        timePaint.setTypeface(bold);
        timePaint.setTextAlign(Paint.Align.CENTER);
        timePaint.setLetterSpacing(-0.02f);

        pillBgPaint.setColor(Color.argb(255, 36, 32, 42));
        pillBgPaint.setStyle(Paint.Style.FILL);

        pillStrokePaint.setColor(Color.rgb(203, 170, 224));
        pillStrokePaint.setStyle(Paint.Style.STROKE);

        secondPaint.setColor(Color.rgb(240, 236, 244));
        secondPaint.setTypeface(regular);
        secondPaint.setTextAlign(Paint.Align.CENTER);

        ringBgPaint.setColor(Color.argb(110, 180, 170, 190));
        ringBgPaint.setStyle(Paint.Style.STROKE);

        ringFgPaint.setColor(Color.rgb(203, 170, 224));
        ringFgPaint.setStyle(Paint.Style.STROKE);
        ringFgPaint.setStrokeCap(Paint.Cap.ROUND);

        phoneOuterPaint.setColor(Color.rgb(242, 238, 245));
        phoneOuterPaint.setStyle(Paint.Style.STROKE);

        phoneInnerPaint.setColor(Color.argb(160, 242, 238, 245));
        phoneInnerPaint.setStyle(Paint.Style.STROKE);

        batteryTextPaint.setColor(Color.rgb(242, 238, 245));
        batteryTextPaint.setTypeface(medium);
        batteryTextPaint.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        removeCallbacks(ticker);
        post(ticker);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(ticker);
        super.onDetachedFromWindow();
    }

    private String getGreeting(int hour) {
        if (hour >= 4 && hour < 12) return "Good morning!";
        if (hour >= 12 && hour < 18) return "Good afternoon!";
        return "Good evening!";
    }

    private String getOrdinalDate(Calendar cal) {
        String month = new SimpleDateFormat("MMMM", Locale.ENGLISH).format(cal.getTime());
        int day = cal.get(Calendar.DAY_OF_MONTH);
        String suffix = "th";
        if (day % 100 < 11 || day % 100 > 13) {
            switch (day % 10) {
                case 1: suffix = "st"; break;
                case 2: suffix = "nd"; break;
                case 3: suffix = "rd"; break;
            }
        }
        return month + " " + day + suffix;
    }

    private int getBatteryPercent() {
        try {
            IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            Intent status = getContext().getApplicationContext().registerReceiver(null, filter);
            if (status != null) {
                int level = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
                if (level >= 0 && scale > 0) {
                    return Math.round((level * 100f) / scale);
                }
            }
        } catch (Throwable ignored) {}
        return 100;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float density = getResources().getDisplayMetrics().density;
        Calendar cal = Calendar.getInstance();
        int hour24 = cal.get(Calendar.HOUR_OF_DAY);
        boolean is24 = DateFormat.is24HourFormat(getContext());
        String timeStr = new SimpleDateFormat(is24 ? "HH:mm" : "h:mm", Locale.getDefault()).format(cal.getTime());
        String secStr = String.format(Locale.getDefault(), "%02d", cal.get(Calendar.SECOND));
        int battery = getBatteryPercent();

        float centerX = w / 2f;

        // 1. Header Greeting + Date
        float greetingSize = Math.min(w * 0.078f, 32f * density);
        float dateSize = greetingSize * 0.48f;
        greetingPaint.setTextSize(greetingSize);
        datePaint.setTextSize(dateSize);

        float greetingY = Math.max(greetingSize * 1.45f, h * 0.135f);
        canvas.drawText(getGreeting(hour24), centerX, greetingY, greetingPaint);
        canvas.drawText(getOrdinalDate(cal), centerX, greetingY + dateSize * 1.55f, datePaint);

        // 2. Two Rounded Square Cards Side by Side
        float horizontalPadding = 20f * density;
        float gap = 16f * density;
        float maxCardW = (w - (horizontalPadding * 2f) - gap) / 2f;
        float cardSize = Math.min(maxCardW, h * 0.41f);
        float totalW = cardSize * 2f + gap;
        float startX = (w - totalW) / 2f;
        float cardTop = greetingY + dateSize * 2.85f;
        float corner = cardSize * 0.17f;

        leftCard.set(startX, cardTop, startX + cardSize, cardTop + cardSize);
        rightCard.set(startX + cardSize + gap, cardTop, startX + totalW, cardTop + cardSize);

        canvas.drawRoundRect(leftCard, corner, corner, cardPaint);
        canvas.drawRoundRect(rightCard, corner, corner, cardPaint);

        // Left Card: Time + Seconds Pill
        float leftCx = leftCard.centerX();
        timePaint.setTextSize(cardSize * 0.255f);
        Paint.FontMetrics tm = timePaint.getFontMetrics();
        float timeBaseline = leftCard.centerY() - cardSize * 0.075f - (tm.ascent + tm.descent) / 2f;
        canvas.drawText(timeStr, leftCx, timeBaseline, timePaint);

        float pillW = cardSize * 0.28f;
        float pillH = cardSize * 0.135f;
        float pillTop = leftCard.centerY() + cardSize * 0.115f;
        pillRect.set(leftCx - pillW / 2f, pillTop, leftCx + pillW / 2f, pillTop + pillH);
        pillStrokePaint.setStrokeWidth(Math.max(1.25f * density, cardSize * 0.011f));
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillBgPaint);
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillStrokePaint);

        secondPaint.setTextSize(pillH * 0.64f);
        Paint.FontMetrics sm = secondPaint.getFontMetrics();
        float secBaseline = pillRect.centerY() - (sm.ascent + sm.descent) / 2f;
        canvas.drawText(secStr, leftCx, secBaseline, secondPaint);

        // Right Card: Circular Battery Ring + Detailed Phone Icon + Percentage
        float rightCx = rightCard.centerX();
        float ringRadius = cardSize * 0.265f;
        float ringCy = rightCard.top + cardSize * 0.41f;
        float strokeW = Math.max(4.5f * density, cardSize * 0.044f);
        ringBgPaint.setStrokeWidth(strokeW);
        ringFgPaint.setStrokeWidth(strokeW);
        ringRect.set(rightCx - ringRadius, ringCy - ringRadius, rightCx + ringRadius, ringCy + ringRadius);

        canvas.drawArc(ringRect, 0f, 360f, false, ringBgPaint);
        canvas.drawArc(ringRect, -90f, (battery / 100f) * 360f, false, ringFgPaint);

        // Detailed Phone Icon (outer body + inner screen)
        float phoneW = ringRadius * 0.60f;
        float phoneH = ringRadius * 1.04f;
        phoneBody.set(rightCx - phoneW / 2f, ringCy - phoneH / 2f, rightCx + phoneW / 2f, ringCy + phoneH / 2f);
        float bodyStroke = Math.max(2f * density, cardSize * 0.016f);
        phoneOuterPaint.setStrokeWidth(bodyStroke);
        canvas.drawRoundRect(phoneBody, phoneW * 0.24f, phoneW * 0.24f, phoneOuterPaint);

        float insetX = phoneW * 0.17f;
        float insetY = phoneH * 0.13f;
        phoneScreen.set(phoneBody.left + insetX, phoneBody.top + insetY, phoneBody.right - insetX, phoneBody.bottom - insetY);
        phoneInnerPaint.setStrokeWidth(Math.max(1f * density, cardSize * 0.008f));
        canvas.drawRoundRect(phoneScreen, phoneW * 0.10f, phoneW * 0.10f, phoneInnerPaint);

        batteryTextPaint.setTextSize(cardSize * 0.15f);
        Paint.FontMetrics bm = batteryTextPaint.getFontMetrics();
        float batBaseline = rightCard.bottom - cardSize * 0.145f - (bm.ascent + bm.descent) / 2f;
        canvas.drawText(battery + "%", rightCx, batBaseline, batteryTextPaint);
    }
}
