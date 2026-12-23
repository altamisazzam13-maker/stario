package com.stario.launcher.ui.common;

import android.annotation.SuppressLint;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.Segmentation;
import com.google.mlkit.vision.segmentation.Segmenter;
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DepthMaskHelper {
    private static final String TAG = "DepthMaskHelper";
    private static final String PREF_NAME = "depth_mask_prefs";
    private static final String KEY_WALLPAPER_ID = "last_wallpaper_id";
    private static final String MASK_FILENAME = "depth_person_mask.png";

    private static Bitmap cachedMask = null;
    private static boolean isProcessing = false;
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface OnMaskReadyListener {
        void onReady(Bitmap mask);
    }

    public static Bitmap getCachedMask() {
        return cachedMask;
    }

    private static void toast(Context context, String msg) {
        // debug toast disabled
    }

    public static void clearCache(Context context) {
        cachedMask = null;
        File maskFile = new File(context.getApplicationContext().getFilesDir(), MASK_FILENAME);
        if (maskFile.exists()) maskFile.delete();
        context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().clear().apply();
    }

    @SuppressLint("MissingPermission")
    public static void ensureMask(Context context, OnMaskReadyListener listener) {
        if (context == null || isProcessing) return;

        isProcessing = true;
        executor.execute(() -> {
            try {
                mainHandler.post(() -> toast(context, "START"));
                
                SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
                File maskFile = new File(context.getApplicationContext().getFilesDir(), MASK_FILENAME);
                WallpaperManager wm = WallpaperManager.getInstance(context.getApplicationContext());

                int currentId = -1;
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        currentId = wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM);
                    }
                } catch (Throwable e) {
                    Log.e(TAG, "Failed to get wallpaper ID", e);
                }
                int savedId = prefs.getInt(KEY_WALLPAPER_ID, -2);

                if (cachedMask != null && currentId == savedId) {
                    isProcessing = false;
                    return;
                }
                if (currentId != savedId) {
                    cachedMask = null;
                    if (maskFile.exists()) maskFile.delete();
                }

                if (maskFile.exists() && currentId == savedId && cachedMask == null) {
                    Bitmap loaded = BitmapFactory.decodeFile(maskFile.getAbsolutePath());
                    if (loaded != null) {
                        cachedMask = loaded;
                        isProcessing = false;
                        toast(context, "Loaded cache OK");
                        if (listener != null) mainHandler.post(() -> listener.onReady(loaded));
                        return;
                    } else {
                        toast(context, "Cache corrupt, re-processing");
                        maskFile.delete();
                    }
                }

                Drawable drawable = null;
                try {
                    drawable = wm.getDrawable();
                } catch (Throwable e) {
                    Log.e(TAG, "Failed to get wallpaper drawable", e);
                }

                if (drawable == null) {
                    toast(context, "Wallpaper NULL");
                    isProcessing = false;
                    return;
                }

                Bitmap wallpaper;
                if (drawable instanceof BitmapDrawable && ((BitmapDrawable) drawable).getBitmap() != null) {
                    wallpaper = ((BitmapDrawable) drawable).getBitmap();
                } else {
                    int w = Math.max(1, drawable.getIntrinsicWidth());
                    int h = Math.max(1, drawable.getIntrinsicHeight());
                    wallpaper = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                    Canvas c = new Canvas(wallpaper);
                    drawable.setBounds(0, 0, c.getWidth(), c.getHeight());
                    drawable.draw(c);
                }

                if (wallpaper.getConfig() != Bitmap.Config.ARGB_8888) {
                    Bitmap software = wallpaper.copy(Bitmap.Config.ARGB_8888, false);
                    if (software != null) wallpaper = software;
                }

                int maxDim = 1080;
                float scale = Math.min(1f, (float) maxDim / Math.max(wallpaper.getWidth(), wallpaper.getHeight()));
                int targetW = Math.max(1, Math.round(wallpaper.getWidth() * scale));
                int targetH = Math.max(1, Math.round(wallpaper.getHeight() * scale));
                Bitmap rawScaled = Bitmap.createScaledBitmap(wallpaper, targetW, targetH, true);
                Bitmap tempScaled = rawScaled;
                if (rawScaled.getConfig() != Bitmap.Config.ARGB_8888) {
                    Bitmap softScaled = rawScaled.copy(Bitmap.Config.ARGB_8888, false);
                    if (softScaled != null) tempScaled = softScaled;
                }
                final Bitmap scaled = tempScaled;

                SelfieSegmenterOptions segmenterOptions = new SelfieSegmenterOptions.Builder()
                        .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                        .build();
                Segmenter segmenter = Segmentation.getClient(segmenterOptions);
                InputImage inputImage = InputImage.fromBitmap(scaled, 0);

                int finalCurrentId1 = currentId;
                segmenter.process(inputImage)
                        .addOnSuccessListener(segmentationMask -> {
                            executor.execute(() -> {
                                try {
                                    ByteBuffer buffer = segmentationMask.getBuffer();
                                    buffer.order(ByteOrder.nativeOrder());
                                    int maskW = segmentationMask.getWidth();
                                    int maskH = segmentationMask.getHeight();

                                    Bitmap matchedScaled = (scaled.getWidth() == maskW && scaled.getHeight() == maskH)
                                            ? scaled
                                            : Bitmap.createScaledBitmap(scaled, maskW, maskH, true);

                                    Bitmap result = Bitmap.createBitmap(maskW, maskH, Bitmap.Config.ARGB_8888);
                                    int[] srcPixels = new int[maskW * maskH];
                                    matchedScaled.getPixels(srcPixels, 0, maskW, 0, 0, maskW, maskH);

                                    int[] outPixels = new int[maskW * maskH];
                                    buffer.rewind();
                                    int personPixels = 0;
                                    for (int i = 0; i < maskW * maskH; i++) {
                                        float confidence = buffer.getFloat();
                                        if (confidence <= 0.55f) {
                                            outPixels[i] = Color.TRANSPARENT;
                                        } else if (confidence >= 0.85f) {
                                            outPixels[i] = srcPixels[i];
                                            personPixels++;
                                        } else {
                                            float alphaFactor = (confidence - 0.55f) / 0.30f;
                                            int c = srcPixels[i];
                                            int a = Math.round(Color.alpha(c) * alphaFactor);
                                            outPixels[i] = Color.argb(a, Color.red(c), Color.green(c), Color.blue(c));
                                            personPixels++;
                                        }
                                    }
                                    toast(context, "OK " + maskW + "x" + maskH + " px=" + personPixels);
                                    result.setPixels(outPixels, 0, maskW, 0, 0, maskW, maskH);

                                    try (FileOutputStream fos = new FileOutputStream(maskFile)) {
                                        result.compress(Bitmap.CompressFormat.PNG, 100, fos);
                                    }
                                    prefs.edit().putInt(KEY_WALLPAPER_ID, finalCurrentId1).apply();
                                    cachedMask = result;

                                    if (listener != null) {
                                        mainHandler.post(() -> listener.onReady(result));
                                    }
                                } catch (Throwable e) {
                                    toast(context, "PostErr: " + e.getMessage());
                                } finally {
                                    segmenter.close();
                                    isProcessing = false;
                                }
                            });
                        })
                        .addOnFailureListener(e -> {
                            toast(context, "MLKitFail: " + e.getMessage());
                            segmenter.close();
                            isProcessing = false;
                        });
            } catch (Throwable e) {
                toast(context, "Err: " + e.getClass().getSimpleName() + ": " + e.getMessage());
                isProcessing = false;
            }
        });
    }
}
