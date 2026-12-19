package awt.datatransfer;

/** Stands in for java.awt.datatransfer.DataFlavor on Android (text only). */
public class DataFlavor {
    public static final DataFlavor stringFlavor = new DataFlavor("text/plain");
    private final String mime;

    public DataFlavor(String mime) {
        this.mime = mime;
    }

    public String getMimeType() {
        return mime;
    }
}
