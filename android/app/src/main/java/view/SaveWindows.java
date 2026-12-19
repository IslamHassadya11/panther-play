package view;

import model.Game;

import swing.*;
import awt.*;
import awt.event.ActionEvent;
import awt.geom.RoundRectangle2D;
import awt.image.BufferedImage;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * The two windows of a saved game (F11), short and simple, over the dimmed screen:
 * <ul>
 *     <li>LEAVE THE GAME? when Quit Game is pressed: Stay, Save and quit, or Quit without saving;</li>
 *     <li>CONTINUE YOUR GAME? when Continue Game is pressed on the main menu: only the players, the level, when it
 *         was saved and a small picture of the board, with Back and Continue.</li>
 * </ul>
 * The windows only ask; what is chosen is passed back to the controller.
 */
public final class SaveWindows {

    /**
     * What was chosen in the LEAVE THE GAME? window.
     */
    public enum LeaveChoice {
        /** Go on playing. */
        STAY,
        /** Save the game to continue later, then leave it. */
        SAVE_AND_QUIT,
        /** Leave the game without saving it. */
        QUIT_WITHOUT_SAVING
    }

    /** The size of the board picture in the Continue window, on a screen 1600 pixels wide (F11). */
    private static final int BOARD = 132;

    /**
     * Only static helpers; no objects of this class are created.
     */
    private SaveWindows() {
    }

    /**
     * Asks whether to leave the game, and whether to save it first. Esc stays in the game.
     *
     * @param parent a component of the game screen
     * @return what was chosen
     */
    public static LeaveChoice askLeave(Component parent) {
        LeaveChoice[] chosen = {LeaveChoice.STAY};
        JDialog dialog = dialog(parent, Assets.Texts.get("save.leave.title"));
        float s = scale(parent);
        // On a phone held upright the window has the look of the approved phone screens.
        boolean phone = Theme.Phone.upright(parent);
        if (phone) {
            return askLeaveOnPhone(parent, dialog, chosen);
        }
        int side = phone ? 20 : Math.round(88 * s);
        Keys.StripedCard card = new Keys.StripedCard(new GridBagLayout(), true, false, new Insets(Math.round(22 * s),
                side, Math.round(38 * s), side));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        card.add(new Title(Assets.Texts.get("save.leave.title").toUpperCase(Locale.ROOT), phone ? 34 : 64 * s), c);
        JLabel line = new JLabel(phone ? "<html><div style='text-align:center;width:210px'>"
                + Assets.Texts.get("save.leave.line") + "</div></html>" : Assets.Texts.get("save.leave.line"),
                SwingConstants.CENTER);
        line.setFont(Theme.Fonts.baseFont(phone ? 14 : Math.round(22 * s), false));
        line.setForeground(Theme.text());
        c.gridy++;
        c.insets = new Insets(Math.round(4 * s), 0, Math.round(20 * s), 0);
        card.add(line, c);
        Object[][] keys = {
                {LeaveChoice.STAY, "save.leave.stay", Theme.Brand.LIGHT_PURPLE, Theme.Brand.PINK,
                        Theme.Brand.DEEP_PURPLE},
                {LeaveChoice.SAVE_AND_QUIT, "save.leave.save", new Color(0x16A34A), new Color(0x34D399),
                        new Color(0x0F7A35)},
                {LeaveChoice.QUIT_WITHOUT_SAVING, "save.leave.quit", new Color(0xE11D48), new Color(0xFF4D6D),
                        new Color(0xA3102F)}};
        Keys.Push first = null;
        for (Object[] key : keys) {
            LeaveChoice choice = (LeaveChoice) key[0];
            Keys.Push push = new Keys.Push(Assets.Texts.get((String) key[1]).toUpperCase(Locale.ROOT),
                    (Color) key[2], (Color) key[3], (Color) key[4], phone ? 21 : 28 * s);
            push.setPreferredSize(new Dimension(phone ? 286 : Math.round(540 * s), push.getPreferredSize().height));
            push.addActionListener(e -> {
                chosen[0] = choice;
                dialog.dispose();
            });
            c.gridy++;
            c.insets = new Insets(Math.round(6 * s), 0, Math.round(6 * s), 0);
            card.add(push, c);
            if (first == null) {
                first = push;
            }
        }
        show(dialog, parent, card, first, () -> chosen[0] = LeaveChoice.STAY,
                Assets.Texts.get("save.leave.title") + ". " + Assets.Texts.get("save.leave.line"));
        return chosen[0];
    }

