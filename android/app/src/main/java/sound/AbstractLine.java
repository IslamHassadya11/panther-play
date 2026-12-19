package sound;

import java.util.concurrent.CopyOnWriteArrayList;

/** What clips and lines share: being open, the loudness control and the listeners. */
abstract class AbstractLine implements DataLine {
    protected final FloatControl.Gain gain = new FloatControl.Gain();
    private final CopyOnWriteArrayList<LineListener> listeners = new CopyOnWriteArrayList<>();
    protected volatile boolean open;
    protected AudioFormat format;

    @Override
    public boolean isOpen() {
        return open;
    }

    @Override
    public Control[] getControls() {
        return new Control[]{gain};
    }

    @Override
    public boolean isControlSupported(Control.Type control) {
        return control == FloatControl.Type.MASTER_GAIN;
    }

    @Override
    public Control getControl(Control.Type control) {
        if (control == FloatControl.Type.MASTER_GAIN) {
            return gain;
        }
        throw new IllegalArgumentException("Unsupported control type: " + control);
    }

    @Override
    public void addLineListener(LineListener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    @Override
    public void removeLineListener(LineListener listener) {
        listeners.remove(listener);
    }

    protected void fire(LineEvent.Type type) {
        LineEvent e = new LineEvent(this, type, getLongFramePosition());
        for (LineListener l : listeners) {
            l.update(e);
        }
    }

    @Override
    public AudioFormat getFormat() {
        return format;
    }

    @Override
    public long getMicrosecondPosition() {
        return format == null ? 0 : (long) (getLongFramePosition() * 1_000_000.0 / format.getFrameRate());
    }

    @Override
    public int getFramePosition() {
        return (int) getLongFramePosition();
    }

    @Override
    public void open() throws LineUnavailableException {
        throw new IllegalArgumentException("a format is needed");
    }
}
