package swing;

/** Stands in for javax.swing.TransferHandler on Android (no drag and drop between apps). */
public class TransferHandler implements java.io.Serializable {
    public static final int NONE = 0;
    public static final int COPY = 1;
    public static final int MOVE = 2;
    public static final int COPY_OR_MOVE = 3;

    public TransferHandler() {
    }

    public TransferHandler(String property) {
    }
}