    /**
     * Asks whether to continue the saved game. Esc goes back.
     *
     * @param parent  a component of the main menu
     * @param players the names of the players, in turn order
     * @param level   the level of the saved game
     * @param savedAt when it was saved
     * @param board   the saved game, for the small picture of its board
     * @return {@code true} to continue it
     */
    public static boolean askContinue(Component parent, List<String> players, Game.Level level, Instant savedAt,
                                      Game.State board) {
        boolean[] chosen = {false};
        JDialog dialog = dialog(parent, Assets.Texts.get("save.continue.title"));
        float s = scale(parent);
        boolean phone = Theme.Phone.upright(parent);
        if (phone) {
            return askContinueOnPhone(parent, dialog, chosen, players, level, savedAt, board);
        }
        int side = phone ? 18 : Math.round(84 * s);
        Keys.StripedCard card = new Keys.StripedCard(new GridBagLayout(), true, false, new Insets(Math.round(22 * s),
                side, Math.round(36 * s), side));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        card.add(new Title(Assets.Texts.get("save.continue.title").toUpperCase(Locale.ROOT), phone ? 27 : 58 * s), c);

        JPanel about = new JPanel(new GridBagLayout());
        about.setOpaque(false);
        GridBagConstraints a = new GridBagConstraints();
        a.gridx = 0;
        a.gridy = 0;
        a.gridheight = 2;
        a.insets = new Insets(0, 0, 0, Math.round(20 * s));
        about.add(new BoardPicture(board, Math.round(BOARD * s)), a);
        String names = String.join(" " + Assets.Texts.get("save.continue.vs") + " ", players);
        JLabel who = new JLabel(Assets.Texts.directional(names));
        who.setFont(Theme.Fonts.baseFont(phone ? 15 : Math.round(25 * s), true));
        who.setForeground(Theme.text());
        a.gridx = 1;
        a.gridheight = 1;
        a.anchor = GridBagConstraints.LAST_LINE_START;
        a.insets = new Insets(0, 0, Math.round(8 * s), 0);
        about.add(who, a);
        JPanel when = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
        when.setOpaque(false);
        JLabel saved = new JLabel(savedWhen(savedAt));
        saved.setFont(Theme.Fonts.baseFont(phone ? 13 : Math.round(21 * s), false));
        saved.setForeground(Theme.text());
        if (phone) {
            // The level, and when it was saved under it.
            when.setLayout(new BoxLayout(when, BoxLayout.Y_AXIS));
            JComponent pill = new LevelPill(Assets.Texts.get("level." + level.name()), 0.72f);
            pill.setAlignmentX(Component.LEFT_ALIGNMENT);
            saved.setAlignmentX(Component.LEFT_ALIGNMENT);
            when.add(pill);
            when.add(Box.createVerticalStrut(4));
            when.add(saved);
        } else {
            when.add(new LevelPill(Assets.Texts.get("level." + level.name()), s));
            when.add(Box.createHorizontalStrut(Math.round(14 * s)));
            when.add(saved);
        }
        a.gridy = 1;
        a.anchor = GridBagConstraints.FIRST_LINE_START;
        a.insets = new Insets(0, 0, 0, 0);
        about.add(when, a);
        c.gridy++;
        c.insets = new Insets(Math.round(14 * s), 0, Math.round(26 * s), 0);
        card.add(about, c);

        Keys.Push back = new Keys.Push(Assets.Texts.get("save.continue.back").toUpperCase(Locale.ROOT), Color.WHITE,
                Color.WHITE, new Color(0xD9D3F0), phone ? 20 : 27 * s);
        back.setLetterColor(Theme.Comic.inkColor());
        back.addActionListener(e -> dialog.dispose());
        Keys.Push go = new Keys.Push(Assets.Texts.get("save.continue.go").toUpperCase(Locale.ROOT),
                new Color(0x16A34A), new Color(0x34D399), new Color(0x0F7A35), phone ? 20 : 27 * s);
        go.showPlay();
        go.addActionListener(e -> {
            chosen[0] = true;
            dialog.dispose();
        });
        JPanel keys = new JPanel(new FlowLayout(FlowLayout.CENTER, phone ? 10 : Math.round(18 * s), 0));
        keys.setOpaque(false);
        keys.add(back);
        keys.add(go);
        c.gridy++;
        c.insets = new Insets(0, 0, 0, 0);
        card.add(keys, c);
        show(dialog, parent, card, go, () -> chosen[0] = false,
                Assets.Texts.get("save.continue.title") + " " + names + ", " + Assets.Texts.get("level."
                        + level.name()) + ", " + savedWhen(savedAt));
        return chosen[0];
    }

