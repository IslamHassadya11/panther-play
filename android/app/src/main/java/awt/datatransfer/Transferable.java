package awt.datatransfer;

/** Stands in for java.awt.datatransfer.Transferable on Android (text only). */
public interface Transferable {
    DataFlavor[] getTransferDataFlavors();

    boolean isDataFlavorSupported(DataFlavor flavor);

    Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException, java.io.IOException;
}
