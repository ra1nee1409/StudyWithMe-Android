package com.studywithme.android.core.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.studywithme.android.BuildConfig;
import com.studywithme.android.di.NetworkModule;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Lightweight image loader backed by the app's shared OkHttpClient and an in-memory LruCache.
 * Resolves relative web paths against BuildConfig.API_BASE_URL.
 */
public final class NetworkImageLoader {

    private static final int CACHE_SIZE_KB = 8 * 1024;
    private static final int MAX_IMAGE_DIM_PX = 1024;
    private static final int MAX_IMAGE_BYTES = 10 * 1024 * 1024;
    private static volatile LruCache<String, Bitmap> memoryCache;
    private static volatile Handler mainHandler;
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(3);

    private NetworkImageLoader() {
    }

    @NonNull
    private static LruCache<String, Bitmap> getCache() {
        if (memoryCache == null) {
            synchronized (NetworkImageLoader.class) {
                if (memoryCache == null) {
                    memoryCache = new LruCache<>(CACHE_SIZE_KB) {
                        @Override
                        protected int sizeOf(@NonNull String key, @NonNull Bitmap value) {
                            return Math.max(1, value.getByteCount() / 1024);
                        }
                    };
                }
            }
        }
        return memoryCache;
    }

    @NonNull
    private static Handler getMainHandler() {
        if (mainHandler == null) {
            synchronized (NetworkImageLoader.class) {
                if (mainHandler == null) {
                    mainHandler = new Handler(Looper.getMainLooper());
                }
            }
        }
        return mainHandler;
    }

    @Nullable
    public static String resolveUrl(@NonNull String baseUrl, @Nullable String rawUrl) {
        if (rawUrl == null) {
            return null;
        }
        String trimmed = rawUrl.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }
        String normalizedBase = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        String normalizedPath = trimmed.startsWith("/") ? trimmed.substring(1) : trimmed;
        return normalizedBase + normalizedPath;
    }

    public static void load(
            @NonNull ImageView imageView,
            @Nullable String rawUrl,
            @DrawableRes int placeholderRes
    ) {
        String resolvedUrl = resolveUrl(BuildConfig.API_BASE_URL, rawUrl);
        imageView.setTag(resolvedUrl);

        if (resolvedUrl == null) {
            imageView.setImageResource(placeholderRes);
            return;
        }

        LruCache<String, Bitmap> cache = getCache();
        Bitmap cached = cache.get(resolvedUrl);
        if (cached != null && !cached.isRecycled()) {
            imageView.setImageBitmap(cached);
            return;
        }

        imageView.setImageResource(placeholderRes);
        Context appContext = imageView.getContext().getApplicationContext();
        OkHttpClient client = NetworkModule.provideOkHttpClient(appContext);
        Handler handler = getMainHandler();
        WeakReference<ImageView> viewRef = new WeakReference<>(imageView);

        // shortcut: no disk cache, upgrade to Glide/Coil when gallery/media screens grow
        EXECUTOR.execute(() -> {
            Bitmap decoded = fetchBitmap(client, resolvedUrl);
            if (decoded != null) {
                cache.put(resolvedUrl, decoded);
                handler.post(() -> {
                    ImageView target = viewRef.get();
                    if (target != null && resolvedUrl.equals(target.getTag())) {
                        target.setImageBitmap(decoded);
                    }
                });
            }
        });
    }

    @Nullable
    private static Bitmap fetchBitmap(@NonNull OkHttpClient client, @NonNull String url) {
        Request request = new Request.Builder().url(url).get().build();
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                return null;
            }
            ResponseBody body = response.body();
            if (body == null) {
                return null;
            }
            byte[] bytes;
            try (InputStream is = body.byteStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                int total = 0;
                int read;
                while ((read = is.read(buffer)) != -1) {
                    total += read;
                    if (total > MAX_IMAGE_BYTES) {
                        return null;
                    }
                    out.write(buffer, 0, read);
                }
                bytes = out.toByteArray();
            }
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }
            int inSampleSize = 1;
            int maxSide = Math.max(bounds.outWidth, bounds.outHeight);
            while (maxSide / inSampleSize > MAX_IMAGE_DIM_PX) {
                inSampleSize *= 2;
            }
            BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
            decodeOpts.inSampleSize = inSampleSize;
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, decodeOpts);
        } catch (Exception ignored) {
            return null;
        }
    }
}