    /**
     * The leave window on a phone held upright, in the look of the approved phone screens: a white card with an ink
     * line, the title, the line under it, and the three keys from side to side.
     */
    private static LeaveChoice askLeaveOnPhone(Component parent, JDialog dialog, LeaveChoice[] chosen) {
        JPanel card = new Keys.PhoneCard(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        Decor.ComicTitle title = new Decor.ComicTitle(Assets.Texts.get("save.leave.title").toUpperCase(Locale.ROOT),
                28f);
        title.setPhoneLook(true);
        card.add(title, c);
        Widgets.Paragraph line = new Widgets.Paragraph(Assets.Texts.get("save.leave.line"),
                Theme.Fonts.baseFont(14, false), Theme.text(), 290).setCentered(true);
        line.setFlexible(true);
        c.gridy++;
        c.insets = new Insets(8, 0, 8, 0);
        card.add(line, c);
        Object[][] keys = {{LeaveChoice.STAY, "save.leave.stay", Keys.PhoneLook.PINK},
                {LeaveChoice.SAVE_AND_QUIT, "save.leave.save", Keys.PhoneLook.GREEN},
                {LeaveChoice.QUIT_WITHOUT_SAVING, "save.leave.quit", Keys.PhoneLook.RED}};
        Keys.Push first = null;
        for (Object[] key : keys) {
            LeaveChoice choice = (LeaveChoice) key[0];
            Keys.Push push = new Keys.Push(Assets.Texts.get((String) key[1]).toUpperCase(Locale.ROOT), Color.WHITE,
                    Color.WHITE, Color.WHITE, 24f);
            push.setPhoneLook(Keys.PhoneLook.BIG, (Color[]) key[2]);
            push.addActionListener(e -> {
                chosen[0] = choice;
                dialog.dispose();
            });
            c.gridy++;
            c.insets = new Insets(10, 0, 0, 0);
            card.add(push, c);
            if (first == null) {
                first = push;
            }
        }
        show(dialog, parent, phoneRoom(parent, card), first, () -> chosen[0] = LeaveChoice.STAY,
                Assets.Texts.get("save.leave.title") + ". " + Assets.Texts.get("save.leave.line"));
        return chosen[0];
    }

    /**
     * The continue window on a phone held upright, as in the approved phone screen: the title, the little board with
     * the names, the level and when it was saved beside it, and BACK and CONTINUE side by side.
     */
    private static boolean askContinueOnPhone(Component parent, JDialog dialog, boolean[] chosen, List<String> players,
                                              Game.Level level, Instant savedAt, Game.State board) {
        JPanel card = new Keys.PhoneCard(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        Decor.ComicTitle title = new Decor.ComicTitle(Assets.Texts.get("save.continue.title")
                .toUpperCase(Locale.ROOT), 28f);
        title.setPhoneLook(true);
        card.add(title, c);

        JPanel about = new JPanel(new GridBagLayout());
        about.setOpaque(false);
        GridBagConstraints a = new GridBagConstraints();
        a.gridx = 0;
        a.gridy = 0;
        a.gridheight = 3;
        a.insets = new Insets(0, 0, 0, 14);
        about.add(new BoardPicture(board, 96), a);
        String names = String.join(" " + Assets.Texts.get("save.continue.vs") + " ", players);
        JLabel who = new JLabel(Assets.Texts.directional(names));
        who.setFont(Theme.Fonts.baseFont(17, true));
        who.setForeground(Theme.text());
        a.gridx = 1;
        a.gridheight = 1;
        a.weightx = 1;
        a.anchor = GridBagConstraints.LINE_START;
        a.insets = new Insets(0, 0, 4, 0);
        about.add(who, a);
        a.gridy = 1;
        about.add(Keys.phonePill(Assets.Texts.get("level." + level.name()), switch (level) {
            case EASY -> Keys.PhoneLook.EASY;
            case MEDIUM -> Keys.PhoneLook.MEDIUM;
            case HARD -> Keys.PhoneLook.HARD;
        }), a);
        JLabel saved = new JLabel(savedWhen(savedAt));
        saved.setFont(Theme.Fonts.baseFont(15, false));
        saved.setForeground(Theme.text());
        a.gridy = 2;
        a.insets = new Insets(0, 0, 0, 0);
        about.add(saved, a);
        c.gridy++;
        c.insets = new Insets(18, 0, 18, 0);
        card.add(about, c);

        Keys.Push back = new Keys.Push(Assets.Texts.get("save.continue.back").toUpperCase(Locale.ROOT), Color.WHITE,
                Color.WHITE, Color.WHITE, 24f);
        back.setPhoneLook(Keys.PhoneLook.BIG, Keys.PhoneLook.GREY);
        back.addActionListener(e -> dialog.dispose());
        Keys.Push go = new Keys.Push(Assets.Texts.get("save.continue.go").toUpperCase(Locale.ROOT), Color.WHITE,
                Color.WHITE, Color.WHITE, 24f);
        go.setPhoneLook(Keys.PhoneLook.BIG, Keys.PhoneLook.GREEN);
        go.showPlay();
        go.addActionListener(e -> {
            chosen[0] = true;
            dialog.dispose();
        });
        // BACK and CONTINUE side by side, CONTINUE a little wider (1 to 1.4), 12 apart.
        JPanel keys = new JPanel(new GridBagLayout());
        keys.setOpaque(false);
        GridBagConstraints k = new GridBagConstraints();
        k.fill = GridBagConstraints.HORIZONTAL;
        k.weightx = 1;
        back.setPreferredSize(new Dimension(100, Keys.PhoneLook.BIG.full()));
        go.setPreferredSize(new Dimension(140, Keys.PhoneLook.BIG.full()));
        keys.add(back, k);
        k.weightx = 1.4;
        k.insets = new Insets(0, 12, 0, 0);
        keys.add(go, k);
        c.gridy++;
        c.insets = new Insets(0, 0, 0, 0);
        card.add(keys, c);
        show(dialog, parent, phoneRoom(parent, card), go, () -> chosen[0] = false,
                Assets.Texts.get("save.continue.title") + " " + names + ", " + Assets.Texts.get("level."
                        + level.name()) + ", " + savedWhen(savedAt));
        return chosen[0];
    }

    /**
     * @param parent a component of the screen behind the window
     * @param card   the card of a window on a phone held upright
     * @return the card, as wide as the phone with 18 free at each side, as in the approved phone screen
     */
    private static JPanel phoneRoom(Component parent, JPanel card) {
        Window window = SwingUtilities.getWindowAncestor(parent);
        int wide = (window == null ? 366 : window.getWidth()) - 2 * 18;
        JPanel room = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(wide, card.getPreferredSize().height);
            }
        };
        room.setOpaque(false);
        room.add(card, BorderLayout.CENTER);
        return room;
    }

