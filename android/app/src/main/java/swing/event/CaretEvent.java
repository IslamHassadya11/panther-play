package swing.event;

/** Stands in for javax.swing.event.CaretEvent on Android. */
public abstract class CaretEvent extends java.util.EventObject {
    public CaretEvent(Object source) {
        super(source);
    }

    public abstract int getDot();

    public abstract int getMark();
}
