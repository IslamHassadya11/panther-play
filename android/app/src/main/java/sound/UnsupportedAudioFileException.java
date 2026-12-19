package sound;

/** Stands in for javax.sound.sampled.UnsupportedAudioFileException on Android. */
public class UnsupportedAudioFileException extends Exception {
    public UnsupportedAudioFileException(String message) {
        super(message);
    }
}
