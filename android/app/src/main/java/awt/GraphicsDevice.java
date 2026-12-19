package awt;

/** Stands in for java.awt.GraphicsDevice on Android. */
public class GraphicsDevice {
    public static final int TYPE_RASTER_SCREEN = 0;
    private final GraphicsConfiguration config = new GraphicsConfiguration(this);

    protected GraphicsDevice() {
    }

    public int getType() {
        return TYPE_RASTER_SCREEN;
    }

    public String getIDstring() {
        return "phone";
    }

    public GraphicsConfiguration[] getConfigurations() {
        return new GraphicsConfiguration[]{config};
    }

    public GraphicsConfiguration getDefaultConfiguration() {
        return config;
    }

    public boolean isFullScreenSupported() {
        return true;
    }

    public void setFullScreenWindow(Window w) {
        if (w != null) {
            w.setBounds(config.getBounds());
        }
    }

    public Window getFullScreenWindow() {
        return null;
    }

    public int getAvailableAcceleratedMemory() {
        return -1;
    }
}
