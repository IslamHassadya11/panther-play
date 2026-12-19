package awt;

import awt.image.ImageObserver;

/** Stands in for java.awt.Image on Android. */
public abstract class Image {
    public static final int SCALE_DEFAULT = 1;
    public static final int SCALE_FAST = 2;
    public static final int SCALE_SMOOTH = 4;
    public static final int SCALE_REPLICATE = 8;
    public static final int SCALE_AREA_AVERAGING = 16;
    public static final Object UndefinedProperty = new Object();

    public abstract int getWidth(ImageObserver observer);

    public abstract int getHeight(ImageObserver observer);

    public abstract Graphics getGraphics();

    public Object getProperty(String name, ImageObserver observer) {
        return UndefinedProperty;
    }

    public Image getScaledInstance(int width, int height, int hints) {
        awt.image.BufferedImage src = (awt.image.BufferedImage) this;
        if (width < 0) {
            width = Math.max(1, src.getWidth() * height / Math.max(1, src.getHeight()));
        }
        if (height < 0) {
            height = Math.max(1, src.getHeight() * width / Math.max(1, src.getWidth()));
        }
        android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(src.bitmap(), Math.max(1, width),
                Math.max(1, height), (hints & (SCALE_SMOOTH | SCALE_AREA_AVERAGING)) != 0);
        return new awt.image.BufferedImage(scaled.copy(android.graphics.Bitmap.Config.ARGB_8888, true));
    }

    public void flush() {
    }
}
