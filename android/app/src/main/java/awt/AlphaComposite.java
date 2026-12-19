package awt;

/** Stands in for java.awt.AlphaComposite on Android. */
public final class AlphaComposite implements Composite {
    public static final int CLEAR = 1;
    public static final int SRC = 2;
    public static final int DST = 9;
    public static final int SRC_OVER = 3;
    public static final int DST_OVER = 4;
    public static final int SRC_IN = 5;
    public static final int DST_IN = 6;
    public static final int SRC_OUT = 7;
    public static final int DST_OUT = 8;
    public static final int SRC_ATOP = 10;
    public static final int DST_ATOP = 11;
    public static final int XOR = 12;

    public static final AlphaComposite Clear = new AlphaComposite(CLEAR, 1f);
    public static final AlphaComposite Src = new AlphaComposite(SRC, 1f);
    public static final AlphaComposite Dst = new AlphaComposite(DST, 1f);
    public static final AlphaComposite SrcOver = new AlphaComposite(SRC_OVER, 1f);
    public static final AlphaComposite DstOver = new AlphaComposite(DST_OVER, 1f);
    public static final AlphaComposite SrcIn = new AlphaComposite(SRC_IN, 1f);
    public static final AlphaComposite DstIn = new AlphaComposite(DST_IN, 1f);
    public static final AlphaComposite SrcOut = new AlphaComposite(SRC_OUT, 1f);
    public static final AlphaComposite DstOut = new AlphaComposite(DST_OUT, 1f);
    public static final AlphaComposite SrcAtop = new AlphaComposite(SRC_ATOP, 1f);
    public static final AlphaComposite DstAtop = new AlphaComposite(DST_ATOP, 1f);
    public static final AlphaComposite Xor = new AlphaComposite(XOR, 1f);

    private final int rule;
    private final float extraAlpha;

    private AlphaComposite(int rule, float alpha) {
        if (rule < CLEAR || rule > XOR) {
            throw new IllegalArgumentException("unknown composite rule");
        }
        if (alpha < 0.0f || alpha > 1.0f) {
            throw new IllegalArgumentException("alpha value out of range");
        }
        this.rule = rule;
        this.extraAlpha = alpha;
    }

    public static AlphaComposite getInstance(int rule) {
        return getInstance(rule, 1f);
    }

    public static AlphaComposite getInstance(int rule, float alpha) {
        return new AlphaComposite(rule, alpha);
    }

    public float getAlpha() {
        return extraAlpha;
    }

    public int getRule() {
        return rule;
    }

    public AlphaComposite derive(int rule) {
        return this.rule == rule ? this : getInstance(rule, extraAlpha);
    }

    public AlphaComposite derive(float alpha) {
        return extraAlpha == alpha ? this : getInstance(rule, alpha);
    }

    /** The Android blend mode of the rule, or {@code null} for the usual "source over". */
    public android.graphics.BlendMode blendMode() {
        return switch (rule) {
            case CLEAR -> android.graphics.BlendMode.CLEAR;
            case SRC -> android.graphics.BlendMode.SRC;
            case DST -> android.graphics.BlendMode.DST;
            case DST_OVER -> android.graphics.BlendMode.DST_OVER;
            case SRC_IN -> android.graphics.BlendMode.SRC_IN;
            case DST_IN -> android.graphics.BlendMode.DST_IN;
            case SRC_OUT -> android.graphics.BlendMode.SRC_OUT;
            case DST_OUT -> android.graphics.BlendMode.DST_OUT;
            case SRC_ATOP -> android.graphics.BlendMode.SRC_ATOP;
            case DST_ATOP -> android.graphics.BlendMode.DST_ATOP;
            case XOR -> android.graphics.BlendMode.XOR;
            default -> null;
        };
    }

    @Override
    public int hashCode() {
        return Float.floatToIntBits(extraAlpha) * 31 + rule;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof AlphaComposite ac && rule == ac.rule && extraAlpha == ac.extraAlpha;
    }
}
