package sound;

/** Stands in for javax.sound.sampled.Control on Android. */
public abstract class Control {
    private final Type type;

    protected Control(Type type) {
        this.type = type;
    }

    public Type getType() {
        return type;
    }

    /** Stands in for javax.sound.sampled.Control.Type on Android. */
    public static class Type {
        private final String name;

        protected Type(String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }
}
