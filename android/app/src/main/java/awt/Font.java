package awt;

import awt.font.FontRenderContext;
import awt.font.TextAttribute;
import awt.geom.AffineTransform;
import awt.geom.Rectangle2D;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.text.AttributedCharacterIterator.Attribute;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Stands in for java.awt.Font on Android, drawn with Android typefaces. */
public class Font implements java.io.Serializable {
    public static final String DIALOG = "Dialog";
    public static final String DIALOG_INPUT = "DialogInput";
    public static final String SANS_SERIF = "SansSerif";
    public static final String SERIF = "Serif";
    public static final String MONOSPACED = "Monospaced";
    public static final int PLAIN = 0;
    public static final int BOLD = 1;
    public static final int ITALIC = 2;
    public static final int ROMAN_BASELINE = 0;
    public static final int CENTER_BASELINE = 1;
    public static final int HANGING_BASELINE = 2;
    public static final int TRUETYPE_FONT = 0;
    public static final int TYPE1_FONT = 1;
    public static final int LAYOUT_LEFT_TO_RIGHT = 0;
    public static final int LAYOUT_RIGHT_TO_LEFT = 1;
    public static final int LAYOUT_NO_START_CONTEXT = 2;
    public static final int LAYOUT_NO_LIMIT_CONTEXT = 4;

    /** Fonts made from font files, by family name in lower case. */
    static final Map<String, android.graphics.Typeface> FAMILIES = new ConcurrentHashMap<>();
    private static final Map<String, android.graphics.Typeface> STYLED = new ConcurrentHashMap<>();
    private static final ThreadLocal<android.graphics.Paint> MEASURE = ThreadLocal.withInitial(() -> {
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setSubpixelText(true);
        return p;
    });

    protected String name;
    protected int style;
    protected int size;
    protected float pointSize;
    private final android.graphics.Typeface base;
    private float tracking;
    private String family;

    public Font(String name, int style, int size) {
        this(name, style, (float) size);
    }

    private Font(String name, int style, float size) {
        this.name = name == null ? "Default" : name;
        this.style = (style & ~0x03) == 0 ? style : 0;
        this.pointSize = size;
        this.size = (int) (size + 0.5);
        this.base = baseOf(this.name);
        this.family = familyOf(this.name);
    }

    private Font(Font from, int style, float size, float tracking) {
        this.name = from.name;
        this.style = style;
        this.pointSize = size;
        this.size = (int) (size + 0.5);
        this.base = from.base;
        this.tracking = tracking;
        this.family = from.family;
    }

    /** A copy of a font (with its typeface, size and spacing), as Java's protected copy constructor. */
    protected Font(Font font) {
        this.name = font.name;
        this.family = font.family;
        this.style = font.style;
        this.pointSize = font.pointSize;
        this.size = font.size;
        this.base = font.base;
        this.tracking = font.tracking;
    }

    private Font(String name, android.graphics.Typeface base, float size) {
        this.name = name;
        this.family = name;
        this.style = PLAIN;
        this.pointSize = size;
        this.size = (int) (size + 0.5);
        this.base = base;
    }

    public Font(Map<? extends Attribute, ?> attributes) {
        this(attributes.get(TextAttribute.FAMILY) instanceof String f ? f : DIALOG,
                styleOf(attributes), attributes.get(TextAttribute.SIZE) instanceof Number n ? n.floatValue() : 12f);
        if (attributes.get(TextAttribute.TRACKING) instanceof Number t) {
            tracking = t.floatValue();
        }
    }

    private static int styleOf(Map<? extends Attribute, ?> a) {
        int s = PLAIN;
        if (a.get(TextAttribute.WEIGHT) instanceof Number w && w.floatValue() >= 2.0f) {
            s |= BOLD;
        }
        if (a.get(TextAttribute.POSTURE) instanceof Number p && p.floatValue() >= 0.2f) {
            s |= ITALIC;
        }
        return s;
    }

