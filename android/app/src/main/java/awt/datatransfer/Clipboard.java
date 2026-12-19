package awt.datatransfer;

/** Stands in for java.awt.datatransfer.Clipboard on Android: the phone's clipboard, for text. */
public class Clipboard {
    private final String name;

    public Clipboard(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public synchronized void setContents(Transferable contents, ClipboardOwner owner) {
        try {
            Object text = contents.getTransferData(DataFlavor.stringFlavor);
            if (awt.Display.host() != null && text != null) {
                awt.Display.host().setClipboard(text.toString());
            }
        } catch (UnsupportedFlavorException | java.io.IOException ignored) {
            // Only text goes on the phone's clipboard.
        }
    }

    public synchronized Transferable getContents(Object requestor) {
        String text = awt.Display.host() == null ? null : awt.Display.host().getClipboard();
        return text == null ? null : new StringSelection(text);
    }

    public Object getData(DataFlavor flavor) throws UnsupportedFlavorException, java.io.IOException {
        Transferable t = getContents(null);
        if (t == null) {
            throw new UnsupportedFlavorException(flavor);
        }
        return t.getTransferData(flavor);
    }

    public boolean isDataFlavorAvailable(DataFlavor flavor) {
        return flavor == DataFlavor.stringFlavor && getContents(null) != null;
    }
}
