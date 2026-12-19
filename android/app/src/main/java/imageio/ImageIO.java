package imageio;

import awt.image.BufferedImage;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;

/** Stands in for javax.imageio.ImageIO on Android, with Android's image decoders. */
public final class ImageIO {
    private ImageIO() {
    }

    public static BufferedImage read(InputStream input) throws IOException {
        if (input == null) {
            throw new IllegalArgumentException("input == null!");
        }
        android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
        o.inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888;
        o.inMutable = true;
        o.inScaled = false;
        android.graphics.Bitmap b = android.graphics.BitmapFactory.decodeStream(input, null, o);
        return b == null ? null : new BufferedImage(b);
    }

    public static BufferedImage read(File input) throws IOException {
        if (input == null) {
            throw new IllegalArgumentException("input == null!");
        }
        if (!input.canRead()) {
            throw new IOException("Can't read input file!");
        }
        try (InputStream in = new java.io.FileInputStream(input)) {
            return read(in);
        }
    }

    public static BufferedImage read(URL input) throws IOException {
        if (input == null) {
            throw new IllegalArgumentException("input == null!");
        }
        try (InputStream in = input.openStream()) {
            return read(in);
        }
    }

    public static boolean write(awt.Image im, String formatName, OutputStream output) throws IOException {
        BufferedImage img = (BufferedImage) im;
        android.graphics.Bitmap.CompressFormat f = formatName.equalsIgnoreCase("jpg")
                || formatName.equalsIgnoreCase("jpeg") ? android.graphics.Bitmap.CompressFormat.JPEG
                : android.graphics.Bitmap.CompressFormat.PNG;
        return img.bitmap().compress(f, 92, output);
    }

    public static boolean write(awt.Image im, String formatName, File output) throws IOException {
        try (OutputStream out = new java.io.FileOutputStream(output)) {
            return write(im, formatName, out);
        }
    }

    public static String[] getReaderFormatNames() {
        return new String[]{"png", "jpg", "jpeg", "gif", "bmp", "webp"};
    }

    public static String[] getWriterFormatNames() {
        return new String[]{"png", "jpg", "jpeg"};
    }

    public static void setUseCache(boolean useCache) {
    }
}
