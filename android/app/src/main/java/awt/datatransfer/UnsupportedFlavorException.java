package awt.datatransfer;

/** Stands in for java.awt.datatransfer.UnsupportedFlavorException on Android. */
public class UnsupportedFlavorException extends Exception {
    public UnsupportedFlavorException(DataFlavor flavor) {
        super(flavor == null ? "null" : flavor.getMimeType());
    }
}
