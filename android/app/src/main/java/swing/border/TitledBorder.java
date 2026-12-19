package swing.border;

/** Stands in for javax.swing.border.TitledBorder on Android (keeps the title; draws the inner border). */
public class TitledBorder extends CompoundBorder {
    private String title;

    public TitledBorder(String title) {
        this(null, title);
    }

    public TitledBorder(Border border, String title) {
        super(border, null);
        this.title = title;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }
}
