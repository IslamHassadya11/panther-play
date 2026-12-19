package sound;

/** Stands in for javax.sound.sampled.Line on Android. */
public interface Line extends AutoCloseable {
    void open() throws LineUnavailableException;

    @Override
    void close();

    boolean isOpen();

    Control[] getControls();

    boolean isControlSupported(Control.Type control);

    Control getControl(Control.Type control);

    void addLineListener(LineListener listener);

    void removeLineListener(LineListener listener);

    /** Stands in for javax.sound.sampled.Line.Info on Android. */
    class Info {
        private final Class<?> lineClass;

        public Info(Class<?> lineClass) {
            this.lineClass = lineClass;
        }

        public Class<?> getLineClass() {
            return lineClass;
        }
    }
}
