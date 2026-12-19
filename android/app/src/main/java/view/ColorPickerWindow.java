package view;

import swing.*;
import awt.*;
import awt.event.KeyEvent;
import awt.event.MouseAdapter;
import awt.event.MouseEvent;
import awt.geom.Ellipse2D;
import awt.geom.RoundRectangle2D;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * PICK ANY COLOR in the look of the game, for a custom player color: the ribbon, a field of every shade of the
 * chosen color, the rainbow bar with the neon knob, the panther in the chosen color with its color code, and OK and
 * CANCEL as comic keys.
 */
final class ColorPickerWindow extends JDialog {

    private float hue;
    private float saturation;
    private float brightness;
    private Color chosen;
    private final ShadeField field = new ShadeField();
    private final RainbowBar bar = new RainbowBar();
    private final Preview preview = new Preview();

    private ColorPickerWindow(Window owner, Color start) {
        super(owner, Assets.Texts.get("color.pickAny"), ModalityType.APPLICATION_MODAL);
        setUndecorated(true);
        float[] hsb = Color.RGBtoHSB(start.getRed(), start.getGreen(), start.getBlue(), null);
        hue = hsb[0];
        saturation = hsb[1];
        brightness = hsb[2];
        JPanel card = new JPanel(new BorderLayout(0, 14)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                RoundRectangle2D box = new RoundRectangle2D.Double(2, 2, getWidth() - 9, getHeight() - 9, 26, 26);
                g2.setColor(Theme.Comic.inkColor());
                g2.fill(new RoundRectangle2D.Double(7, 7, getWidth() - 9, getHeight() - 9, 26, 26));
                g2.setColor(Keys.dark() ? new Color(0x1E1A3A) : Color.WHITE);
                g2.fill(box);
                g2.setStroke(new BasicStroke(3f));
                g2.setColor(Theme.Comic.inkColor());
                g2.draw(box);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(18, 22, 24, 26));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        top.setOpaque(false);
        top.add(new Decor.Ribbon(Assets.Texts.get("color.pickAny").toUpperCase(java.util.Locale.ROOT), 26f));
        card.add(top, BorderLayout.NORTH);
        JPanel middle = new JPanel(new BorderLayout(16, 12));
        middle.setOpaque(false);
        middle.add(field, BorderLayout.CENTER);
        middle.add(preview, BorderLayout.LINE_END);
        middle.add(bar, BorderLayout.SOUTH);
        card.add(middle, BorderLayout.CENTER);
        JPanel keys = new JPanel(new FlowLayout(FlowLayout.TRAILING, 12, 0));
        keys.setOpaque(false);
        Keys.Push cancel = new Keys.Push(Assets.Texts.get("common.cancel").toUpperCase(java.util.Locale.ROOT),
                Theme.Brand.CYAN, Theme.Brand.BLUE, new Color(0x1C6FC7), 22f);
        cancel.addActionListener(e -> dispose());
        Keys.Push ok = new Keys.Push(Assets.Texts.get("common.ok").toUpperCase(java.util.Locale.ROOT),
                Theme.Brand.PURPLE, Theme.Brand.PINK, new Color(0xB0307A), 22f);
        ok.addActionListener(e -> {
            chosen = Color.getHSBColor(hue, saturation, brightness);
            dispose();
        });
        keys.add(cancel);
        keys.add(ok);
        card.add(keys, BorderLayout.SOUTH);
        setContentPane(card);
        setBackground(new Color(0, 0, 0, 0));
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().setDefaultButton(ok);
        Assets.Texts.applyOrientation(this);
        pack();
        Widgets.ScreenFit.placeOver(this, owner);
    }

    /**
     * Opens PICK ANY COLOR and waits until it is closed.
     *
     * @param parent a component of the screen it opens over
     * @param start  the color it starts with
     * @return the chosen color, or empty if it was cancelled
     */
    static Optional<Color> show(Component parent, Color start) {
        ColorPickerWindow window = new ColorPickerWindow(Widgets.ScreenFit.windowOf(parent), start);
        window.setVisible(true);
        return Optional.ofNullable(window.chosen);
    }

    private void changed() {
        field.repaint();
        bar.repaint();
        preview.repaint();
    }

