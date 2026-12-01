package com.team04.splitsmart.ui;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;

import com.team04.splitsmart.model.Receipt;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Turns a picked or photographed receipt into a JPEG small enough to store in the database
 * (at most {@link Receipt#MAX_IMAGE_BYTES}, about 1600 pixels on the long side, still easy to
 * read), and decodes stored receipts for thumbnails and the full-screen viewer (Project 2.5).
 * Decoding is slow, so callers run {@link #prepare} off the main thread.
 */
final class ReceiptImages {
    /** Long edge of a stored receipt; enough to read small print when zoomed in. */
    static final int MAX_EDGE = 1600;
    /** Long edge of a thumbnail bitmap. */
    static final int THUMBNAIL_EDGE = 320;
    /** Long edge decoded for the viewer. */
    static final int VIEWER_EDGE = 2048;

    private ReceiptImages() {
    }

    /** A compressed receipt photo ready to be stored. */
    static final class Prepared {
        final byte[] jpeg;
        final int width;
        final int height;

        Prepared(byte[] jpeg, int width, int height) {
            this.jpeg = jpeg;
            this.width = width;
            this.height = height;
        }
    }

    /** Reads, scales and compresses the image at {@code uri}. Call off the main thread. */
    static Prepared prepare(ContentResolver resolver, Uri uri) throws IOException {
        Bitmap bitmap = decode(resolver, uri);
        if (bitmap == null) {
            throw new IOException("Image could not be decoded");
        }
        return compress(bitmap);
    }

    /** JPEG-compresses a bitmap, lowering quality and then size until it fits the limit. */
    static Prepared compress(Bitmap source) throws IOException {
        Bitmap current = onWhite(scaleDown(source, MAX_EDGE));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        for (int attempt = 0; attempt < 5; attempt++) {
            for (int quality = 85; quality >= 55; quality -= 10) {
                output.reset();
                if (current.compress(Bitmap.CompressFormat.JPEG, quality, output)
                        && output.size() > 0 && output.size() <= Receipt.MAX_IMAGE_BYTES) {
                    return new Prepared(output.toByteArray(), current.getWidth(),
                            current.getHeight());
                }
            }
            current = Bitmap.createScaledBitmap(current,
                    Math.max(1, current.getWidth() * 3 / 4),
                    Math.max(1, current.getHeight() * 3 / 4), true);
        }
        throw new IOException("Image could not be compressed");
    }

    /** A small bitmap for a thumbnail, or {@code null} if the bytes are not an image. */
    static Bitmap thumbnail(byte[] jpeg) {
        return decodeBytes(jpeg, THUMBNAIL_EDGE);
    }

    /** A bitmap for the full-screen viewer, or {@code null} if the bytes are not an image. */
    static Bitmap full(byte[] jpeg) {
        return decodeBytes(jpeg, VIEWER_EDGE);
    }

    private static Bitmap decodeBytes(byte[] jpeg, int maxEdge) {
        if (jpeg == null || jpeg.length == 0) {
            return null;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, options);
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            return null;
        }
        options.inJustDecodeBounds = false;
        options.inSampleSize = sampleSize(options.outWidth, options.outHeight, maxEdge);
        return BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, options);
    }

    private static Bitmap decode(ContentResolver resolver, Uri uri) throws IOException {
        if (Build.VERSION.SDK_INT >= 28) {
            // ImageDecoder also applies the photo's rotation (EXIF orientation).
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri),
                    (decoder, info, source) -> {
                        int width = info.getSize().getWidth();
                        int height = info.getSize().getHeight();
                        float scale = Math.min(1f, MAX_EDGE / (float) Math.max(width, height));
                        decoder.setTargetSize(Math.max(1, Math.round(width * scale)),
                                Math.max(1, Math.round(height * scale)));
                        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    });
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream input = resolver.openInputStream(uri)) {
            BitmapFactory.decodeStream(input, null, options);
        }
        options.inJustDecodeBounds = false;
        options.inSampleSize = sampleSize(options.outWidth, options.outHeight, MAX_EDGE);
        try (InputStream input = resolver.openInputStream(uri)) {
            return BitmapFactory.decodeStream(input, null, options);
        }
    }

    private static Bitmap scaleDown(Bitmap bitmap, int maxEdge) {
        int longEdge = Math.max(bitmap.getWidth(), bitmap.getHeight());
        if (longEdge <= maxEdge) {
            return bitmap;
        }
        float scale = maxEdge / (float) longEdge;
        return Bitmap.createScaledBitmap(bitmap, Math.max(1, Math.round(bitmap.getWidth() * scale)),
                Math.max(1, Math.round(bitmap.getHeight() * scale)), true);
    }

    /** JPEG has no transparency: draw see-through images (screenshots, PNGs) on white. */
    private static Bitmap onWhite(Bitmap bitmap) {
        if (!bitmap.hasAlpha()) {
            return bitmap;
        }
        Bitmap opaque = Bitmap.createBitmap(bitmap.getWidth(), bitmap.getHeight(),
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(opaque);
        canvas.drawColor(Color.WHITE);
        canvas.drawBitmap(bitmap, 0, 0, null);
        return opaque;
    }

    static int sampleSize(int width, int height, int maxEdge) {
        int sample = 1;
        while (Math.max(width, height) / (sample * 2) >= maxEdge) {
            sample *= 2;
        }
        return sample;
    }
}
