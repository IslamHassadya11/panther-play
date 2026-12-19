package awt.datatransfer;

/** Stands in for java.awt.datatransfer.ClipboardOwner on Android. */
public interface ClipboardOwner {
    void lostOwnership(Clipboard clipboard, Transferable contents);
}