    /**
     * @param savedAt when the game was saved
     * @return "saved just now", "saved today at 14:05", "saved yesterday" or "saved on 12 Dec 2026"
     */
    static String savedWhen(Instant savedAt) {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate day = savedAt.atZone(zone).toLocalDate();
        LocalDate today = LocalDate.now(zone);
        if (day.equals(today)) {
            if (Duration.between(savedAt, Instant.now()).toMinutes() < 1) {
                return Assets.Texts.get("save.when.now");
            }
            return Assets.Texts.get("save.when.today", savedAt.atZone(zone).toLocalTime()
                    .format(DateTimeFormatter.ofPattern("HH:mm")));
        }
        if (day.equals(today.minusDays(1))) {
            return Assets.Texts.get("save.when.yesterday");
        }
        return Assets.Texts.get("save.when.date", day.format(DateTimeFormatter.ofPattern("d MMM uuuu",
                Locale.forLanguageTag(Assets.Texts.language().code()))));
    }

    // ------------------------------------------------------------------ the window

    /**
     * @return how large the window is drawn: 1 on a screen 1600 pixels wide, as in F11; a little smaller or larger on
     *         a smaller or larger window
     */
    private static float scale(Component parent) {
        Window window = parent == null ? null : parent instanceof Window w ? w : SwingUtilities.getWindowAncestor(parent);
        int width = window == null || window.getWidth() <= 0 ? 1600 : window.getWidth();
        if (Theme.Phone.upright(window)) {
            // A phone held upright: the windows are made for its width.
            return 0.5f;
        }
        return Math.max(0.7f, Math.min(1.2f, width / 1600f));
    }

