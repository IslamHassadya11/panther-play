package sound;

/** Stands in for javax.sound.sampled.LineUnavailableException on Android. */
public class LineUnavailableException extends Exception {
    public LineUnavailableException() {
    }

    public LineUnavailableException(String message) {
        super(message);
    }
}