    /** Lets a drag on a part of the window choose a value. */
    private static void follow(JComponent part, Consumer<Point> at) {
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                at.accept(e.getPoint());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                at.accept(e.getPoint());
            }
        };
        part.addMouseListener(mouse);
        part.addMouseMotionListener(mouse);
        part.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /** Every shade of the chosen color: paler to the left, darker downward, with a ring where the choice is. */
    private final class ShadeField extends JComponent {
        ShadeField() {
            setPreferredSize(new Dimension(300, 200));
            follow(this, p -> {
                saturation = Math.max(0, Math.min(1, (p.x - 4f) / (getWidth() - 8f)));
                brightness = 1 - Math.max(0, Math.min(1, (p.y - 4f) / (getHeight() - 8f)));
                changed();
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            RoundRectangle2D box = new RoundRectangle2D.Double(2, 2, getWidth() - 4, getHeight() - 4, 18, 18);
            Shape clip = g2.getClip();
            g2.clip(box);
            g2.setPaint(new GradientPaint(0, 0, Color.WHITE, getWidth(), 0, Color.getHSBColor(hue, 1, 1)));
            g2.fill(box);
            g2.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 0), 0, getHeight(), Color.BLACK));
            g2.fill(box);
            g2.setClip(clip);
            g2.setStroke(new BasicStroke(2.6f));
            g2.setColor(Theme.Comic.inkColor());
            g2.draw(box);
            double x = 4 + saturation * (getWidth() - 8);
            double y = 4 + (1 - brightness) * (getHeight() - 8);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(3f));
            g2.draw(new Ellipse2D.Double(x - 9, y - 9, 18, 18));
            g2.setColor(Theme.Brand.INK);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new Ellipse2D.Double(x - 11, y - 11, 22, 22));
            g2.dispose();
        }
    }

    /** The rainbow bar of every color, with the round neon knob on the chosen one. */
    private final class RainbowBar extends JComponent {
        RainbowBar() {
            setPreferredSize(new Dimension(300, 34));
            follow(this, p -> {
                hue = Math.max(0, Math.min(0.999f, (p.x - 12f) / (getWidth() - 24f)));
                changed();
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float[] stops = new float[7];
            Color[] colors = new Color[7];
            for (int i = 0; i < 7; i++) {
                stops[i] = i / 6f;
                colors[i] = Color.getHSBColor(i / 6f, 0.85f, 1f);
            }
            RoundRectangle2D track = new RoundRectangle2D.Double(12, getHeight() / 2.0 - 8, getWidth() - 24, 16, 16, 16);
            g2.setPaint(new LinearGradientPaint(12, 0, getWidth() - 12, 0, stops, colors));
            g2.fill(track);
            g2.setColor(Theme.Comic.inkColor());
            g2.setStroke(new BasicStroke(2.4f));
            g2.draw(track);
            double x = 12 + hue * (getWidth() - 24);
            double cy = getHeight() / 2.0;
            Color knob = Color.getHSBColor(hue, 0.85f, 1f);
            for (int ring = 3; ring >= 1; ring--) {
                g2.setColor(Theme.alpha(knob, 0.18 * (4 - ring) / 3));
                g2.fill(new Ellipse2D.Double(x - 11 - ring * 3, cy - 11 - ring * 3, 22 + ring * 6, 22 + ring * 6));
            }
            g2.setColor(Color.WHITE);
            g2.fill(new Ellipse2D.Double(x - 11, cy - 11, 22, 22));
            g2.setColor(knob);
            g2.fill(new Ellipse2D.Double(x - 6, cy - 6, 12, 12));
            g2.setColor(Theme.Comic.inkColor());
            g2.setStroke(new BasicStroke(2.4f));
            g2.draw(new Ellipse2D.Double(x - 11, cy - 11, 22, 22));
            g2.dispose();
        }
    }

    /** The panther in the chosen color, standing on a round plate with the color code under it. */
    private final class Preview extends JComponent {
        Preview() {
            setPreferredSize(new Dimension(150, 200));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color color = Color.getHSBColor(hue, saturation, brightness);
            double cx = getWidth() / 2.0;
            double size = Math.min(getWidth() - 20, getHeight() - 60);
            Theme.Panther.paintAvatar(g2, cx, 10 + size / 2, size, color, 0);
            String code = String.format("#%06X", color.getRGB() & 0xFFFFFF);
            g2.setFont(Theme.Fonts.baseFont(16, true));
            FontMetrics fm = g2.getFontMetrics();
            double w = fm.stringWidth(code) + 26;
            RoundRectangle2D pill = new RoundRectangle2D.Double(cx - w / 2, size + 22, w, fm.getHeight() + 10, 24, 24);
            g2.setColor(color);
            g2.fill(pill);
            g2.setColor(Theme.Comic.inkColor());
            g2.setStroke(new BasicStroke(2.4f));
            g2.draw(pill);
            g2.setColor(brightness > 0.6 && saturation < 0.6 || brightness > 0.85 ? Theme.Brand.INK : Color.WHITE);
            g2.drawString(code, (float) (cx - fm.stringWidth(code) / 2.0), (float) (size + 27 + fm.getAscent()));
            g2.dispose();
        }
    }
}