    /**
     * @return a modal window without a title bar
     */
    private static JDialog dialog(Component parent, String title) {
        Window owner = parent == null ? null : parent instanceof Window w ? w : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        return dialog;
    }

    /**
     * Shows the card over the dimmed screen until a key is pressed; Esc counts as {@code onEscape}.
     */
    static void show(JDialog dialog, Component parent, JComponent card, JButton first, Runnable onEscape,
                     String spoken) {
        // Around the card the window shows the dimmed screen behind it, so only the card is seen.
        BufferedImage[] behind = new BufferedImage[1];
        Point[] offset = {new Point()};
        JPanel holder = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (behind[0] != null) {
                    g.drawImage(behind[0], offset[0].x, offset[0].y, null);
                }
            }
        };
        holder.setOpaque(true);
        holder.setBackground(Theme.surface());
        holder.add(card);
        holder.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "close");
        holder.getActionMap().put("close", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onEscape.run();
                dialog.dispose();
            }
        });
        dialog.setContentPane(holder);
        Assets.Texts.applyOrientation(dialog);
        dialog.getRootPane().setDefaultButton(first);
        Widgets.ScreenFit.packAndPlace(dialog, parent);
        // The screen behind the window is dimmed while it is open.
        JRootPane root = parent == null ? null : SwingUtilities.getRootPane(parent);
        Component glass = root == null ? null : root.getGlassPane();
        Color dim = new Color(10, 8, 30, 110);
        JComponent shade = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(dim);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        if (root != null) {
            root.setGlassPane(shade);
            shade.setVisible(true);
            if (root.isShowing() && root.getWidth() > 0 && root.getHeight() > 0) {
                behind[0] = new BufferedImage(root.getWidth(), root.getHeight(), BufferedImage.TYPE_INT_RGB);
                Graphics2D g2 = behind[0].createGraphics();
                root.getContentPane().paint(g2);
                g2.setColor(dim);
                g2.fillRect(0, 0, root.getWidth(), root.getHeight());
                g2.dispose();
                Point rootAt = root.getLocationOnScreen();
                Point dialogAt = dialog.getLocation();
                offset[0] = new Point(rootAt.x - dialogAt.x, rootAt.y - dialogAt.y);
            }
        }
        Speech.announce(() -> spoken);
        try {
            dialog.setVisible(true);
        } finally {
            if (root != null) {
                shade.setVisible(false);
                root.setGlassPane(glass);
            }
        }
    }

    // ------------------------------------------------------------------ the parts of the cards

    /**
     * The title of a card: comic letters in ink over a soft purple shadow.
     */
    public static final class Title extends JComponent {

        private final String text;
        private final float size;

        public Title(String text, float size) {
            this.text = text;
            this.size = size;
            getAccessibleContext();
        }

        /**
         * Gives the drawn title a name that screen readers can read.
         */
        @Override
        public accessibility.AccessibleContext getAccessibleContext() {
            if (accessibleContext == null) {
                accessibleContext = new AccessibleJComponent() {
                    @Override
                    public accessibility.AccessibleRole getAccessibleRole() {
                        return accessibility.AccessibleRole.LABEL;
                    }

                    @Override
                    public String getAccessibleName() {
                        return text;
                    }
                };
            }
            return accessibleContext;
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(Theme.Fonts.comicFont(size, text));
            return new Dimension(fm.stringWidth(text) + Theme.textSlack(fm, text) + 16, fm.getAscent() + 16);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Font font = Theme.Fonts.comicFont(size, text);
            g2.setFont(font);
            FontMetrics fm = g2.getFontMetrics();
            float x = (getWidth() - fm.stringWidth(text)) / 2f;
            float y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2f;
            g2.setColor(Theme.alpha(Theme.Brand.LIGHT_PURPLE, 0.55));
            g2.drawString(text, x + size / 11f, y + size / 11f);
            g2.setColor(Theme.text());
            g2.drawString(text, x, y);
            g2.dispose();
        }
    }

    /**
     * The level of the saved game in a small gold pill.
     */
    static final class LevelPill extends JLabel {

        LevelPill(String level, float scale) {
            super(level);
            setFont(Theme.Fonts.baseFont(Math.round(18 * scale), true));
            setForeground(Theme.Brand.INK);
            setBorder(BorderFactory.createEmptyBorder(Math.round(4 * scale), Math.round(16 * scale),
                    Math.round(5 * scale), Math.round(16 * scale)));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            RoundRectangle2D pill = new RoundRectangle2D.Double(1, 1, getWidth() - 3, getHeight() - 3,
                    getHeight() - 3, getHeight() - 3);
            g2.setColor(new Color(0xFFE08A));
            g2.fill(pill);
            g2.setColor(Theme.Brand.INK);
            g2.setStroke(new BasicStroke(1.8f));
            g2.draw(pill);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * A small picture of the board of the saved game, drawn once by the board of the game screen.
     */
    static final class BoardPicture extends JComponent {

        private final BufferedImage picture;

        BoardPicture(Game.State game, int size) {
            setPreferredSize(new Dimension(size, size));
            picture = draw(game);
        }

        /**
         * @return the board drawn large, to be shown small and sharp
         */
        private static BufferedImage draw(Game.State game) {
            int size = BOARD * 4;
            BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            BoardPanel board = new BoardPanel();
            board.setGame(game);
            board.setSize(size, size);
            board.doLayout();
            Graphics2D g2 = image.createGraphics();
            try {
                board.paint(g2);
            } catch (RuntimeException e) {
                // Without a picture the card shows an empty frame.
            } finally {
                g2.dispose();
            }
            return image;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            int w = getWidth() - 3;
            int h = getHeight() - 3;
            RoundRectangle2D frame = new RoundRectangle2D.Double(1.5, 1.5, w, h, 10, 10);
            g2.setColor(new Color(0xF3F0FF));
            g2.fill(frame);
            Shape before = g2.getClip();
            g2.clip(frame);
            g2.drawImage(picture, 3, 3, w - 3, h - 3, null);
            g2.setClip(before);
            g2.setColor(Theme.Brand.INK);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(frame);
            g2.dispose();
        }
    }
}
