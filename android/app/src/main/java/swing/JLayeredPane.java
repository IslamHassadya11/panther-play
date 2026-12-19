package swing;

import awt.Component;
import awt.Graphics;

/** Stands in for javax.swing.JLayeredPane on Android: children kept in layers, a higher layer drawn on top. */
public class JLayeredPane extends JComponent {
    public static final Integer DEFAULT_LAYER = 0;
    public static final Integer PALETTE_LAYER = 100;
    public static final Integer MODAL_LAYER = 200;
    public static final Integer POPUP_LAYER = 300;
    public static final Integer DRAG_LAYER = 400;
    public static final Integer FRAME_CONTENT_LAYER = -30000;
    public static final String LAYER_PROPERTY = "layeredContainerLayer";

    public JLayeredPane() {
        setLayout(null);
    }

    public static void putLayer(JComponent c, int layer) {
        c.putClientProperty(LAYER_PROPERTY, layer);
    }

    public static int getLayer(JComponent c) {
        Object v = c.getClientProperty(LAYER_PROPERTY);
        return v instanceof Integer i ? i : DEFAULT_LAYER;
    }

    private static final java.util.WeakHashMap<Component, Integer> LAYERS = new java.util.WeakHashMap<>();

    public int getLayer(Component c) {
        if (c instanceof JComponent jc) {
            return getLayer(jc);
        }
        Integer v = LAYERS.get(c);
        return v == null ? DEFAULT_LAYER : v;
    }

    private void putLayerOf(Component c, int layer) {
        if (c instanceof JComponent jc) {
            putLayer(jc, layer);
        } else {
            LAYERS.put(c, layer);
        }
    }

    @Override
    protected void addImpl(Component comp, Object constraints, int index) {
        int layer;
        if (constraints instanceof Integer i) {
            layer = i;
            putLayerOf(comp, layer);
        } else {
            layer = getLayer(comp);
        }
        int pos = insertIndexForLayer(layer, index);
        super.addImpl(comp, constraints instanceof Integer ? null : constraints, pos);
        comp.validate();
        comp.repaint();
    }

    public void setLayer(Component c, int layer) {
        setLayer(c, layer, -1);
    }

    public void setLayer(Component c, int layer, int position) {
        putLayerOf(c, layer);
        if (c.getParent() == this) {
            remove(c);
            add(c, (Integer) layer, position);
        }
    }

    public int getPosition(Component c) {
        int layer = getLayer(c);
        int pos = 0;
        for (Component child : getComponents()) {
            if (child == c) {
                return pos;
            }
            if (getLayer(child) == layer) {
                pos++;
            }
        }
        return -1;
    }

    public void setPosition(Component c, int position) {
        setLayer(c, getLayer(c), position);
    }

    public void moveToFront(Component c) {
        setPosition(c, 0);
    }

    public void moveToBack(Component c) {
        setPosition(c, -1);
    }

    public int highestLayer() {
        return getComponentCount() > 0 ? getLayer(getComponent(0)) : 0;
    }

    public int lowestLayer() {
        int count = getComponentCount();
        return count > 0 ? getLayer(getComponent(count - 1)) : 0;
    }

    public int getComponentCountInLayer(int layer) {
        int n = 0;
        for (Component c : getComponents()) {
            if (getLayer(c) == layer) {
                n++;
            }
        }
        return n;
    }

    public Component[] getComponentsInLayer(int layer) {
        java.util.List<Component> out = new java.util.ArrayList<>();
        for (Component c : getComponents()) {
            if (getLayer(c) == layer) {
                out.add(c);
            }
        }
        return out.toArray(new Component[0]);
    }

    protected int insertIndexForLayer(int layer, int position) {
        int layerStart = -1;
        int layerEnd = -1;
        int count = getComponentCount();
        for (int i = 0; i < count; i++) {
            int layerValue = getLayer(getComponent(i));
            if (layerStart == -1 && layerValue == layer) {
                layerStart = i;
            }
            if (layerValue < layer) {
                if (i == 0) {
                    layerStart = 0;
                    layerEnd = 0;
                } else {
                    layerEnd = i;
                }
                break;
            }
        }
        if (layerStart == -1 && layerEnd == -1) {
            return count;
        }
        if (layerStart != -1 && layerEnd == -1) {
            layerEnd = count;
        }
        if (layerEnd != -1 && layerStart == -1) {
            layerStart = layerEnd;
        }
        if (position == -1) {
            return layerEnd;
        }
        if (position > -1 && layerStart + position <= layerEnd) {
            return layerStart + position;
        }
        return layerEnd;
    }

    @Override
    public boolean isOptimizedDrawingEnabled() {
        return false;
    }

    @Override
    public void paint(Graphics g) {
        if (isOpaque()) {
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
        }
        super.paint(g);
    }

    public static JLayeredPane getLayeredPaneAbove(Component c) {
        for (awt.Container p = c == null ? null : c.getParent(); p != null; p = p.getParent()) {
            if (p instanceof JLayeredPane lp) {
                return lp;
            }
        }
        return null;
    }
}
