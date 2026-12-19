package swing;

import swing.event.ChangeListener;

/** Stands in for javax.swing.SpinnerModel on Android. */
public interface SpinnerModel {
    Object getValue();

    void setValue(Object value);

    Object getNextValue();

    Object getPreviousValue();

    void addChangeListener(ChangeListener l);

    void removeChangeListener(ChangeListener l);
}
