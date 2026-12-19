package sound;

/** Stands in for javax.sound.sampled.LineListener on Android. */
@FunctionalInterface
public interface LineListener extends java.util.EventListener {
    void update(LineEvent event);
}
