package com.stario.launcher.ui.common;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.text.format.DateFormat;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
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
    private static final String PREF_ANALOG_MODE = "com.stario.CLOCK_ANALOG_MODE";
    private static final String PREF_NAME = "stario_clock_prefs";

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
    private final Paint analogHandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint analogSecPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint analogTickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint editBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF leftCard = new RectF();
    private final RectF rightCard = new RectF();
    private final RectF pillRect = new RectF();
    private final RectF ringRect = new RectF();
    private final RectF phoneBody = new RectF();
    private final RectF phoneScreen = new RectF();

    private boolean isAnalog = false;
    private boolean isEditMode = false;
    private float touchStartX = 0f;
    private float touchStartY = 0f;
    private int themePrimaryColor = Color.rgb(203, 170, 224);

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
        init(context);
    }

    public StylizedClockView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public StylizedClockView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private int resolveThemeColor(Context context, String attrName, int fallback) {
        try {
            int resId = context.getResources().getIdentifier(attrName, "attr", context.getPackageName());
            if (resId == 0) {
                resId = context.getResources().getIdentifier(attrName, "attr", "android");
            }
            if (resId != 0) {
                TypedValue tv = new TypedValue();
                if (context.getTheme().resolveAttribute(resId, tv, true)) {
                    if (tv.resourceId != 0) {
                        return context.getColor(tv.resourceId);
                    }
                    return tv.data;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    private void init(Context context) {
        SharedPreferences sp = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        isAnalog = sp.getBoolean(PREF_ANALOG_MODE, false);

        int surfaceColor = resolveThemeColor(context, "colorSurfaceContainer", Color.rgb(20, 17, 24));
        int onSurfaceColor = resolveThemeColor(context, "colorOnSurface", Color.rgb(245, 242, 248));
        int primaryColor = resolveThemeColor(context, "colorPrimary", Color.rgb(203, 170, 224));
        int primaryContainer = resolveThemeColor(context, "colorPrimaryContainer", Color.rgb(42, 38, 48));
        themePrimaryColor = primaryColor;

        Typeface bold = Typeface.create("sans-serif", Typeface.BOLD);
        Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        Typeface regular = Typeface.create("sans-serif", Typeface.NORMAL);

        greetingPaint.setColor(Color.WHITE);
        greetingPaint.setTypeface(bold);
        greetingPaint.setTextAlign(Paint.Align.CENTER);
        greetingPaint.setLetterSpacing(-0.01f);
        greetingPaint.setShadowLayer(10f, 0f, 2f, Color.argb(120, 0, 0, 0));

        datePaint.setColor(Color.argb(235, 245, 240, 250));
        datePaint.setTypeface(medium);
        datePaint.setTextAlign(Paint.Align.CENTER);
        datePaint.setShadowLayer(6f, 0f, 2f, Color.argb(100, 0, 0, 0));

        int cardBgWithAlpha = Color.argb(230, Color.red(surfaceColor), Color.green(surfaceColor), Color.blue(surfaceColor));
        cardPaint.setColor(cardBgWithAlpha);
        cardPaint.setStyle(Paint.Style.FILL);

        timePaint.setColor(onSurfaceColor);
        timePaint.setTypeface(bold);
        timePaint.setTextAlign(Paint.Align.CENTER);
        timePaint.setLetterSpacing(-0.02f);

        pillBgPaint.setColor(primaryContainer);
        pillBgPaint.setStyle(Paint.Style.FILL);

        pillStrokePaint.setColor(primaryColor);
        pillStrokePaint.setStyle(Paint.Style.STROKE);

        secondPaint.setColor(onSurfaceColor);
        secondPaint.setTypeface(regular);
        secondPaint.setTextAlign(Paint.Align.CENTER);

        ringBgPaint.setColor(Color.argb(90, Color.red(onSurfaceColor), Color.green(onSurfaceColor), Color.blue(onSurfaceColor)));
        ringBgPaint.setStyle(Paint.Style.STROKE);

        ringFgPaint.setColor(primaryColor);
        ringFgPaint.setStyle(Paint.Style.STROKE);
        ringFgPaint.setStrokeCap(Paint.Cap.ROUND);

        phoneOuterPaint.setColor(onSurfaceColor);
        phoneOuterPaint.setStyle(Paint.Style.STROKE);

        phoneInnerPaint.setColor(Color.argb(160, Color.red(onSurfaceColor), Color.green(onSurfaceColor), Color.blue(onSurfaceColor)));
        phoneInnerPaint.setStyle(Paint.Style.STROKE);

        batteryTextPaint.setColor(onSurfaceColor);
        batteryTextPaint.setTypeface(medium);
        batteryTextPaint.setTextAlign(Paint.Align.CENTER);

        analogHandPaint.setColor(onSurfaceColor);
        analogHandPaint.setStyle(Paint.Style.STROKE);
        analogHandPaint.setStrokeCap(Paint.Cap.ROUND);

        analogSecPaint.setColor(primaryColor);
        analogSecPaint.setStyle(Paint.Style.STROKE);
        analogSecPaint.setStrokeCap(Paint.Cap.ROUND);

        analogTickPaint.setColor(Color.argb(130, Color.red(onSurfaceColor), Color.green(onSurfaceColor), Color.blue(onSurfaceColor)));
        analogTickPaint.setStyle(Paint.Style.STROKE);
        analogTickPaint.setStrokeCap(Paint.Cap.ROUND);

        editBorderPaint.setColor(primaryColor);
        editBorderPaint.setStyle(Paint.Style.STROKE);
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

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float density = getResources().getDisplayMetrics().density;
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                touchStartX = event.getX();
                touchStartY = event.getY();
                return true;
            case MotionEvent.ACTION_UP:
                float dx = event.getX() - touchStartX;
                float dy = event.getY() - touchStartY;
                // Tarik ke bawah untuk masuk/keluar mode ubah jam
                if (dy > 48f * density && Math.abs(dy) > Math.abs(dx)) {
                    isEditMode = true;
                    invalidate();
                    return true;
                }
                // Tarik ke atas untuk mengunci kembali mode ubah
                if (isEditMode && dy < -40f * density && Math.abs(dy) > Math.abs(dx)) {
                    isEditMode = false;
                    invalidate();
                    return true;
                }
                // Saat mode ubah aktif, geser kiri/kanan di kartu jam untuk pindah Digital <-> Analog
                if (isEditMode && Math.abs(dx) > 40f * density) {
                    isAnalog = !isAnalog;
                    getContext().getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                            .edit().putBoolean(PREF_ANALOG_MODE, isAnalog).apply();
                    invalidate();
                    return true;
                }
                break;
        }
        return super.onTouchEvent(event);
    }

    private String getGreeting(int hour) {
        if (hour >= 4 && hour < 12) return "Good morning!";
        if (hour >= 12 && hour < 18) return "Good afternoon!";
        if (hour >= 18 && hour < 21) return "Good evening!";
        return "Good night!";
    }

    private String getFullDate(Calendar cal) {
        return new SimpleDateFormat("MMMM d, yyyy", Locale.ENGLISH).format(cal.getTime());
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
        int hour12 = cal.get(Calendar.HOUR);
        int minute = cal.get(Calendar.MINUTE);
        int second = cal.get(Calendar.SECOND);
        boolean is24 = DateFormat.is24HourFormat(getContext());
        String timeStr = new SimpleDateFormat(is24 ? "HH:mm" : "h:mm", Locale.getDefault()).format(cal.getTime());
        String secStr = String.format(Locale.getDefault(), "%02d", second);
        int battery = getBatteryPercent();

        float centerX = w / 2f;

        // 1. Header Greeting + Date (Bulan Tanggal, Tahun)
        float greetingSize = w * 0.095f;
        float dateSize = w * 0.044f;
        greetingPaint.setTextSize(greetingSize);
        datePaint.setTextSize(dateSize);

        float greetingY = greetingSize * 1.35f;
        canvas.drawText(getGreeting(hour24), centerX, greetingY, greetingPaint);
        canvas.drawText(getFullDate(cal), centerX, greetingY + dateSize * 1.45f, datePaint);

        // 2. Two Rounded Square Cards Side by Side (margin samping rapi, tidak nyentuh tepi)
        float horizontalPadding = w * 0.02f;
        float gap = w * 0.035f;
        float cardSize = (w - (horizontalPadding * 2f) - gap) / 2f;
        float totalW = cardSize * 2f + gap;
        float startX = (w - totalW) / 2f;
        float cardTop = greetingY + dateSize * 2.5f;
        float corner = cardSize * 0.18f;

        leftCard.set(startX, cardTop, startX + cardSize, cardTop + cardSize);
        rightCard.set(startX + cardSize + gap, cardTop, startX + totalW, cardTop + cardSize);

        canvas.drawRoundRect(leftCard, corner, corner, cardPaint);
        canvas.drawRoundRect(rightCard, corner, corner, cardPaint);

        // Indikator border halus saat mode geser jam aktif
        if (isEditMode) {
            editBorderPaint.setStrokeWidth(Math.max(2f * density, cardSize * 0.015f));
            canvas.drawRoundRect(leftCard, corner, corner, editBorderPaint);
        }

        // Left Card: Digital atau Analog
        float leftCx = leftCard.centerX();
        float leftCy = leftCard.centerY();

        if (!isAnalog) {
            // Mode Digital: Jam + Pil Detik
            timePaint.setTextSize(cardSize * 0.255f);
            Paint.FontMetrics tm = timePaint.getFontMetrics();
            float timeBaseline = leftCy - cardSize * 0.075f - (tm.ascent + tm.descent) / 2f;
            canvas.drawText(timeStr, leftCx, timeBaseline, timePaint);

            float pillW = cardSize * 0.28f;
            float pillH = cardSize * 0.135f;
            float pillTop = leftCy + cardSize * 0.115f;
            pillRect.set(leftCx - pillW / 2f, pillTop, leftCx + pillW / 2f, pillTop + pillH);
            pillStrokePaint.setStrokeWidth(Math.max(1.25f * density, cardSize * 0.011f));
            canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillBgPaint);
            canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillStrokePaint);

            secondPaint.setTextSize(pillH * 0.64f);
            Paint.FontMetrics sm = secondPaint.getFontMetrics();
            float secBaseline = pillRect.centerY() - (sm.ascent + sm.descent) / 2f;
            canvas.drawText(secStr, leftCx, secBaseline, secondPaint);
        } else {
            // Mode Analog: 12 Tick Marks + Jarum Jam, Menit, Detik
            float dialR = cardSize * 0.34f;
            analogTickPaint.setStrokeWidth(Math.max(2f * density, cardSize * 0.015f));
            for (int i = 0; i < 12; i++) {
                double angle = Math.toRadians(i * 30.0 - 90.0);
                float rIn = (i % 3 == 0) ? dialR * 0.80f : dialR * 0.88f;
                canvas.drawLine(
                        leftCx + (float) Math.cos(angle) * rIn,
                        leftCy + (float) Math.sin(angle) * rIn,
                        leftCx + (float) Math.cos(angle) * dialR,
                        leftCy + (float) Math.sin(angle) * dialR,
                        analogTickPaint
                );
            }

            double hourAngle = Math.toRadians(((hour12 + minute / 60f) * 30f) - 90f);
            double minAngle = Math.toRadians((minute * 6f) - 90f);
            double secAngle = Math.toRadians((second * 6f) - 90f);

            analogHandPaint.setStrokeWidth(Math.max(3.5f * density, cardSize * 0.028f));
            canvas.drawLine(leftCx, leftCy,
                    leftCx + (float) Math.cos(hourAngle) * dialR * 0.52f,
                    leftCy + (float) Math.sin(hourAngle) * dialR * 0.52f,
                    analogHandPaint);

            analogHandPaint.setStrokeWidth(Math.max(2.5f * density, cardSize * 0.02f));
            canvas.drawLine(leftCx, leftCy,
                    leftCx + (float) Math.cos(minAngle) * dialR * 0.74f,
                    leftCy + (float) Math.sin(minAngle) * dialR * 0.74f,
                    analogHandPaint);

            analogSecPaint.setStrokeWidth(Math.max(1.5f * density, cardSize * 0.012f));
            canvas.drawLine(leftCx, leftCy,
                    leftCx + (float) Math.cos(secAngle) * dialR * 0.82f,
                    leftCy + (float) Math.sin(secAngle) * dialR * 0.82f,
                    analogSecPaint);
        }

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
