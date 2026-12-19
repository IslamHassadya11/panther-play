package awt;

import awt.geom.AffineTransform;

/** Stands in for java.awt.GraphicsConfiguration on Android: the screen of the phone, in pixels of the game. */
public class GraphicsConfiguration {
    private final GraphicsDevice device;

    protected GraphicsConfiguration(GraphicsDevice device) {
        this.device = device;
    }

    public GraphicsDevice getDevice() {
        return device;
    }

    public Rectangle getBounds() {
        Dimension d = Display.screenSize();
        return new Rectangle(0, 0, d.width, d.height);
    }

    public AffineTransform getDefaultTransform() {
        return new AffineTransform();
    }

    public AffineTransform getNormalizingTransform() {
        return new AffineTransform();
    }

    public awt.image.BufferedImage createCompatibleImage(int width, int height) {
        return new awt.image.BufferedImage(width, height, awt.image.BufferedImage.TYPE_INT_RGB);
    }

    public awt.image.BufferedImage createCompatibleImage(int width, int height, int transparency) {
        return new awt.image.BufferedImage(width, height, transparency == Transparency.OPAQUE
                ? awt.image.BufferedImage.TYPE_INT_RGB : awt.image.BufferedImage.TYPE_INT_ARGB);
    }

    public boolean isTranslucencyCapable() {
        return true;
    }
}
