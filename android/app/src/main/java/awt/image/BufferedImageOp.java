package awt.image;

/** Stands in for java.awt.image.BufferedImageOp on Android. */
public interface BufferedImageOp {
    BufferedImage filter(BufferedImage src, BufferedImage dest);
}
