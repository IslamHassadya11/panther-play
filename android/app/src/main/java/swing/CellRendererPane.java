package swing;

import awt.Component;
import awt.Container;
import awt.Graphics;
import awt.Rectangle;

/** Stands in for javax.swing.CellRendererPane on Android: draws a renderer component at a place. */
public class CellRendererPane extends Container {
    public CellRendererPane() {
        super();
        setLayout(null);
        setVisible(false);
    }

    @Override
    public void invalidate() {
    }

    @Override
    public void paint(Graphics g) {
    }

    @Override
    public void update(Graphics g) {
    }

    @Override
    protected void addImpl(Component x, Object constraints, int index) {
        if (x.getParent() == this) {
            return;
        }
        super.addImpl(x, constraints, index);
    }

    public void paintComponent(Graphics g, Component c, Container p, int x, int y, int w, int h,
                               boolean shouldValidate) {
        if (c == null) {
            if (p != null) {
                awt.Color oldColor = g.getColor();
                g.setColor(p.getBackground());
                g.fillRect(x, y, w, h);
                g.setColor(oldColor);
            }
            return;
        }
        if (c.getParent() != this) {
            this.add(c);
        }
        c.setBounds(x, y, w, h);
        if (shouldValidate) {
            c.validate();
        }
        Graphics cg = g.create(x, y, w, h);
        try {
            c.paint(cg);
        } finally {
            cg.dispose();
        }
        c.setBounds(-w, -h, 0, 0);
    }

    public void paintComponent(Graphics g, Component c, Container p, int x, int y, int w, int h) {
        paintComponent(g, c, p, x, y, w, h, false);
    }

    public void paintComponent(Graphics g, Component c, Container p, Rectangle r) {
        paintComponent(g, c, p, r.x, r.y, r.width, r.height);
    }
}
