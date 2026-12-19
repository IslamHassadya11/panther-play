package sound;

/** Stands in for javax.sound.sampled.DataLine on Android. */
public interface DataLine extends Line {
    void drain();

    void flush();

    void start();

    void stop();

    boolean isRunning();

    boolean isActive();

    AudioFormat getFormat();

    int getBufferSize();

    int available();

    int getFramePosition();

    long getLongFramePosition();

    long getMicrosecondPosition();

    /** Stands in for javax.sound.sampled.DataLine.Info on Android. */
    class Info extends Line.Info {
        private final AudioFormat format;

        public Info(Class<?> lineClass, AudioFormat format) {
            super(lineClass);
            this.format = format;
        }

        public AudioFormat[] getFormats() {
            return format == null ? new AudioFormat[0] : new AudioFormat[]{format};
        }
    }
}
