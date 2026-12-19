package awt.datatransfer;

/** Stands in for java.awt.datatransfer.StringSelection on Android. */
public class StringSelection implements Transferable, ClipboardOwner {
    private final String data;

    public StringSelection(String data) {
        this.data = data;
    }

    public String text() {
        return data;
    }

    @Override
    public DataFlavor[] getTransferDataFlavors() {
        return new DataFlavor[]{DataFlavor.stringFlavor};
    }

    @Override
    public boolean isDataFlavorSupported(DataFlavor flavor) {
        return flavor == DataFlavor.stringFlavor;
    }

    @Override
    public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
        if (flavor != DataFlavor.stringFlavor) {
            throw new UnsupportedFlavorException(flavor);
        }
        return data;
    }

    @Override
    public void lostOwnership(Clipboard clipboard, Transferable contents) {
    }
}
