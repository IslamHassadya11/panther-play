package awt;

import java.util.ArrayList;
import java.util.List;

/** Stands in for java.awt.CardLayout on Android: one child shown at a time. */
public class CardLayout implements LayoutManager2, java.io.Serializable {
    private record Card(String name, Component comp) {
    }

    private final List<Card> cards = new ArrayList<>();
    private int currentCard;
    int hgap;
    int vgap;

    public CardLayout() {
        this(0, 0);
    }

    public CardLayout(int hgap, int vgap) {
        this.hgap = hgap;
        this.vgap = vgap;
    }

    public int getHgap() {
        return hgap;
    }

    public void setHgap(int hgap) {
        this.hgap = hgap;
    }

    public int getVgap() {
        return vgap;
    }

    public void setVgap(int vgap) {
        this.vgap = vgap;
    }

    @Override
    public void addLayoutComponent(Component comp, Object constraints) {
        if (constraints == null) {
            constraints = "";
        }
        if (constraints instanceof String name) {
            addLayoutComponent(name, comp);
        } else {
            throw new IllegalArgumentException("cannot add to layout: constraint must be a string");
        }
    }

    @Override
    public void addLayoutComponent(String name, Component comp) {
        if (!cards.isEmpty()) {
            comp.setVisible(false);
        }
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).name.equals(name)) {
                cards.set(i, new Card(name, comp));
                return;
            }
        }
        cards.add(new Card(name, comp));
    }

    @Override
    public void removeLayoutComponent(Component comp) {
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).comp == comp) {
                if (comp.isVisible() && (comp.getParent() != null)) {
                    next(comp.getParent());
                }
                cards.remove(i);
                if (currentCard > i) {
                    currentCard--;
                }
                break;
            }
        }
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        return size(parent, true);
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        return size(parent, false);
    }

    private Dimension size(Container parent, boolean preferred) {
        Insets insets = parent.getInsets();
        int w = 0;
        int h = 0;
        for (Component comp : parent.getComponents()) {
            Dimension d = preferred ? comp.getPreferredSize() : comp.getMinimumSize();
            w = Math.max(w, d.width);
            h = Math.max(h, d.height);
        }
        return new Dimension(insets.left + insets.right + w + hgap * 2, insets.top + insets.bottom + h + vgap * 2);
    }

    @Override
    public Dimension maximumLayoutSize(Container target) {
        return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    @Override
    public float getLayoutAlignmentX(Container parent) {
        return 0.5f;
    }

    @Override
    public float getLayoutAlignmentY(Container parent) {
        return 0.5f;
    }

    @Override
    public void invalidateLayout(Container target) {
    }

    @Override
    public void layoutContainer(Container parent) {
        Insets insets = parent.getInsets();
        boolean currentFound = false;
        for (Component comp : parent.getComponents()) {
            comp.setBounds(hgap + insets.left, vgap + insets.top, parent.width - (hgap * 2 + insets.left + insets.right),
                    parent.height - (vgap * 2 + insets.top + insets.bottom));
            if (comp.isVisible()) {
                currentFound = true;
            }
        }
        if (!currentFound && parent.getComponentCount() > 0) {
            parent.getComponent(0).setVisible(true);
        }
    }

    private void showAt(Container parent, int index) {
        if (index < 0 || index >= parent.getComponentCount()) {
            return;
        }
        for (Component comp : parent.getComponents()) {
            if (comp.isVisible()) {
                comp.setVisible(false);
                break;
            }
        }
        Component target = parent.getComponent(index);
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).comp == target) {
                currentCard = i;
            }
        }
        target.setVisible(true);
        parent.validate();
    }

    public void first(Container parent) {
        showAt(parent, 0);
    }

    public void next(Container parent) {
        int n = parent.getComponentCount();
        for (int i = 0; i < n; i++) {
            if (parent.getComponent(i).isVisible()) {
                showAt(parent, (i + 1) % n);
                return;
            }
        }
        first(parent);
    }

    public void previous(Container parent) {
        int n = parent.getComponentCount();
        for (int i = 0; i < n; i++) {
            if (parent.getComponent(i).isVisible()) {
                showAt(parent, i > 0 ? i - 1 : n - 1);
                return;
            }
        }
        last(parent);
    }

    public void last(Container parent) {
        showAt(parent, parent.getComponentCount() - 1);
    }

    public void show(Container parent, String name) {
        for (Card card : cards) {
            if (card.name.equals(name) && card.comp.getParent() == parent) {
                Component next = card.comp;
                if (!next.isVisible()) {
                    for (Component comp : parent.getComponents()) {
                        if (comp.isVisible()) {
                            comp.setVisible(false);
                            break;
                        }
                    }
                    next.setVisible(true);
                    currentCard = cards.indexOf(card);
                    parent.validate();
                }
                return;
            }
        }
    }
}
