package view;

import model.Question;
import model.QuestionStats;

import swing.*;
import swing.table.DefaultTableCellRenderer;
import swing.table.DefaultTableModel;
import awt.*;
import awt.event.ActionEvent;
import awt.geom.Path2D;
import awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The question statistics page of the administrator: how well the players answer. Three numbers on top (answers, how
 * many were right, questions asked at least once), a bar for every topic with the weakest topic first, and a table of
 * the questions with the hardest first, which shows the wrong answer that is chosen most. Opened from question
 * management; Close or Esc closes it.
 */
public final class QuestionStatsPage extends JDialog {

    /** Width of the page (smaller on a small screen). */
    private static final int WIDTH = 1180;
    /** The one color of every bar: the page shows one measure, so no bar needs a color of its own. */
    private static final Color BAR = Theme.Brand.PURPLE;

    /**
     * Builds the page over the given window.
     */
    QuestionStatsPage(Window owner, List<QuestionStats.Result> results) {
        super(owner, Assets.Texts.get("stats.title"), ModalityType.APPLICATION_MODAL);
        setUndecorated(true);
        if (Theme.Phone.upright(owner)) {
            buildForPhone(owner, results);
            return;
        }
        // One card: the rainbow line along its top, under the dark frame.
        JPanel root = new JPanel(new BorderLayout(0, 10)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new LinearGradientPaint(0, 0, Math.max(1, getWidth()), 0, new float[]{0f, 0.5f, 1f},
                        new Color[]{Theme.Brand.PINK, Theme.Brand.PURPLE, Theme.Brand.CYAN}));
                g2.fillRect(0, 4, getWidth(), 6);
                g2.dispose();
            }
        };
        root.setBackground(Decor.face());
        root.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.Comic.inkColor(), 4),
                BorderFactory.createEmptyBorder(16, 30, 10, 30)));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        // The title on its lilac and blue ribbon.
        Decor.Ribbon title = new Decor.Ribbon(Assets.Texts.get("stats.title").toUpperCase(Locale.ROOT), 27f);
        title.setPhoneLook(new Color[]{new Color(0xA78BFA), new Color(0x60A5FA)});
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        header.add(title);
        Widgets.Paragraph subtitle = new Widgets.Paragraph(Assets.Texts.get("stats.subtitle"),
                Theme.Fonts.baseFont(15, false), StatsLook.word(StatsLook.MUTED), WIDTH - 80);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitle.setBorder(BorderFactory.createEmptyBorder(4, 0, 2, 0));
        header.add(subtitle);
        root.add(header, BorderLayout.NORTH);

        List<QuestionStats.Result> asked = results.stream().filter(r -> r.answered() > 0).toList();
        if (asked.isEmpty()) {
            JLabel note = new JLabel(Assets.Texts.get("stats.empty"), SwingConstants.CENTER);
            note.setFont(Theme.Fonts.baseFont(18, true));
            note.setForeground(Theme.text());
            root.add(note, BorderLayout.CENTER);
        } else {
            // The four tiles, and under them the topics in two columns.
            JPanel overview = new JPanel(new BorderLayout(0, 10));
            overview.setOpaque(false);
            overview.add(StatsLook.tiles(results, asked), BorderLayout.NORTH);
            overview.add(new StatsLook.TopicGrid(QuestionStats.byTopic(asked)), BorderLayout.CENTER);
            JPanel body = new JPanel(new BorderLayout(0, 12));
            body.setOpaque(false);
            body.add(overview, BorderLayout.NORTH);
            body.add(magnifier(asked), BorderLayout.CENTER);
            root.add(body, BorderLayout.CENTER);
        }

        Keys.Push close = new Keys.Push(Assets.Texts.get("common.close").toUpperCase(Locale.ROOT), Theme.Brand.PURPLE,
                Theme.Brand.PINK, new Color(0x6D28D9), 20f);
        close.addActionListener(e -> dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.TRAILING, 14, 4));
        footer.setOpaque(false);
        footer.add(close);
        root.add(footer, BorderLayout.SOUTH);
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "close");
        root.getActionMap().put("close", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });
        // On a low screen the page scrolls rather than squeezing the card of the chosen question.
        setContentPane(Widgets.scrollWhenSmall(root, true));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        // Taller where the screen has the room, so the card of the chosen question shows whole.
        setSize(new Dimension(WIDTH, Math.max(720, Math.min(880, Widgets.ScreenFit.usableArea(owner).height - 20))));
        Assets.Texts.applyOrientation(this);
        Widgets.ScreenFit.placeOver(this, owner);
        getRootPane().setDefaultButton(close);
    }

    /**
     * Opens the page over the given screen and waits until the admin closes it.
     *
     * @param parent  any component of the window
     * @param results the result of every question of the bank
     */
    /** The colors of the three numbers on a phone, as on the approved stats screen: purple, gold and green. */
    private static final Color[][] PHONE_TILES = {Keys.PhoneLook.PURPLE, Keys.PhoneLook.GOLD, Keys.PhoneLook.GREEN};

    /**
     * Builds the page for a phone held upright, in the look of the approved stats screen: as large as the phone, the
     * back key, the title, the three numbers on colored tiles, the topics with their bars on a card, and the question
     * magnifier: the topic, the search, the questions with their share of right answers, and the card of the chosen
     * question under them.
     *
     * @param owner   the admin screen
     * @param results the statistics of every question
     */
    private void buildForPhone(Window owner, List<QuestionStats.Result> results) {
        phonePage = true;
        int side = Theme.Phone.SIDE;
        JPanel root = new Widgets.Background(new BorderLayout(0, 10));
        root.setBorder(BorderFactory.createEmptyBorder(Theme.Phone.TOP + 1, side, Theme.Phone.BOTTOM, side));
        JPanel north = new JPanel(new GridBagLayout());
        north.setOpaque(false);
        GridBagConstraints n = new GridBagConstraints();
        n.gridx = 0;
        n.weightx = 1;
        n.anchor = GridBagConstraints.LINE_START;
        Widgets.Button back = Widgets.PageLayout.backButton();
        back.setPhoneLook(Keys.PhoneLook.TAG, Keys.PhoneLook.BLUE);
        back.addActionListener(e -> dispose());
        north.add(back, n);
        // The head of the computer's page: the title, the line under it and the neon line.
        n.anchor = GridBagConstraints.CENTER;
        n.fill = GridBagConstraints.HORIZONTAL;
        n.insets = new Insets(10, 0, 0, 0);
        north.add(Decor.phoneHeaderCard(null, Assets.Texts.get("stats.title"), Assets.Texts.get("stats.subtitle")), n);
        root.add(north, BorderLayout.NORTH);

        List<QuestionStats.Result> asked = results.stream().filter(r -> r.answered() > 0).toList();
        JPanel column = new JPanel(new GridBagLayout());
        column.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        if (asked.isEmpty()) {
            Keys.PhoneCard empty = new Keys.PhoneCard(new BorderLayout());
            empty.add(new Widgets.Paragraph(Assets.Texts.get("stats.empty"), Theme.Fonts.baseFont(14, true),
                    Theme.text(), 340).setFlexible(true), BorderLayout.CENTER);
            column.add(empty, c);
        } else {
            QuestionStats.Total total = QuestionStats.total(asked);
            String[][] numbers = {{percent(total.percentRight()), Assets.Texts.get("stats.right")},
                    {String.valueOf(total.answered()), Assets.Texts.get("stats.answers")},
                    {Assets.Texts.directional(asked.size() + " / " + results.size()), Assets.Texts.get("stats.asked")}};
            JPanel tiles = new JPanel(new GridLayout(1, 3, 10, 0));
            tiles.setOpaque(false);
            for (int i = 0; i < numbers.length; i++) {
                tiles.add(new PhoneTile(numbers[i][0], numbers[i][1], PHONE_TILES[i]));
            }
            column.add(tiles, c);
            Keys.PhoneCard topicsCard = new Keys.PhoneCard(new BorderLayout(0, 8));
            topicsCard.add(new Widgets.Paragraph(Assets.Texts.get("stats.topics").toUpperCase(Locale.ROOT),
                    Theme.Fonts.baseFont(12, true), Keys.dark() ? Theme.textMuted() : Keys.PhoneLook.LABEL, 340)
                    .setFlexible(true), BorderLayout.NORTH);
            TopicBars bars = new TopicBars(QuestionStats.byTopic(asked));
            bars.setPhone();
            topicsCard.add(bars, BorderLayout.CENTER);
            c.insets = new Insets(Theme.Phone.GAP, 0, 0, 0);
            column.add(topicsCard, c);

            // The question magnifier: the same parts as on a computer, one under the other.
            JComponent computerMagnifier = magnifier(asked);
            Keys.PhoneCard magnifierCard = new Keys.PhoneCard(new GridBagLayout());
            GridBagConstraints m = new GridBagConstraints();
            m.gridx = 0;
            m.weightx = 1;
            m.fill = GridBagConstraints.HORIZONTAL;
            // The band of the computer's magnifier with its title; on a phone the topic and the search go under it.
            JComponent band = (JComponent) ((BorderLayout) computerMagnifier.getLayout())
                    .getLayoutComponent(BorderLayout.NORTH);
            band.remove(((BorderLayout) band.getLayout()).getLayoutComponent(BorderLayout.CENTER));
            computerMagnifier.remove(band);
            // The title with the question picture before it; in the dark look in white letters with the ink outline,
            // so it reads on the dark band.
            Component heading = ((BorderLayout) band.getLayout()).getLayoutComponent(BorderLayout.LINE_START);
            band.remove(heading);
            JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
            titleRow.setOpaque(false);
            titleRow.add(Decor.magnifierBadge(34));
            titleRow.add(Keys.dark() ? new Decor.ComicTitle(Assets.Texts.get("stats.magnifier")
                    .toUpperCase(Locale.ROOT), 20f) : new Widgets.Title(Assets.Texts.get("stats.magnifier"), 16));
            band.add(titleRow, BorderLayout.LINE_START);
            band.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
            magnifierCard.add(band, m);
            topics.setFont(Theme.Fonts.baseFont(13, true));
            topics.setPreferredSize(new Dimension(100, 32 + Keys.DEPTH));
            m.insets = new Insets(8, 0, 0, 0);
            magnifierCard.add(topics, m);
            search.setColumns(8);
            Widgets.TextField.setPhoneLook(search, 10, 7, 10, 14f);
            magnifierCard.add(search, m);
            // On a phone the list keeps the question and its share of right answers.
            questions.removeColumn(questions.getColumnModel().getColumn(2));
            questions.removeColumn(questions.getColumnModel().getColumn(1));
            questions.getColumnModel().getColumn(0).setPreferredWidth(190);
            questions.getColumnModel().getColumn(1).setPreferredWidth(90);
            // As on the computer, the topic and the number of answers too: on a second line under the question.
            JPanel twoLines = new JPanel(new GridLayout(2, 1, 0, 0));
            JLabel first = new JLabel();
            JLabel second = new JLabel();
            twoLines.add(first);
            twoLines.add(second);
            twoLines.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            swing.table.TableCellRenderer plain = questions.getColumnModel().getColumn(0).getCellRenderer();
            questions.getColumnModel().getColumn(0).setCellRenderer((t, value, selected, focus, row, cell) -> {
                Component look = plain.getTableCellRendererComponent(t, value, selected, false, row, cell);
                twoLines.setOpaque(true);
                twoLines.setBackground(look.getBackground());
                first.setText(String.valueOf(value));
                first.setFont(Theme.Fonts.baseFont(14, true));
                first.setForeground(look.getForeground());
                int at = t.convertRowIndexToModel(row);
                Object topic = t.getModel().getValueAt(at, 1);
                Object answers = t.getModel().getValueAt(at, 2);
                second.setText(topic + ",  " + Assets.Texts.get("stats.col.answers") + " " + answers);
                second.setFont(Theme.Fonts.baseFont(12, false));
                second.setForeground(Theme.textMuted());
                Assets.Texts.applyOrientation(twoLines);
                return twoLines;
            });
            questions.setRowHeight(50);
            questions.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
            JScrollPane list = Widgets.PageLayout.scrollPane(questions);
            // The scroll bar in the look of the game.
            Decor.RibbonScrollBar.on(list);
            list.setPreferredSize(new Dimension(100, 230));
            magnifierCard.add(list, m);
            card.setPreferredSize(new Dimension(100, 300));
            magnifierCard.add(card, m);
            c.insets = new Insets(Theme.Phone.GAP, 0, 4, 0);
            column.add(magnifierCard, c);
        }
        JScrollPane scroll = new JScrollPane(Popups.phoneRoom(owner, column));
        // The scroll bar in the look of the game.
        Decor.RibbonScrollBar.on(scroll);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setPreferredSize(new Dimension(100, 100));
        root.add(scroll, BorderLayout.CENTER);
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "close");
        root.getActionMap().put("close", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });
        setContentPane(root);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        Assets.Texts.applyOrientation(this);
        setBounds(owner.getBounds());
    }

    /**
     * A number on a colored tile, as on the approved stats screen: comic letters, white, its name under it.
     */
    private static final class PhoneTile extends JComponent {

        private final String value;
        private final String caption;
        private final Color[] colors;

        PhoneTile(String value, String caption, Color[] colors) {
            this.value = value;
            this.caption = caption;
            this.colors = colors;
            setPreferredSize(new Dimension(80, 66 + 4));
            getAccessibleContext().setAccessibleName(value + " " + caption);
        }

        @Override
        public accessibility.AccessibleContext getAccessibleContext() {
            if (accessibleContext == null) {
                accessibleContext = new AccessibleJComponent() {
                    @Override
                    public accessibility.AccessibleRole getAccessibleRole() {
                        return accessibility.AccessibleRole.LABEL;
                    }
                };
            }
            return accessibleContext;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            double w = getWidth() - 3;
            double h = getHeight() - 4 - 3;
            awt.geom.RoundRectangle2D face = new awt.geom.RoundRectangle2D.Double(1.5, 1.5, w, h, 28, 28);
            g2.setColor(Theme.Comic.inkColor());
            g2.fill(new awt.geom.RoundRectangle2D.Double(1.5, 5.5, w, h, 28, 28));
            g2.setPaint(new GradientPaint(0, 0, colors[0], getWidth(), getHeight(), colors[1]));
            g2.fill(face);
            g2.setColor(Theme.Comic.inkColor());
            g2.setStroke(new BasicStroke(3f));
            g2.draw(face);
            Font big = Keys.PhoneLook.comic(26f, value, 1);
            Font fitted = Theme.Fonts.fit(g2, value, big, w - 12, 14f);
            g2.setFont(fitted);
            FontMetrics fm = g2.getFontMetrics();
            float x = (float) ((getWidth() - fm.stringWidth(value)) / 2.0);
            float y = (float) (8 + fm.getAscent() * 0.9);
            g2.setColor(Theme.Comic.inkColor());
            g2.drawString(value, x + 2, y + 2);
            g2.setColor(Color.WHITE);
            g2.drawString(value, x, y);
            Font small = Theme.Fonts.fit(g2, caption, Theme.Fonts.baseFont(11, true), w - 10, 8f);
            g2.setFont(small);
            FontMetrics sm = g2.getFontMetrics();
            g2.drawString(caption, (float) ((getWidth() - sm.stringWidth(caption)) / 2.0), (float) (h - 8));
            g2.dispose();
        }
    }

    public static void show(Component parent, List<QuestionStats.Result> results) {
        new QuestionStatsPage(Widgets.ScreenFit.windowOf(parent), results).setVisible(true);
    }

    /**
     * @param percent a share of 100
     * @return the share as text, such as "72%"
     */
    static String percent(int percent) {
        return Assets.Texts.directional(percent + "%");
    }

    /**
     * @param result the result of a question
     * @return the wrong answer that was chosen most, in the language of the screen, and how often; an empty text if
     *         nobody answered it wrong
     */
    static String commonMistake(QuestionStats.Result result) {
        int mistake = result.commonMistake();
        return mistake < 0 ? "" : Assets.Texts.get("stats.mistake",
                Assets.Texts.question(result.question()).answers().get(mistake), result.picks().get(mistake));
    }

    /**
     * @return the three numbers of the whole bank, one under the other
     */
    private static JComponent numbers(List<QuestionStats.Result> all, List<QuestionStats.Result> asked) {
        QuestionStats.Total total = QuestionStats.total(asked);
        JPanel numbers = new JPanel(new GridLayout(3, 1, 0, 8));
        numbers.setOpaque(false);
        numbers.add(number(percent(total.percentRight()), Assets.Texts.get("stats.right")));
        numbers.add(number(String.valueOf(total.answered()), Assets.Texts.get("stats.answers")));
        numbers.add(number(Assets.Texts.directional(asked.size() + " / " + all.size()), Assets.Texts.get("stats.asked")));
        return numbers;
    }

    /**
     * @return a big number with its caption next to it
     */
    private static JComponent number(String value, String caption) {
        JPanel tile = new JPanel(new BorderLayout(14, 0));
        tile.setBackground(Theme.surfaceHighlight());
        tile.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        JLabel big = new JLabel(value);
        big.setFont(Theme.Fonts.baseFont(30, true));
        big.setForeground(Theme.text());
        JLabel small = new JLabel(caption);
        small.setFont(Theme.Fonts.baseFont(15, false));
        small.setForeground(Theme.text());
        tile.add(big, BorderLayout.LINE_START);
        tile.add(small, BorderLayout.CENTER);
        tile.setPreferredSize(new Dimension(330, 58));
        return tile;
    }

    /**
     * @param asked  the questions that were answered
     * @param words  what was typed in the search field; may be empty
     * @param topic  the chosen topic, or {@code null} for every topic
     * @return the questions of that topic whose number or text (in the language of the screen) contains the words,
     *         the hardest first
     */
    static List<QuestionStats.Result> matching(List<QuestionStats.Result> asked, String words, Question.Topic topic) {
        String wanted = words == null ? "" : words.strip().toLowerCase(Locale.ROOT);
        List<QuestionStats.Result> found = new ArrayList<>();
        for (QuestionStats.Result result : asked) {
            Question shown = Assets.Texts.question(result.question());
            String line = ("#" + result.question().id() + " " + shown.text()).toLowerCase(Locale.ROOT);
            if ((topic == null || result.question().topic() == topic) && (wanted.isEmpty() || line.contains(wanted))) {
                found.add(result);
            }
        }
        found.sort(Comparator.comparingInt(QuestionStats.Result::percentRight)
                .thenComparing(Comparator.comparingInt(QuestionStats.Result::answered).reversed()));
        return found;
    }

    /** {@code true} while the page is built for a phone held upright. */
    private boolean phonePage;

    /**
     * The Question Magnifier of the computer: its band with the sign, the name, the search and the topics; under it
     * the table of the questions (question, topic, answers, share answered right) and, beside it, the card of the
     * chosen question with the TRAP! card of its most common mistake.
     */
    private JComponent softMagnifier(List<QuestionStats.Result> asked) {
        JPanel band = StatsLook.magnifierBand();
        band.add(StatsLook.magnifierTitle(), BorderLayout.LINE_START);
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.TRAILING, 10, 0));
        tools.setOpaque(false);
        topics.addItem(Assets.Texts.get("stats.allTopics"));
        for (Question.Topic topic : Question.Topic.values()) {
            topics.addItem(topic);
        }
        topics.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected,
                                                          boolean focus) {
                Object words = value instanceof Question.Topic topic ? Assets.Texts.topic(topic) : value;
                return super.getListCellRendererComponent(list, words, index, selected, focus);
            }
        });
        Keys.pill(topics, StatsLook.fill(StatsLook.LILAC_STRONG), Keys.dark() ? Theme.surface() : Color.WHITE);
        topics.setPreferredSize(new Dimension(190, 36 + Keys.DEPTH));
        topics.getAccessibleContext().setAccessibleName(Assets.Texts.get("admin.col.topic"));
        search.setFont(Theme.Fonts.baseFont(15, false));
        search.putClientProperty("fieldLine", StatsLook.fill(StatsLook.LILAC_STRONG));
        search.setPreferredSize(new Dimension(320, 40));
        tools.add(search);
        tools.add(topics);
        band.add(tools, BorderLayout.CENTER);

        rows = new DefaultTableModel(new Object[]{Assets.Texts.get("admin.col.question"),
                Assets.Texts.get("admin.col.topic"), Assets.Texts.get("stats.col.answers"),
                Assets.Texts.get("stats.col.answeredRight")}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                return column == 2 || column == 3 ? Integer.class : String.class;
            }
        };
        questions = new JTable(rows);
        Widgets.PageLayout.styleTable(questions);
        questions.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // Every row a rounded strip of its own, with room between the rows.
        questions.setShowGrid(false);
        questions.setIntercellSpacing(new Dimension(0, 6));
        questions.setRowHeight(44);
        questions.setBackground(Decor.face());
        questions.getTableHeader().setDefaultRenderer(new StatsLook.HeadCell());
        questions.getTableHeader().setPreferredSize(new Dimension(10, 26));
        questions.getTableHeader().setBackground(Decor.face());
        StatsLook.RowCell cell = new StatsLook.RowCell();
        int[] widths = {250, 134, 90, 150};
        for (int i = 0; i < widths.length; i++) {
            questions.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            questions.getColumnModel().getColumn(i).setCellRenderer(cell);
        }
        questions.getSelectionModel().addListSelectionListener(e -> {
            int row = questions.getSelectedRow();
            card.show(row >= 0 && row < shown.size() ? shown.get(row) : null);
        });
        swing.event.DocumentListener typed = new swing.event.DocumentListener() {
            @Override
            public void insertUpdate(swing.event.DocumentEvent e) {
                refill(asked);
            }

            @Override
            public void removeUpdate(swing.event.DocumentEvent e) {
                refill(asked);
            }

            @Override
            public void changedUpdate(swing.event.DocumentEvent e) {
                refill(asked);
            }
        };
        search.getDocument().addDocumentListener(typed);
        topics.addActionListener(e -> refill(asked));

        card.setSoft(true);
        // Room for the four answers with their tags, bars and words, and for the TRAP! card under them.
        card.setPreferredSize(new Dimension(510, 450));
        JScrollPane list = Widgets.PageLayout.scrollPane(questions);
        list.setBorder(BorderFactory.createEmptyBorder());
        list.getViewport().setBackground(Decor.face());
        Decor.RibbonScrollBar.on(list);
        JPanel middle = new JPanel(new BorderLayout(16, 0));
        middle.setOpaque(false);
        middle.add(list, BorderLayout.CENTER);
        middle.add(card, BorderLayout.LINE_END);
        JPanel magnifier = new JPanel(new BorderLayout(0, 10));
        magnifier.setOpaque(false);
        magnifier.add(band, BorderLayout.NORTH);
        magnifier.add(middle, BorderLayout.CENTER);
        refill(asked);
        return magnifier;
    }

    /** The questions the magnifier's table shows now, after the search and the topic. */
    private List<QuestionStats.Result> shown = List.of();
    private final Widgets.TextField search = new Widgets.TextField(16, Assets.Texts.get("stats.search"));
    private final JComboBox<Object> topics = new JComboBox<>();
    private final QuestionCard card = new QuestionCard();
    private DefaultTableModel rows;
    private JTable questions;

    /**
     * The Question Magnifier: under its own band in the colors of the game, a search field and a list of topics, the
     * table of the questions (question, topic, answers, share answered right) and, next to it, the card of the
     * question that is chosen in the table.
     */
    private JComponent magnifier(List<QuestionStats.Result> asked) {
        if (!phonePage) {
            return softMagnifier(asked);
        }
        JPanel band = new JPanel(new BorderLayout(12, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // A soft wash of the game's stripe: pink, purple, cyan.
                awt.geom.RoundRectangle2D shape = new awt.geom.RoundRectangle2D.Double(1, 1, getWidth() - 2,
                        getHeight() - 2, 18, 18);
                g2.setPaint(new LinearGradientPaint(0, 0, Math.max(1, getWidth()), 0, new float[]{0f, 0.5f, 1f},
                        new Color[]{Theme.mix(Theme.Brand.PINK, Decor.face(), 0.45),
                                Theme.mix(Theme.Brand.PURPLE, Decor.face(), 0.45),
                                Theme.mix(Theme.Brand.CYAN, Decor.face(), 0.45)}));
                g2.fill(shape);
                g2.setColor(Theme.Comic.inkColor());
                g2.setStroke(new BasicStroke(2f));
                g2.draw(shape);
                g2.dispose();
            }
        };
        band.setOpaque(false);
        band.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 10));
        Widgets.Title heading = new Widgets.Title(Assets.Texts.get("stats.magnifier"), 20);
        band.add(heading, BorderLayout.LINE_START);
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.TRAILING, 10, 0));
        tools.setOpaque(false);
        topics.addItem(Assets.Texts.get("stats.allTopics"));
        for (Question.Topic topic : Question.Topic.values()) {
            topics.addItem(topic);
        }
        topics.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected,
                                                          boolean focus) {
                Object words = value instanceof Question.Topic topic ? Assets.Texts.topic(topic) : value;
                return super.getListCellRendererComponent(list, words, index, selected, focus);
            }
        });
        Keys.pill(topics, Theme.Brand.PURPLE, Keys.dark() ? new Color(0x3B2A5C) : new Color(0xEDE4FF));
        topics.setPreferredSize(new Dimension(210, 36 + Keys.DEPTH));
        topics.getAccessibleContext().setAccessibleName(Assets.Texts.get("admin.col.topic"));
        tools.add(topics);
        tools.add(Keys.raised(search, Theme.Brand.PINK));
        band.add(tools, BorderLayout.CENTER);

        rows = new DefaultTableModel(new Object[]{Assets.Texts.get("admin.col.question"),
                Assets.Texts.get("admin.col.topic"), Assets.Texts.get("stats.col.answers"),
                Assets.Texts.get("stats.col.right")}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                return column == 2 || column == 3 ? Integer.class : String.class;
            }
        };
        questions = new JTable(rows);
        Widgets.PageLayout.styleTable(questions);
        questions.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        DefaultTableCellRenderer texts = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus,
                                                           int row, int column) {
                super.getTableCellRendererComponent(t, value, selected, false, row, column);
                setFont(Theme.Fonts.baseFont(15, false));
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                boolean number = value instanceof Integer;
                setHorizontalAlignment(number ? CENTER : t.getComponentOrientation().isLeftToRight() ? LEFT : RIGHT);
                setToolTipText(number || value == null || value.toString().isEmpty() ? null : value.toString());
                return this;
            }
        };
        int[] widths = {370, 150, 110, 150};
        for (int i = 0; i < widths.length; i++) {
            questions.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            questions.getColumnModel().getColumn(i).setCellRenderer(i == 3 ? new ShareCell() : texts);
        }
        questions.getSelectionModel().addListSelectionListener(e -> {
            int row = questions.getSelectedRow();
            card.show(row >= 0 && row < shown.size() ? shown.get(row) : null);
        });
        swing.event.DocumentListener typed = new swing.event.DocumentListener() {
            @Override
            public void insertUpdate(swing.event.DocumentEvent e) {
                refill(asked);
            }

            @Override
            public void removeUpdate(swing.event.DocumentEvent e) {
                refill(asked);
            }

            @Override
            public void changedUpdate(swing.event.DocumentEvent e) {
                refill(asked);
            }
        };
        search.getDocument().addDocumentListener(typed);
        topics.addActionListener(e -> refill(asked));

        JPanel middle = new JPanel(new BorderLayout(12, 0));
        middle.setOpaque(false);
        middle.add(Widgets.PageLayout.scrollPane(questions), BorderLayout.CENTER);
        middle.add(card, BorderLayout.LINE_END);
        JPanel magnifier = new JPanel(new BorderLayout(0, 8));
        magnifier.setOpaque(false);
        magnifier.add(band, BorderLayout.NORTH);
        magnifier.add(middle, BorderLayout.CENTER);
        refill(asked);
        return magnifier;
    }

    /**
     * Fills the magnifier's table with the questions that match the search and the topic, and chooses the first one.
     */
    private void refill(List<QuestionStats.Result> asked) {
        shown = matching(asked, search.getText(), topics.getSelectedItem() instanceof Question.Topic topic ? topic
                : null);
        rows.setRowCount(0);
        for (QuestionStats.Result r : shown) {
            Question question = Assets.Texts.question(r.question());
            rows.addRow(new Object[]{"#" + r.question().id() + "  " + question.text(),
                    Assets.Texts.topic(question.topic()), r.answered(), r.percentRight()});
        }
        if (shown.isEmpty()) {
            card.show(null);
        } else {
            questions.setRowSelectionInterval(0, 0);
        }
    }

    /**
     * The card of the question that is chosen in the magnifier: the question, its four answers on keys with their
     * letters, each with how often it was picked and a bar of that number (the correct answer in green), and under
     * them the comic strip of the most common mistake.
     */
    static final class QuestionCard extends JComponent {

        private static final int WIDTH = 372;
        private static final Color RIGHT = new Color(0x22C55E);
        private static final Color WRONG = Theme.Brand.PINK;

        private QuestionStats.Result result;
        /** {@code true} on a computer: the card in the light colors of the page, with the TRAP! card under it. */
        private boolean soft;

        /**
         * @param on {@code true} for the card of the computer page
         */
        void setSoft(boolean on) {
            soft = on;
            repaint();
        }

        /**
         * @param chosen the question to show, or {@code null} for the hint that none is chosen
         */
        void show(QuestionStats.Result chosen) {
            result = chosen;
            getAccessibleContext().setAccessibleName(spoken());
            repaint();
        }

        /**
         * @return the card in words: the question, every answer with how often it was picked, the most common mistake
         */
        String spoken() {
            if (result == null) {
                return Assets.Texts.get("stats.none");
            }
            Question question = Assets.Texts.question(result.question());
            StringBuilder text = new StringBuilder(question.text());
            for (int i = 0; i < question.answers().size(); i++) {
                text.append(". ").append((char) ('A' + i)).append(": ").append(question.answers().get(i)).append(", ")
                        .append(Assets.Texts.get("stats.times", result.picks().get(i)));
            }
            return text.append(". ").append(mistakeLine(result)).toString();
        }

        /**
         * @param result the result of a question
         * @return the line of the comic strip: the wrong answer that was picked most often and how often, or that
         *         nobody got the question wrong yet
         */
        static String mistakeLine(QuestionStats.Result result) {
            String mistake = commonMistake(result);
            return mistake.isEmpty() ? Assets.Texts.get("stats.noMistake") : mistake;
        }

        @Override
        public accessibility.AccessibleContext getAccessibleContext() {
            if (accessibleContext == null) {
                accessibleContext = new AccessibleJComponent() {
                };
            }
            return accessibleContext;
        }

        @Override
        public Dimension getPreferredSize() {
            return isPreferredSizeSet() ? super.getPreferredSize() : new Dimension(WIDTH, 300);
        }

        /**
         * Draws a text on up to the given number of lines, broken between words; the last line ends with "…" if the
         * text is longer.
         *
         * @return the y under the last line
         */
        static double drawLines(Graphics2D g2, String text, double x, double y, double width, int lines,
                                        boolean leftToRight) {
            FontMetrics fm = g2.getFontMetrics();
            String[] words = text.split(" ");
            int word = 0;
            for (int line = 0; line < lines && word < words.length; line++) {
                StringBuilder row = new StringBuilder(words[word++]);
                while (word < words.length && fm.stringWidth(row + " " + words[word]) <= width) {
                    row.append(' ').append(words[word++]);
                }
                String drawn = row.toString();
                if (line == lines - 1 && word < words.length) {
                    drawn = Theme.Fonts.shortened(fm, drawn + " " + words[word], width);
                } else if (fm.stringWidth(drawn) > width) {
                    drawn = Theme.Fonts.shortened(fm, drawn, width);
                }
                y += fm.getHeight();
                g2.drawString(drawn, (float) (leftToRight ? x : x + width - fm.stringWidth(drawn)),
                        (float) (y - fm.getDescent()));
            }
            return y;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (soft) {
                StatsLook.paintCard(g2, this, result, getWidth(), getHeight());
                g2.dispose();
                return;
            }
            Color ink = Theme.Comic.inkColor();
            boolean leftToRight = getComponentOrientation().isLeftToRight();
            double w = getWidth() - 7;
            double h = getHeight() - 7;
            // A white card with a dark frame and a hard shadow.
            g2.setColor(ink);
            g2.fill(new awt.geom.RoundRectangle2D.Double(6, 6, w, h, 18, 18));
            g2.setColor(Keys.face());
            g2.fill(new awt.geom.RoundRectangle2D.Double(1, 1, w, h, 18, 18));
            g2.setColor(ink);
            g2.setStroke(new BasicStroke(2.5f));
            g2.draw(new awt.geom.RoundRectangle2D.Double(1, 1, w, h, 18, 18));
            double x = 14;
            double width = w - 26;
            if (result == null) {
                g2.setFont(Theme.Fonts.baseFont(15, true));
                g2.setColor(Theme.textMuted());
                drawLines(g2, Assets.Texts.get("stats.none"), x, 14, width, 3, leftToRight);
                g2.dispose();
                return;
            }
            Question question = Assets.Texts.question(result.question());
            g2.setFont(Theme.Fonts.baseFont(15, true));
            g2.setColor(Keys.text());
            double y = drawLines(g2, "#" + result.question().id() + "  " + question.text(), x, 8, width, 2,
                    leftToRight) + 6;

            // The four answers on keys with their letters; the bar is the share of all answers that picked it.
            int total = Math.max(1, result.answered());
            int correct = question.correctIndex();
            for (int i = 0; i < question.answers().size(); i++) {
                boolean right = i == correct;
                int picked = result.picks().get(i);
                awt.geom.RoundRectangle2D key = new awt.geom.RoundRectangle2D.Double(x, y, width, 30, 14, 14);
                g2.setColor(Theme.mix(right ? RIGHT : WRONG, Keys.face(), right ? 0.22 : picked > 0 ? 0.12 : 0.0));
                g2.fill(key);
                Shape clip = g2.getClip();
                g2.clip(key);
                double part = width * picked / total;
                g2.setColor(Theme.mix(right ? RIGHT : WRONG, Keys.face(), 0.45));
                g2.fill(new awt.geom.Rectangle2D.Double(leftToRight ? x : x + width - part, y + 25, part, 5));
                g2.setClip(clip);
                g2.setColor(right ? Theme.mix(RIGHT, ink, 0.6) : ink);
                g2.setStroke(new BasicStroke(right ? 2.4f : 1.6f));
                g2.draw(key);
                g2.setFont(Theme.Fonts.baseFont(14, true));
                FontMetrics fm = g2.getFontMetrics();
                String letter = String.valueOf((char) ('A' + i));
                String times = Assets.Texts.get("stats.times", picked).replace("\u200f", "");
                double base = y + 19;
                g2.setColor(Keys.text());
                g2.drawString(letter, (float) (leftToRight ? x + 10 : x + width - 10 - fm.stringWidth(letter)),
                        (float) base);
                g2.drawString(times, (float) (leftToRight ? x + width - 10 - fm.stringWidth(times) : x + 10),
                        (float) base);
                g2.setFont(Theme.Fonts.baseFont(14, false));
                FontMetrics am = g2.getFontMetrics();
                String answer = Theme.Fonts.shortened(am, question.answers().get(i),
                        width - 54 - fm.stringWidth(times));
                g2.drawString(answer, (float) (leftToRight ? x + 30 : x + width - 30 - am.stringWidth(answer)),
                        (float) base);
                y += 35;
            }

            // The comic strip of the most common mistake: a slanted yellow label, and the mistake on a pink panel.
            y += 4;
            awt.geom.RoundRectangle2D strip = new awt.geom.RoundRectangle2D.Double(x, y + 10, width,
                    Math.max(46, h - y - 20), 12, 12);
            boolean none = commonMistake(result).isEmpty();
            g2.setColor(Theme.mix(none ? RIGHT : WRONG, Keys.face(), 0.16));
            g2.fill(strip);
            g2.setColor(ink);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(strip);
            String label = Assets.Texts.get("stats.mistakeTitle");
            g2.setFont(Theme.Fonts.comicFont(14f, label));
            FontMetrics lm = g2.getFontMetrics();
            double labelWidth = lm.stringWidth(label) + 18;
            double labelX = leftToRight ? x + 10 : x + width - 10 - labelWidth;
            awt.geom.Path2D tag = new awt.geom.Path2D.Double();
            tag.moveTo(labelX + 5, y);
            tag.lineTo(labelX + labelWidth, y + 2);
            tag.lineTo(labelX + labelWidth - 5, y + 21);
            tag.lineTo(labelX, y + 19);
            tag.closePath();
            g2.setColor(Theme.pantherGold());
            g2.fill(tag);
            g2.setColor(ink);
            g2.draw(tag);
            g2.drawString(label, (float) (labelX + 9), (float) (y + 16));
            g2.setFont(Theme.Fonts.baseFont(14, true));
            g2.setColor(Keys.text());
            drawLines(g2, mistakeLine(result), x + 10, y + 24, width - 20, 2, leftToRight);
            g2.dispose();
        }
    }

    /**
     * Paints a thin bar from the side where reading starts, rounded at its end, on a faint track.
     */
    private static void paintBar(Graphics2D g2, double x, double y, double width, double height, int percent, boolean ltr) {
        g2.setColor(Theme.mix(BAR, Theme.surfaceHighlight(), 0.16));
        g2.fill(new Rectangle2D.Double(x, y, width, height));
        double w = width * percent / 100.0;
        if (w <= 0) {
            return;
        }
        double r = Math.min(4, w);
        Path2D bar = new Path2D.Double();
        double from = ltr ? x : x + width;
        double side = ltr ? 1 : -1;
        double end = from + side * w;
        bar.moveTo(from, y);
        bar.lineTo(end - side * r, y);
        bar.quadTo(end, y, end, y + r);
        bar.lineTo(end, y + height - r);
        bar.quadTo(end, y + height, end - side * r, y + height);
        bar.lineTo(from, y + height);
        bar.closePath();
        g2.setColor(BAR);
        g2.fill(bar);
    }

    /**
     * The share of right answers of a question: the number, and a thin bar next to it.
     */
    private static final class ShareCell extends DefaultTableCellRenderer {

        private int share;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row,
                                                       int column) {
            super.getTableCellRendererComponent(t, "", false, false, row, column);
            share = value instanceof Integer i ? i : 0;
            setComponentOrientation(t.getComponentOrientation());
            getAccessibleContext().setAccessibleName(percent(share));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean ltr = getComponentOrientation().isLeftToRight();
            int label = 54;
            double width = getWidth() - label - 22;
            g2.setFont(Theme.Fonts.baseFont(16, true));
            g2.setColor(Theme.text());
            FontMetrics fm = g2.getFontMetrics();
            String text = percent(share);
            g2.drawString(text, ltr ? 8 + label - 8 - fm.stringWidth(text) : getWidth() - 8 - label + 8,
                    (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            paintBar(g2, ltr ? label + 10 : 12, getHeight() / 2.0 - 6, width, 12, share, ltr);
            g2.dispose();
        }
    }

    /**
     * A bar for every topic that was asked: the share of right answers, the weakest topic first. The number stands at
     * the end of each row, with how many answers it is made of.
     */
    private static final class TopicBars extends JPanel {

        private static final int ROW = 25;
        private static final int HEAD = 26;
        private final List<Map.Entry<Question.Topic, QuestionStats.Total>> topics;
        /** {@code true} on a phone: no heading (the card has it), smaller words and a color for every topic. */
        private boolean phone;
        /** The colors of the bars on a phone, one topic after another, as on the approved stats screen. */
        private static final Color[] PHONE_BARS = {new Color(0x67E8F9), new Color(0xC4B5FD), new Color(0xF9A8D4),
                new Color(0xA5B4FC), new Color(0x86EFAC), new Color(0xFDE68A)};

        /**
         * Gives the bars the look of the approved stats screen on a phone.
         */
        void setPhone() {
            phone = true;
            setPreferredSize(new Dimension(100, 22 * topics.size()));
        }

        /**
         * @param totals the answers of every topic
         */
        TopicBars(Map<Question.Topic, QuestionStats.Total> totals) {
            setOpaque(false);
            topics = new ArrayList<>(totals.entrySet());
            topics.sort(Comparator.comparingInt(e -> e.getValue().percentRight()));
            setPreferredSize(new Dimension(600, HEAD + ROW * Question.Topic.values().length));
            StringBuilder name = new StringBuilder(Assets.Texts.get("stats.topics"));
            topics.forEach(e -> name.append(". ").append(Assets.Texts.topic(e.getKey())).append(' ')
                    .append(percent(e.getValue().percentRight())));
            getAccessibleContext().setAccessibleName(name.toString());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean ltr = getComponentOrientation().isLeftToRight();
            if (phone) {
                paintOnPhone(g2, ltr);
                g2.dispose();
                return;
            }
            g2.setFont(Theme.Fonts.baseFont(16, true));
            g2.setColor(Theme.text());
            FontMetrics fm = g2.getFontMetrics();
            String head = Assets.Texts.get("stats.topics");
            g2.drawString(head, ltr ? 0 : getWidth() - fm.stringWidth(head), fm.getAscent());
            g2.setFont(Theme.Fonts.baseFont(15, false));
            fm = g2.getFontMetrics();
            int names = 0;
            int values = 0;
            for (Map.Entry<Question.Topic, QuestionStats.Total> topic : topics) {
                names = Math.max(names, fm.stringWidth(Assets.Texts.topic(topic.getKey())));
                values = Math.max(values, fm.stringWidth(value(topic.getValue())));
            }
            double barWidth = Math.max(40, getWidth() - names - values - 28);
            int y = HEAD;
            for (Map.Entry<Question.Topic, QuestionStats.Total> topic : topics) {
                String name = Assets.Texts.topic(topic.getKey());
                String value = value(topic.getValue());
                int base = y + (ROW + fm.getAscent() - fm.getDescent()) / 2;
                g2.setColor(Theme.text());
                g2.drawString(name, ltr ? 0 : getWidth() - fm.stringWidth(name), base);
                g2.drawString(value, ltr ? getWidth() - values : values - fm.stringWidth(value), base);
                paintBar(g2, ltr ? names + 14 : values + 14, y + ROW / 2.0 - 6, barWidth, 12,
                        topic.getValue().percentRight(), ltr);
                y += ROW;
            }
            g2.dispose();
        }

        /**
         * @return the number at the end of a row, such as "64%  (25)"
         */
        private void paintOnPhone(Graphics2D g2, boolean ltr) {
            g2.setFont(Theme.Fonts.baseFont(12, true));
            FontMetrics fm = g2.getFontMetrics();
            int names = 0;
            int values = 0;
            for (Map.Entry<Question.Topic, QuestionStats.Total> topic : topics) {
                names = Math.max(names, fm.stringWidth(Assets.Texts.topic(topic.getKey())));
                values = Math.max(values, fm.stringWidth(value(topic.getValue())));
            }
            double barWidth = Math.max(30, getWidth() - names - values - 20);
            int y = 0;
            int row = 22;
            for (int i = 0; i < topics.size(); i++) {
                Map.Entry<Question.Topic, QuestionStats.Total> topic = topics.get(i);
                String name = Assets.Texts.topic(topic.getKey());
                String value = value(topic.getValue());
                int base = y + (row + fm.getAscent() - fm.getDescent()) / 2;
                g2.setColor(Theme.text());
                g2.drawString(name, ltr ? 0 : getWidth() - fm.stringWidth(name), base);
                g2.drawString(value, ltr ? getWidth() - values : values - fm.stringWidth(value), base);
                double x = ltr ? names + 10 : values + 10;
                double top = y + row / 2.0 - 4;
                g2.setColor(new Color(0xEDE9FE));
                g2.fill(new awt.geom.RoundRectangle2D.Double(x, top, barWidth, 8, 8, 8));
                double filled = barWidth * topic.getValue().percentRight() / 100.0;
                g2.setColor(PHONE_BARS[i % PHONE_BARS.length]);
                g2.fill(new awt.geom.RoundRectangle2D.Double(ltr ? x : x + barWidth - filled, top, filled, 8, 8,
                        8));
                y += row;
            }
        }

        private static String value(QuestionStats.Total total) {
            return Assets.Texts.directional(total.percentRight() + "%  (" + total.answered() + ")");
        }
    }
}
