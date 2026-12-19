package sound;

/** Stands in for javax.sound.sampled.FloatControl on Android: the loudness, in decibels as in Java. */
public abstract class FloatControl extends Control {
    private final float minimum;
    private final float maximum;
    private float value;

    protected FloatControl(Type type, float minimum, float maximum, float initialValue) {
        super(type);
        this.minimum = minimum;
        this.maximum = maximum;
        this.value = initialValue;
    }

    public void setValue(float newValue) {
        if (newValue > maximum) {
            throw new IllegalArgumentException("Requested value " + newValue + " larger than maximum value "
                    + maximum);
        }
        if (newValue < minimum) {
            throw new IllegalArgumentException("Requested value " + newValue + " smaller than minimum value "
                    + minimum);
        }
        value = newValue;
        changed(newValue);
    }

    /** Puts the new value into effect. */
    protected abstract void changed(float newValue);

    public float getValue() {
        return value;
    }

    public float getMaximum() {
        return maximum;
    }

    public float getMinimum() {
        return minimum;
    }

    /** Stands in for javax.sound.sampled.FloatControl.Type on Android. */
    public static class Type extends Control.Type {
        public static final Type MASTER_GAIN = new Type("Master Gain");
        public static final Type VOLUME = new Type("Volume");
        public static final Type PAN = new Type("Pan");

        protected Type(String name) {
            super(name);
        }
    }

    /** A gain control for an Android track. */
    static final class Gain extends FloatControl {
        private volatile android.media.AudioTrack track;

        Gain() {
            super(Type.MASTER_GAIN, -80f, 6.0206f, 0f);
        }

        void attach(android.media.AudioTrack track) {
            this.track = track;
            changed(getValue());
        }

        @Override
        protected void changed(float decibels) {
            android.media.AudioTrack t = track;
            if (t != null) {
                float linear = decibels <= -80f ? 0f : (float) Math.min(1.0, Math.pow(10.0, decibels / 20.0));
                try {
                    t.setVolume(linear);
                } catch (IllegalStateException ignored) {
                    // A track already let go.
                }
            }
        }
    }
}
