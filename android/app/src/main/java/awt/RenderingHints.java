package awt;

import java.util.HashMap;
import java.util.Map;

/** Stands in for java.awt.RenderingHints on Android. */
public class RenderingHints extends HashMap<Object, Object> implements Cloneable {
    public abstract static class Key {
        private final int privatekey;

        protected Key(int privatekey) {
            this.privatekey = privatekey;
        }

        public abstract boolean isCompatibleValue(Object val);

        protected final int intKey() {
            return privatekey;
        }

        @Override
        public final int hashCode() {
            return super.hashCode();
        }

        @Override
        public final boolean equals(Object o) {
            return this == o;
        }
    }

    private static final class K extends Key {
        private final String name;

        K(int key, String name) {
            super(key);
            this.name = name;
        }

        @Override
        public boolean isCompatibleValue(Object val) {
            return val instanceof V v && v.key == this;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private static final class V {
        final Key key;
        final String name;

        V(Key key, String name) {
            this.key = key;
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public static final Key KEY_ANTIALIASING = new K(1, "Global antialiasing enable key");
    public static final Object VALUE_ANTIALIAS_ON = new V(KEY_ANTIALIASING, "Antialiased rendering mode");
    public static final Object VALUE_ANTIALIAS_OFF = new V(KEY_ANTIALIASING, "Nonantialiased rendering mode");
    public static final Object VALUE_ANTIALIAS_DEFAULT = new V(KEY_ANTIALIASING, "Default antialiasing rendering mode");
    public static final Key KEY_RENDERING = new K(2, "Global rendering quality key");
    public static final Object VALUE_RENDER_SPEED = new V(KEY_RENDERING, "Fastest rendering methods");
    public static final Object VALUE_RENDER_QUALITY = new V(KEY_RENDERING, "Highest quality rendering methods");
    public static final Object VALUE_RENDER_DEFAULT = new V(KEY_RENDERING, "Default rendering methods");
    public static final Key KEY_DITHERING = new K(3, "Dithering quality key");
    public static final Object VALUE_DITHER_DISABLE = new V(KEY_DITHERING, "Nondithered rendering mode");
    public static final Object VALUE_DITHER_ENABLE = new V(KEY_DITHERING, "Dithered rendering mode");
    public static final Object VALUE_DITHER_DEFAULT = new V(KEY_DITHERING, "Default dithering mode");
    public static final Key KEY_TEXT_ANTIALIASING = new K(4, "Text-specific antialiasing enable key");
    public static final Object VALUE_TEXT_ANTIALIAS_ON = new V(KEY_TEXT_ANTIALIASING, "Antialiased text mode");
    public static final Object VALUE_TEXT_ANTIALIAS_OFF = new V(KEY_TEXT_ANTIALIASING, "Nonantialiased text mode");
    public static final Object VALUE_TEXT_ANTIALIAS_DEFAULT = new V(KEY_TEXT_ANTIALIASING, "Default antialiasing text mode");
    public static final Object VALUE_TEXT_ANTIALIAS_GASP = new V(KEY_TEXT_ANTIALIASING, "gasp antialiasing text mode");
    public static final Object VALUE_TEXT_ANTIALIAS_LCD_HRGB = new V(KEY_TEXT_ANTIALIASING, "LCD HRGB antialiasing text mode");
    public static final Object VALUE_TEXT_ANTIALIAS_LCD_HBGR = new V(KEY_TEXT_ANTIALIASING, "LCD HBGR antialiasing text mode");
    public static final Object VALUE_TEXT_ANTIALIAS_LCD_VRGB = new V(KEY_TEXT_ANTIALIASING, "LCD VRGB antialiasing text mode");
    public static final Object VALUE_TEXT_ANTIALIAS_LCD_VBGR = new V(KEY_TEXT_ANTIALIASING, "LCD VBGR antialiasing text mode");
    public static final Key KEY_TEXT_LCD_CONTRAST = new K(5, "Text-specific LCD contrast key");
    public static final Key KEY_FRACTIONALMETRICS = new K(6, "Fractional metrics enable key");
    public static final Object VALUE_FRACTIONALMETRICS_OFF = new V(KEY_FRACTIONALMETRICS, "Integer text metrics mode");
    public static final Object VALUE_FRACTIONALMETRICS_ON = new V(KEY_FRACTIONALMETRICS, "Fractional text metrics mode");
    public static final Object VALUE_FRACTIONALMETRICS_DEFAULT = new V(KEY_FRACTIONALMETRICS, "Default fractional text metrics mode");
    public static final Key KEY_INTERPOLATION = new K(7, "Image interpolation method key");
    public static final Object VALUE_INTERPOLATION_NEAREST_NEIGHBOR = new V(KEY_INTERPOLATION, "Nearest Neighbor image interpolation mode");
    public static final Object VALUE_INTERPOLATION_BILINEAR = new V(KEY_INTERPOLATION, "Bilinear image interpolation mode");
    public static final Object VALUE_INTERPOLATION_BICUBIC = new V(KEY_INTERPOLATION, "Bicubic image interpolation mode");
    public static final Key KEY_ALPHA_INTERPOLATION = new K(8, "Alpha blending interpolation method key");
    public static final Object VALUE_ALPHA_INTERPOLATION_SPEED = new V(KEY_ALPHA_INTERPOLATION, "Fastest alpha blending methods");
    public static final Object VALUE_ALPHA_INTERPOLATION_QUALITY = new V(KEY_ALPHA_INTERPOLATION, "Highest quality alpha blending methods");
    public static final Object VALUE_ALPHA_INTERPOLATION_DEFAULT = new V(KEY_ALPHA_INTERPOLATION, "Default alpha blending methods");
    public static final Key KEY_COLOR_RENDERING = new K(9, "Color rendering quality key");
    public static final Object VALUE_COLOR_RENDER_SPEED = new V(KEY_COLOR_RENDERING, "Fastest color rendering mode");
    public static final Object VALUE_COLOR_RENDER_QUALITY = new V(KEY_COLOR_RENDERING, "Highest quality color rendering mode");
    public static final Object VALUE_COLOR_RENDER_DEFAULT = new V(KEY_COLOR_RENDERING, "Default color rendering mode");
    public static final Key KEY_STROKE_CONTROL = new K(10, "Stroke normalization control key");
    public static final Object VALUE_STROKE_DEFAULT = new V(KEY_STROKE_CONTROL, "Default stroke normalization");
    public static final Object VALUE_STROKE_NORMALIZE = new V(KEY_STROKE_CONTROL, "Normalize strokes for consistent rendering");
    public static final Object VALUE_STROKE_PURE = new V(KEY_STROKE_CONTROL, "Pure stroke conversion for accurate paths");
    public static final Key KEY_RESOLUTION_VARIANT = new K(11, "Global image resolution variant key");
    public static final Object VALUE_RESOLUTION_VARIANT_DEFAULT = new V(KEY_RESOLUTION_VARIANT, "Choose image resolutions based on a default heuristic");

    public RenderingHints(Map<Key, ?> init) {
        if (init != null) {
            putAll(init);
        }
    }

    public RenderingHints(Key key, Object value) {
        put(key, value);
    }

    public void add(RenderingHints hints) {
        putAll(hints);
    }

    @Override
    public Object clone() {
        return super.clone();
    }
}
