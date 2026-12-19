package awt;

import awt.geom.AffineTransform;

/** Stands in for java.awt.MultipleGradientPaint on Android. */
public abstract class MultipleGradientPaint implements Paint {
    public enum CycleMethod { NO_CYCLE, REFLECT, REPEAT }

    public enum ColorSpaceType { SRGB, LINEAR_RGB }

    final float[] fractions;
    final Color[] colors;
    final CycleMethod cycleMethod;
    final AffineTransform gradientTransform;

    MultipleGradientPaint(float[] fractions, Color[] colors, CycleMethod cycleMethod, AffineTransform gradientTransform) {
        if (fractions == null || colors == null) {
            throw new NullPointerException("Fractions and colors cannot be null");
        }
        if (fractions.length != colors.length) {
            throw new IllegalArgumentException("Colors and fractions must have equal size");
        }
        if (colors.length < 2) {
            throw new IllegalArgumentException("User must specify at least 2 colors");
        }
        float previous = -1;
        for (float f : fractions) {
            if (f < 0 || f > 1) {
                throw new IllegalArgumentException("Fraction values must be in the range 0 to 1: " + f);
            }
            if (f <= previous) {
                throw new IllegalArgumentException("Keyframe fractions must be increasing: " + f);
            }
            previous = f;
        }
        this.fractions = fractions.clone();
        this.colors = colors.clone();
        this.cycleMethod = cycleMethod;
        this.gradientTransform = gradientTransform == null ? new AffineTransform() : new AffineTransform(gradientTransform);
    }

    public final float[] getFractions() {
        return fractions.clone();
    }

    public final Color[] getColors() {
        return colors.clone();
    }

    public final CycleMethod getCycleMethod() {
        return cycleMethod;
    }

    public final AffineTransform getTransform() {
        return new AffineTransform(gradientTransform);
    }

    @Override
    public int getTransparency() {
        for (Color c : colors) {
            if (c.getAlpha() != 0xff) {
                return TRANSLUCENT;
            }
        }
        return OPAQUE;
    }
}
