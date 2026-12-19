package awt;

/** Stands in for java.awt.Transparency on Android. */
public interface Transparency {
    int OPAQUE = 1;
    int BITMASK = 2;
    int TRANSLUCENT = 3;

    int getTransparency();
}