    private static String familyOf(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "dialog", "default" -> DIALOG;
            case "sansserif" -> SANS_SERIF;
            case "serif" -> SERIF;
            case "monospaced" -> MONOSPACED;
            case "dialoginput" -> DIALOG_INPUT;
            default -> FAMILIES.containsKey(name.toLowerCase(Locale.ROOT)) ? name : name;
        };
    }

    private static android.graphics.Typeface baseOf(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        android.graphics.Typeface made = FAMILIES.get(key);
        if (made != null) {
            return made;
        }
        return switch (key) {
            case "serif", "times new roman", "times" -> android.graphics.Typeface.SERIF;
            case "monospaced", "dialoginput", "courier new", "courier", "consolas" -> Logical.mono(PLAIN);
            default -> Logical.sans(PLAIN);
        };
    }

    /**
     * The letters of Java's logical fonts as the PC draws them: Dialog and SansSerif are Inter (Hebrew and Arabic
     * from DejaVu Sans), Monospaced is DejaVu Sans Mono. The files come with the app, so text measures the same as on
     * the PC and the screens lay out the same.
     */
    private static final class Logical {
        private static final android.graphics.Typeface[] SANS = new android.graphics.Typeface[4];
        private static final android.graphics.Typeface[] MONO = new android.graphics.Typeface[4];

        static synchronized android.graphics.Typeface sans(int style) {
            if (SANS[style] == null) {
                boolean bold = (style & BOLD) != 0;
                SANS[style] = build(bold ? "Inter-Bold.otf" : "Inter-Regular.otf",
                        bold ? "DejaVuSans-Bold.ttf" : "DejaVuSans.ttf", style, android.graphics.Typeface.SANS_SERIF);
            }
            return SANS[style];
        }

        static synchronized android.graphics.Typeface mono(int style) {
            if (MONO[style] == null) {
                boolean bold = (style & BOLD) != 0;
                MONO[style] = build(bold ? "DejaVuSansMono-Bold.ttf" : "DejaVuSansMono.ttf", null, style,
                        android.graphics.Typeface.MONOSPACE);
            }
            return MONO[style];
        }

        static boolean isLogical(android.graphics.Typeface t) {
            return t != null && (t == SANS[0] || t == MONO[0]);
        }

        private static android.graphics.Typeface build(String file, String fallback, int style,
                                                        android.graphics.Typeface system) {
            try {
                int weight = (style & BOLD) != 0 ? 700 : 400;
                int slant = (style & ITALIC) != 0 ? android.graphics.fonts.FontStyle.FONT_SLANT_ITALIC
                        : android.graphics.fonts.FontStyle.FONT_SLANT_UPRIGHT;
                android.graphics.fonts.FontFamily main = family(file, weight);
                android.graphics.Typeface.CustomFallbackBuilder b =
                        new android.graphics.Typeface.CustomFallbackBuilder(main);
                if (fallback != null) {
                    b.addCustomFallback(family(fallback, weight));
                }
                b.setSystemFallback(system == android.graphics.Typeface.MONOSPACE ? "monospace" : "sans-serif");
                b.setStyle(new android.graphics.fonts.FontStyle(weight, slant));
                return b.build();
            } catch (IOException | RuntimeException e) {
                return android.graphics.Typeface.create(system, style);
            }
        }

        private static android.graphics.fonts.FontFamily family(String file, int weight) throws IOException {
            File copy = new File(System.getProperty("java.io.tmpdir"), "pantherludo-" + file);
            if (!copy.isFile() || copy.length() == 0) {
                try (InputStream in = Font.class.getResourceAsStream("/awt/fonts/" + file)) {
                    if (in == null) {
                        throw new IOException("missing " + file);
                    }
                    File part = new File(copy.getPath() + ".part");
                    java.nio.file.Files.copy(in, part.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    if (!part.renameTo(copy)) {
                        throw new IOException("cannot keep " + file);
                    }
                }
            }
            android.graphics.fonts.Font font = new android.graphics.fonts.Font.Builder(copy).setWeight(weight).build();
            return new android.graphics.fonts.FontFamily.Builder(font).build();
        }
    }

    /** The Android typeface of this font, with its style. */
    public android.graphics.Typeface typeface() {
        if (style == PLAIN) {
            return base;
        }
        if (Logical.isLogical(base)) {
            return base == Logical.SANS[0] ? Logical.sans(style) : Logical.mono(style);
        }
        String key = System.identityHashCode(base) + "/" + style;
        return STYLED.computeIfAbsent(key, k -> android.graphics.Typeface.create(base,
                style == (BOLD | ITALIC) ? android.graphics.Typeface.BOLD_ITALIC
                        : style == BOLD ? android.graphics.Typeface.BOLD : android.graphics.Typeface.ITALIC));
    }

    /** Puts this font into an Android paint. */
    public void applyTo(android.graphics.Paint p) {
        p.setTypeface(typeface());
        p.setTextSize(pointSize);
        p.setLetterSpacing(tracking);
        boolean fakeBold = (style & BOLD) != 0 && !typeface().isBold();
        p.setFakeBoldText(fakeBold);
        p.setTextSkewX((style & ITALIC) != 0 && !typeface().isItalic() ? -0.25f : 0f);
    }

    /** A paint for measuring text in this font (one per thread). */
    public android.graphics.Paint measuring() {
        android.graphics.Paint p = MEASURE.get();
        applyTo(p);
        return p;
    }

    public float tracking() {
        return tracking;
    }

    public String getName() {
        return name;
    }

    public String getFontName() {
        return name;
    }

    public String getFontName(Locale l) {
        return name;
    }

    public String getFamily() {
        return family;
    }

    public String getFamily(Locale l) {
        return family;
    }

    public String getPSName() {
        return name;
    }

    public int getStyle() {
        return style;
    }

    public int getSize() {
        return size;
    }

    public float getSize2D() {
        return pointSize;
    }

    public boolean isPlain() {
        return style == 0;
    }

    public boolean isBold() {
        return (style & BOLD) != 0;
    }

    public boolean isItalic() {
        return (style & ITALIC) != 0;
    }

    public boolean isTransformed() {
        return false;
    }

    public boolean hasLayoutAttributes() {
        return tracking != 0;
    }

    public AffineTransform getTransform() {
        return new AffineTransform();
    }

    public Font deriveFont(float size) {
        return new Font(this, style, size, tracking);
    }

    public Font deriveFont(int style) {
        return new Font(this, style, pointSize, tracking);
    }

    public Font deriveFont(int style, float size) {
        return new Font(this, style, size, tracking);
    }

    public Font deriveFont(AffineTransform trans) {
        return new Font(this, style, (float) (pointSize * Math.abs(trans.getScaleY())), tracking);
    }

    public Font deriveFont(int style, AffineTransform trans) {
        return deriveFont(style).deriveFont(trans);
    }

    public Font deriveFont(Map<? extends Attribute, ?> attributes) {
        float t = attributes.get(TextAttribute.TRACKING) instanceof Number n ? n.floatValue() : tracking;
        float s = attributes.get(TextAttribute.SIZE) instanceof Number n ? n.floatValue() : pointSize;
        int st = style;
        if (attributes.containsKey(TextAttribute.WEIGHT) || attributes.containsKey(TextAttribute.POSTURE)) {
            st = styleOf(attributes);
        }
        return new Font(this, st, s, t);
    }

    public Map<TextAttribute, ?> getAttributes() {
        Map<TextAttribute, Object> m = new HashMap<>();
        m.put(TextAttribute.FAMILY, family);
        m.put(TextAttribute.SIZE, pointSize);
        m.put(TextAttribute.WEIGHT, isBold() ? TextAttribute.WEIGHT_BOLD : TextAttribute.WEIGHT_REGULAR);
        m.put(TextAttribute.POSTURE, isItalic() ? TextAttribute.POSTURE_OBLIQUE : TextAttribute.POSTURE_REGULAR);
        m.put(TextAttribute.TRACKING, tracking);
        return m;
    }

    public boolean canDisplay(char c) {
        return canDisplay((int) c);
    }

    public boolean canDisplay(int codePoint) {
        return measuring().hasGlyph(new String(Character.toChars(codePoint)));
    }

    public int canDisplayUpTo(String str) {
        android.graphics.Paint p = measuring();
        for (int i = 0; i < str.length(); ) {
            int cp = str.codePointAt(i);
            if (!Character.isWhitespace(cp) && !p.hasGlyph(new String(Character.toChars(cp)))) {
                return i;
            }
            i += Character.charCount(cp);
        }
        return -1;
    }

    public int canDisplayUpTo(char[] text, int start, int limit) {
        int r = canDisplayUpTo(new String(text, start, limit - start));
        return r < 0 ? -1 : start + r;
    }

    public Rectangle2D getStringBounds(String str, FontRenderContext frc) {
        android.graphics.Paint p = measuring();
        android.graphics.Paint.FontMetrics fm = p.getFontMetrics();
        return new Rectangle2D.Float(0, fm.ascent, p.measureText(str), fm.descent - fm.ascent + fm.leading);
    }

    public Rectangle2D getStringBounds(char[] chars, int begin, int limit, FontRenderContext frc) {
        return getStringBounds(new String(chars, begin, limit - begin), frc);
    }

    public awt.font.LineMetrics getLineMetrics(String str, FontRenderContext frc) {
        return new awt.font.LineMetrics(this, str.length());
    }

    public static Font createFont(int fontFormat, InputStream fontStream) throws FontFormatException, IOException {
        File temp = File.createTempFile("font", ".ttf");
        try (java.io.OutputStream out = new java.io.FileOutputStream(temp)) {
            fontStream.transferTo(out);
        }
        return createFont(fontFormat, temp);
    }

    public static Font createFont(int fontFormat, File fontFile) throws FontFormatException, IOException {
        android.graphics.Typeface t;
        try {
            t = android.graphics.Typeface.createFromFile(fontFile);
        } catch (RuntimeException e) {
            throw new FontFormatException(e.getMessage());
        }
        if (t == null) {
            throw new FontFormatException("not a font file");
        }
        return new Font(nameOf(fontFile), t, 1f);
    }

    /** The family name written inside a font file (the "name" table), or the file's name. */
    private static String nameOf(File file) {
        try (java.io.RandomAccessFile f = new java.io.RandomAccessFile(file, "r")) {
            f.seek(4);
            int tables = f.readUnsignedShort();
            for (int i = 0; i < tables; i++) {
                f.seek(12 + 16L * i);
                byte[] tag = new byte[4];
                f.readFully(tag);
                f.readInt();
                long offset = f.readInt() & 0xffffffffL;
                if (!"name".equals(new String(tag, java.nio.charset.StandardCharsets.US_ASCII))) {
                    continue;
                }
                f.seek(offset + 2);
                int count = f.readUnsignedShort();
                int strings = f.readUnsignedShort();
                String best = null;
                for (int r = 0; r < count; r++) {
                    f.seek(offset + 6 + 12L * r);
                    int platform = f.readUnsignedShort();
                    f.readUnsignedShort();
                    f.readUnsignedShort();
                    int nameId = f.readUnsignedShort();
                    int length = f.readUnsignedShort();
                    int at = f.readUnsignedShort();
                    if (nameId != 1) {
                        continue;
                    }
                    byte[] bytes = new byte[length];
                    f.seek(offset + strings + at);
                    f.readFully(bytes);
                    String s = platform == 3 || platform == 0
                            ? new String(bytes, java.nio.charset.StandardCharsets.UTF_16BE)
                            : new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1);
                    if (best == null || platform == 3) {
                        best = s;
                    }
                }
                if (best != null) {
                    return best;
                }
            }
        } catch (IOException ignored) {
            // The file name is used instead.
        }
        String n = file.getName();
        return n.contains(".") ? n.substring(0, n.lastIndexOf('.')) : n;
    }

    /** Makes a font file's family known by name, as GraphicsEnvironment.registerFont does. */
    static boolean register(Font font) {
        FAMILIES.put(font.family.toLowerCase(Locale.ROOT), font.base);
        return true;
    }

    public static Font decode(String str) {
        if (str == null) {
            return new Font(DIALOG, PLAIN, 12);
        }
        String[] parts = str.split("[- ]");
        String name = parts[0];
        int style = PLAIN;
        int size = 12;
        for (int i = 1; i < parts.length; i++) {
            String p = parts[i].toLowerCase(Locale.ROOT);
            if (p.equals("bold")) {
                style |= BOLD;
            } else if (p.equals("italic")) {
                style |= ITALIC;
            } else if (p.equals("bolditalic")) {
                style = BOLD | ITALIC;
            } else {
                try {
                    size = Integer.parseInt(p);
                } catch (NumberFormatException ignored) {
                    name = name + " " + parts[i];
                }
            }
        }
        return new Font(name, style, size);
    }

    public static Font getFont(String nm) {
        return null;
    }

    public static Font getFont(Map<? extends Attribute, ?> attributes) {
        Object f = attributes.get(TextAttribute.FONT);
        return f instanceof Font font ? font : new Font(attributes);
    }

    @Override
    public int hashCode() {
        return name.hashCode() ^ style ^ Float.floatToIntBits(pointSize) ^ Float.floatToIntBits(tracking);
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == this) {
            return true;
        }
        if (!(obj instanceof Font f)) {
            return false;
        }
        return f.pointSize == pointSize && f.style == style && f.name.equals(name) && f.base == base
                && f.tracking == tracking;
    }

    @Override
    public String toString() {
        String strStyle = isBold() ? (isItalic() ? "bolditalic" : "bold") : (isItalic() ? "italic" : "plain");
        return getClass().getName() + "[family=" + getFamily() + ",name=" + name + ",style=" + strStyle + ",size="
                + size + "]";
    }
}
