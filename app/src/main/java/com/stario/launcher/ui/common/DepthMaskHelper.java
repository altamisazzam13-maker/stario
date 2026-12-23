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

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.Segmentation;
import com.google.mlkit.vision.segmentation.Segmenter;
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DepthMaskHelper {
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

    @SuppressLint("MissingPermission")
    public static void ensureMask(Context context, OnMaskReadyListener listener) {
        if (isProcessing) return;

        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        File maskFile = new File(context.getFilesDir(), MASK_FILENAME);
        WallpaperManager wm = WallpaperManager.getInstance(context);

        int currentId = -1;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            currentId = wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM);
        }
        int savedId = prefs.getInt(KEY_WALLPAPER_ID, -2);

        if (cachedMask != null && currentId == savedId) {
            if (listener != null) listener.onReady(cachedMask);
            return;
        }

        if (maskFile.exists() && currentId == savedId && cachedMask == null) {
            isProcessing = true;
            executor.execute(() -> {
                Bitmap loaded = BitmapFactory.decodeFile(maskFile.getAbsolutePath());
                cachedMask = loaded;
                isProcessing = false;
                if (listener != null && loaded != null) {
                    mainHandler.post(() -> listener.onReady(loaded));
                }
            });
            return;
        }

        isProcessing = true;
        int finalCurrentId = currentId;
        executor.execute(() -> {
            try {
                Drawable drawable = wm.getDrawable();
                if (drawable == null) {
                    isProcessing = false;
                    return;
                }

                Bitmap wallpaper;
                if (drawable instanceof BitmapDrawable) {
                    wallpaper = ((BitmapDrawable) drawable).getBitmap();
                } else {
                    wallpaper = Bitmap.createBitmap(
                            Math.max(1, drawable.getIntrinsicWidth()),
                            Math.max(1, drawable.getIntrinsicHeight()),
                            Bitmap.Config.ARGB_8888
                    );
                    Canvas c = new Canvas(wallpaper);
                    drawable.setBounds(0, 0, c.getWidth(), c.getHeight());
                    drawable.draw(c);
                }

                if (wallpaper == null) {
                    isProcessing = false;
                    return;
                }

                int maxDim = 1080;
                float scale = Math.min(1f, (float) maxDim / Math.max(wallpaper.getWidth(), wallpaper.getHeight()));
                int targetW = Math.round(wallpaper.getWidth() * scale);
                int targetH = Math.round(wallpaper.getHeight() * scale);
                Bitmap scaled = Bitmap.createScaledBitmap(wallpaper, targetW, targetH, true);

                SelfieSegmenterOptions options = new SelfieSegmenterOptions.Builder()
                        .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                        .build();
                Segmenter segmenter = Segmentation.getClient(options);
                InputImage inputImage = InputImage.fromBitmap(scaled, 0);

                segmenter.process(inputImage)
                        .addOnSuccessListener(segmentationMask -> {
                            executor.execute(() -> {
                                try {
                                    ByteBuffer buffer = segmentationMask.getBuffer();
                                    int maskW = segmentationMask.getWidth();
                                    int maskH = segmentationMask.getHeight();

                                    Bitmap result = Bitmap.createBitmap(maskW, maskH, Bitmap.Config.ARGB_8888);
                                    int[] srcPixels = new int[maskW * maskH];
                                    scaled.getPixels(srcPixels, 0, maskW, 0, 0, maskW, maskH);

                                    int[] outPixels = new int[maskW * maskH];
                                    buffer.rewind();
                                    for (int i = 0; i < maskW * maskH; i++) {
                                        float confidence = buffer.getFloat();
                                        if (confidence > 0.6f) {
                                            outPixels[i] = srcPixels[i];
                                        } else {
                                            outPixels[i] = Color.TRANSPARENT;
                                        }
                                    }
                                    result.setPixels(outPixels, 0, maskW, 0, 0, maskW, maskH);

                                    try (FileOutputStream fos = new FileOutputStream(maskFile)) {
                                        result.compress(Bitmap.CompressFormat.PNG, 100, fos);
                                    }
                                    prefs.edit().putInt(KEY_WALLPAPER_ID, finalCurrentId).apply();
                                    cachedMask = result;

                                    if (listener != null) {
                                        mainHandler.post(() -> listener.onReady(result));
                                    }
                                } catch (Throwable ignored) {
                                } finally {
                                    segmenter.close();
                                    isProcessing = false;
                                }
                            });
                        })
                        .addOnFailureListener(e -> {
                            segmenter.close();
                            isProcessing = false;
                        });
            } catch (Throwable e) {
                isProcessing = false;
            }
        });
    }
}
