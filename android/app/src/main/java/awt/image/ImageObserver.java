package awt.image;

/** Stands in for java.awt.image.ImageObserver on Android. */
public interface ImageObserver {
    int WIDTH = 1;
    int HEIGHT = 2;
    int PROPERTIES = 4;
    int SOMEBITS = 8;
    int FRAMEBITS = 16;
    int ALLBITS = 32;
    int ERROR = 64;
    int ABORT = 128;

    boolean imageUpdate(awt.Image img, int infoflags, int x, int y, int width, int height);
}
