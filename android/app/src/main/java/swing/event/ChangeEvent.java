package swing.event;

/** Stands in for javax.swing.event.ChangeEvent on Android. */
public class ChangeEvent extends java.util.EventObject {
    public ChangeEvent(Object source) {
        super(source);
    }
}
