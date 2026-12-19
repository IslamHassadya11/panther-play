package awt.image;

import awt.Graphics;
import awt.Graphics2D;
import awt.Image;
import awt.Transparency;

/** Stands in for java.awt.image.BufferedImage on Android: an Android bitmap. */
public class BufferedImage extends Image implements Transparency {
    public static final int TYPE_CUSTOM = 0;
    public static final int TYPE_INT_RGB = 1;
    public static final int TYPE_INT_ARGB = 2;
    public static final int TYPE_INT_ARGB_PRE = 3;
    public static final int TYPE_INT_BGR = 4;
    public static final int TYPE_3BYTE_BGR = 5;
    public static final int TYPE_4BYTE_ABGR = 6;
    public static final int TYPE_4BYTE_ABGR_PRE = 7;
    public static final int TYPE_USHORT_565_RGB = 8;
    public static final int TYPE_USHORT_555_RGB = 9;
    public static final int TYPE_BYTE_GRAY = 10;
    public static final int TYPE_USHORT_GRAY = 11;
    public static final int TYPE_BYTE_BINARY = 12;
    public static final int TYPE_BYTE_INDEXED = 13;

    private final android.graphics.Bitmap bitmap;
    private final int type;
    /** Grows on every change of the pixels, so a drawing of the image can tell it changed. */
    private int generation;

    public BufferedImage(int width, int height, int imageType) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Width (" + width + ") and height (" + height + ") cannot be <= 0");
        }
        bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888);
        type = imageType;
        if (!hasAlpha(imageType)) {
            bitmap.eraseColor(0xff000000);
            bitmap.setHasAlpha(false);
        }
    }

    /** An image of an Android bitmap (made mutable when it is not). */
    public BufferedImage(android.graphics.Bitmap bitmap) {
        this.bitmap = bitmap.isMutable() && bitmap.getConfig() == android.graphics.Bitmap.Config.ARGB_8888 ? bitmap
                : bitmap.copy(android.graphics.Bitmap.Config.ARGB_8888, true);
        this.type = TYPE_INT_ARGB;
    }

    private static boolean hasAlpha(int type) {
        return type == TYPE_INT_ARGB || type == TYPE_INT_ARGB_PRE || type == TYPE_4BYTE_ABGR
                || type == TYPE_4BYTE_ABGR_PRE || type == TYPE_CUSTOM || type == TYPE_BYTE_INDEXED;
    }

    /** The bitmap behind this image. */
    public android.graphics.Bitmap bitmap() {
        return bitmap;
    }

    public int generation() {
        return generation;
    }

    public void changed() {
        generation++;
    }

    public int getType() {
        return type;
    }

    public int getWidth() {
        return bitmap.getWidth();
    }

    public int getHeight() {
        return bitmap.getHeight();
    }

    @Override
    public int getWidth(ImageObserver observer) {
        return getWidth();
    }

    @Override
    public int getHeight(ImageObserver observer) {
        return getHeight();
    }

    public int getMinX() {
        return 0;
    }

    public int getMinY() {
        return 0;
    }

    public Graphics2D createGraphics() {
        generation++;
        return new awt.CanvasGraphics(this);
    }

    @Override
    public Graphics getGraphics() {
        return createGraphics();
    }

    public int getRGB(int x, int y) {
        int c = bitmap.getPixel(x, y);
        return hasAlpha(type) ? c : c | 0xff000000;
    }

    public int[] getRGB(int startX, int startY, int w, int h, int[] rgbArray, int offset, int scansize) {
        if (rgbArray == null) {
            rgbArray = new int[offset + h * scansize];
        }
        bitmap.getPixels(rgbArray, offset, scansize, startX, startY, w, h);
        if (!hasAlpha(type)) {
            for (int i = 0; i < rgbArray.length; i++) {
                rgbArray[i] |= 0xff000000;
            }
        }
        return rgbArray;
    }

    public void setRGB(int x, int y, int rgb) {
        bitmap.setPixel(x, y, hasAlpha(type) ? rgb : rgb | 0xff000000);
        generation++;
    }

    public void setRGB(int startX, int startY, int w, int h, int[] rgbArray, int offset, int scansize) {
        if (!hasAlpha(type)) {
            int[] copy = rgbArray.clone();
            for (int i = 0; i < copy.length; i++) {
                copy[i] |= 0xff000000;
            }
            rgbArray = copy;
        }
        bitmap.setPixels(rgbArray, offset, scansize, startX, startY, w, h);
        generation++;
    }

    public BufferedImage getSubimage(int x, int y, int w, int h) {
        return new BufferedImage(android.graphics.Bitmap.createBitmap(bitmap, x, y, w, h));
    }

    @Override
    public int getTransparency() {
        return hasAlpha(type) ? TRANSLUCENT : OPAQUE;
    }

    public boolean isAlphaPremultiplied() {
        return false;
    }

    @Override
    public String toString() {
        return "BufferedImage@" + Integer.toHexString(hashCode()) + ": type = " + type + " " + getWidth() + "x"
                + getHeight();
    }
}
