package swing;

import awt.Dimension;
import awt.Rectangle;

/** Stands in for javax.swing.Scrollable on Android. */
public interface Scrollable {
    Dimension getPreferredScrollableViewportSize();

    int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction);

    int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction);

    boolean getScrollableTracksViewportWidth();

    boolean getScrollableTracksViewportHeight();
}
