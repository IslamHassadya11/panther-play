package view;

import model.*;

import swing.*;
import swing.table.*;
import awt.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.List; // java.util.List, not awt.List

/**
 * The game history screen (FR-57, FR-58): every finished game with all fields of the history file — game ID,
 * difficulty, the time it ended, the names from 1st to 4th place and the game duration, newest first. The Level
 * drop-down shows only the games of one level; the Sort-by drop-down (or a click on a column title) sorts the table.
 * Rows of the file that could not be read are skipped and counted (NFR-26). Only the logged-in admin sees Export,
 * which saves the history as a CSV file or an Excel workbook, and Import, which adds the games of such a file.
 */
public final class HistoryPanel extends Widgets.Background {

    /**
     * Receives the choices made on the game history screen.
     */
    public interface Listener {

        /**
         * Back was pressed.
         */
        void historyClosed();

        /**
         * Export was pressed: save the history as a CSV file or an Excel workbook.
         */
        void historyExportRequested();

        /**
         * Import was pressed (admin only): add the games of a CSV file or Excel workbook to the history.
         */
        void historyImportRequested();

        /**
         * New Game was pressed on the card that an empty history shows.
         */
        void historyNewGameRequested();
    }


    /** The orders of the Sort-by drop-down: column and direction. */
    private enum Sort {
        NEWEST(2, SortOrder.DESCENDING), OLDEST(2, SortOrder.ASCENDING), SHORTEST(7, SortOrder.ASCENDING),
        LONGEST(7, SortOrder.DESCENDING), LEVEL(1, SortOrder.ASCENDING), WINNER(3, SortOrder.ASCENDING);

        private final int column;
        private final SortOrder order;

        /**
         * @param column table column to sort by
         * @param order  ascending or descending
         */
        Sort(int column, SortOrder order) {
            this.column = column;
            this.order = order;
        }

        @Override
        public String toString() {
            return Assets.Texts.get("history.sort." + name());
        }
    }

    private final DefaultTableModel model = new DefaultTableModel(new Object[]{Assets.Texts.get("history.col.id"),
            Assets.Texts.get("history.col.level"), Assets.Texts.get("history.col.when"), placeName(1), placeName(2), placeName(3), placeName(4),
            Assets.Texts.get("history.col.duration")}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private final List<GameHistory.GameRecord> rows = new ArrayList<>();
    private final JComboBox<Object> levelFilter = new JComboBox<>();
    private final JComboBox<Sort> sortBy = new JComboBox<>(Sort.values());
    /** A soft blue for the Sort-by drop-down. */
    private static final Color SORT_BLUE = new Color(0x7EB6F2);
    /** How many games are shown, and how many of each level. */
    private final Decor.Counter counter = new Decor.Counter(table);
    private final JLabel summary = new JLabel(" ");
    private final Widgets.Button back = Widgets.PageLayout.backButton();
    private final Widgets.Button importFile = fileButton(Assets.Texts.get("history.import"), "icon_history",
            Theme.Brand.BLUE, Theme.Brand.CYAN);
    private final Widgets.Button exportFile = fileButton(Assets.Texts.get("history.export"), "icon_stats",
            Theme.Brand.PURPLE, Theme.Brand.PINK);
    private final Widgets.Button emptyNewGame = fileButton(Assets.Texts.get("menu.newGame"), "tile_dice",
            Theme.Brand.DEEP_PINK, Theme.Brand.PINK);
    private final JPanel emptyCard = emptyCard();

    /**
     * @param n a place 1–4
     * @return the column title, e.g. "1st place"
     */
    private static String placeName(int n) {
        return Assets.Texts.get("history.col.place", Assets.Texts.ordinal(n));
    }

    /**
     * Builds the screen; {@link #showRecords(GameHistory.ReadResult)} fills it.
     */
    /** The top of the computer screen: Back, and the card with the title and the tools. */
    private final JPanel north = new JPanel(new BorderLayout(0, 14));
    /** The table of the computer screen on its card. */
    private JPanel frame;
    /** The keys of the level filter. */
    private final List<Keys.Chip> levelKeys = new ArrayList<>();
    /** {@code true} while the screen is arranged for a phone held upright. */
    private boolean phone;
    /** The games as cards, one under the other, on a phone. */
    private final PhoneList phoneList = new PhoneList();

    public HistoryPanel() {
        super(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(26, 26, 20, 26));

        north.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout(0, 10));
        heading.setOpaque(false);
        heading.add(Widgets.PageLayout.backRow(back), BorderLayout.NORTH);
        importFile.setToolTipText(Assets.Texts.get("history.importTip"));
        exportFile.setToolTipText(Assets.Texts.get("history.exportTip"));
        importFile.setVisible(false);

        // The title and, under a stripe line, the filter, the sorting and the count, in one card as in Question
        // Management.
        JPanel card = new AdminHomePanel.PageCard();
        card.add(buildTitleRow(), BorderLayout.NORTH);
        card.add(buildTools(), BorderLayout.CENTER);
        // Room for the Settings gear that floats in the corner.
        JPanel room = new JPanel(new BorderLayout());
        room.setOpaque(false);
        room.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, Widgets.CORNER_ROOM));
        room.add(card);
        heading.add(room, BorderLayout.CENTER);
        north.add(heading, BorderLayout.NORTH);
        add(north, BorderLayout.NORTH);

        styleTable();
        // The table on a card of the game with the stripe along its top.
        frame = new Keys.StripedCard(new BorderLayout(), true, false, new Insets(4, 4, 4, 4));
        frame.add(new TableArea(Widgets.PageLayout.scrollPane(table), emptyCard));
        add(frame, BorderLayout.CENTER);

        summary.setFont(Theme.Fonts.SMALL);
        summary.setForeground(Theme.textMuted());
        add(summary, BorderLayout.SOUTH);
        Assets.Texts.applyOrientation(this);
    }

    /**
     * The title row: the history icon, the title in white comic letters with a pink and blue shadow, the line under
     * it, and Import and Export at the other end.
     */
    private JPanel buildTitleRow() {
        JPanel row = new JPanel(new BorderLayout(14, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(6, 8, 16, 8));
        row.add(new JLabel(Theme.iconOf("icon_history", 60)), BorderLayout.LINE_START);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        float start = Assets.Texts.language().isRightToLeft() ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT;
        JComponent title = new Decor.ComicTitle(Assets.Texts.get("history.title").toUpperCase(Locale.ROOT), 36f);
        title.setAlignmentX(start);
        JLabel line = new JLabel(Assets.Texts.get("history.subtitle"));
        line.setFont(Theme.Fonts.baseFont(16, true));
        line.setForeground(Theme.text());
        line.setBorder(BorderFactory.createEmptyBorder(8, 6, 0, 0));
        line.setAlignmentX(start);
        texts.add(title);
        texts.add(line);
        row.add(texts, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 6));
        buttons.setOpaque(false);
        buttons.add(importFile);
        buttons.add(exportFile);
        JPanel buttonsBox = new JPanel(new GridBagLayout());
        buttonsBox.setOpaque(false);
        buttonsBox.add(buttons);
        row.add(buttonsBox, BorderLayout.LINE_END);
        return row;
    }

    /**
     * The tools under the title: a key for all levels and one for each level (FR-58), the Sort-by drop-down, and how
     * many games are shown.
     */
    private JPanel buildTools() {
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        tools.setOpaque(false);
        tools.setBorder(BorderFactory.createEmptyBorder(26, 8, 4, 8));
        tools.add(Widgets.PageLayout.createCaption(Assets.Texts.get("history.filter")));
        levelFilter.addItem(Assets.Texts.get("history.allLevels"));
        for (Game.Level level : Game.Level.values()) {
            levelFilter.addItem(level);
        }
        // The levels are keys; the hidden drop-down behind them keeps the choice.
        ButtonGroup group = new ButtonGroup();
        List<Keys.Chip> keys = new ArrayList<>();
        for (int i = 0; i < levelFilter.getItemCount(); i++) {
            Object item = levelFilter.getItemAt(i);
            Keys.Chip key = item instanceof Game.Level level
                    ? new Keys.Chip(Assets.Texts.level(level), Theme.levelKey(level), Theme.levelKeySide(level))
                    : new Keys.Chip(String.valueOf(item), new Color(0xB98BFF), new Color(0x7C3AED));
            int index = i;
            key.addActionListener(e -> levelFilter.setSelectedIndex(index));
            group.add(key);
            keys.add(key);
            levelKeys.add(key);
            tools.add(key);
        }
        keys.get(0).setSelected(true);
        levelFilter.addActionListener(e -> {
            keys.get(Math.max(0, levelFilter.getSelectedIndex())).setSelected(true);
            applyFilter();
        });
        tools.add(Box.createHorizontalStrut(24));
        tools.add(Widgets.PageLayout.createCaption(Assets.Texts.get("history.sort")));
        AdminHomePanel.styleFilter(sortBy, SORT_BLUE);
        sortBy.addActionListener(e -> applySort((Sort) sortBy.getSelectedItem()));
        tools.add(AdminHomePanel.raised(sortBy, SORT_BLUE));
        if (sortBy.getAccessibleContext().getAccessibleChild(0) instanceof swing.plaf.basic.BasicComboPopup popup) {
            popup.setBorder(BorderFactory.createLineBorder(Theme.Comic.inkColor(), 2));
        }
        tools.add(Box.createHorizontalStrut(30));
        tools.add(counter);
        return tools;
    }

    /**
     * Shows the saved games, newest first (FR-57), and how many rows had to be skipped (NFR-26).
     *
     * @param records the games read from the history file
     */
    public void showRecords(GameHistory.ReadResult records) {
        rows.clear();
        rows.addAll(records.games());
        model.setRowCount(0);
        for (GameHistory.GameRecord r : records.games()) {
            Object[] cells = new Object[8];
            cells[0] = r.gameId();
            cells[1] = r.level();
            cells[2] = r.finishedAt();
            for (int place = 0; place < 4; place++) {
                cells[3 + place] = place < r.placeNames().size() ? r.placeNames().get(place) : "";
            }
            cells[7] = r.duration();
            model.addRow(cells);
        }
        levelFilter.setSelectedIndex(0);
        sortBy.setSelectedItem(Sort.NEWEST);
        applySort(Sort.NEWEST);
        applyFilter();
        emptyCard.setVisible(records.games().isEmpty());
        if (records.games().isEmpty()) {
            summary.setText(" ");
        } else if (records.unreadableRows() > 0) {
            summary.setForeground(Theme.warning());
            summary.setText(Assets.Texts.get("history.skipped", records.unreadableRows()));
        } else {
            summary.setText(" ");
        }
    }

    /**
     * Explains that the history file cannot be read.
     */
    public void showReadError() {
        rows.clear();
        model.setRowCount(0);
        emptyCard.setVisible(false);
        counter.repaint();
        summary.setForeground(Theme.error());
        summary.setText(Assets.Texts.get("game.historyUnreadable") + " " + Assets.Texts.get("game.historyUnreadableFix"));
    }

    /**
     * Connects the screen to its controller.
     *
     * @param listener receives what the user does on this screen
     */
    public void setListener(Listener listener) {
        setOnBack(listener::historyClosed);
        importFile.addActionListener(e -> listener.historyImportRequested());
        exportFile.addActionListener(e -> listener.historyExportRequested());
        emptyNewGame.addActionListener(e -> listener.historyNewGameRequested());
    }

    /**
     * Import and Export are tools of the administrator, so only the logged-in admin sees them.
     *
     * @param admin {@code true} for the logged-in admin
     */
    public void setAdmin(boolean admin) {
        importFile.setVisible(admin);
        exportFile.setVisible(admin);
        revalidate();
        repaint();
    }

    /**
     * A gradient pill button with an icon, like the buttons of Question Management.
     */
    private static Widgets.Button fileButton(String text, String icon, Color from, Color to) {
        Widgets.Button button = new Widgets.Button(text, from, true);
        button.setGradient(from, to);
        button.setIconName(icon);
        button.setFont(Theme.Fonts.baseFont(18, true));
        button.setBorder(BorderFactory.createEmptyBorder(10, 22, 10, 22));
        return button;
    }

    /**
     * The card in the middle of an empty history: the quiz master panther, "NO GAMES YET!", one line and New Game.
     * The empty table stays visible behind it.
     */
    private JPanel emptyCard() {
        Widgets.GlowCard card = new Widgets.GlowCard(new GridBagLayout(), 70);
        card.setBorder(BorderFactory.createEmptyBorder(22, 40, 26, 40));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.anchor = GridBagConstraints.CENTER;
        card.add(new JLabel(Theme.iconOf("quiz_master", 120)), c);
        String title = Assets.Texts.get("history.emptyTitle");
        JLabel heading = new JLabel(title, SwingConstants.CENTER);
        heading.setFont(Theme.Fonts.comicFont(40, title));
        heading.setForeground(Theme.Brand.DEEP_PINK);
        c.insets = new Insets(6, 0, 4, 0);
        card.add(heading, c);
        card.add(new Widgets.Paragraph(Assets.Texts.get("history.emptyLine"), Theme.Fonts.baseFont(18, false),
                Theme.text(), 380).setCentered(true), c);
        c.insets = new Insets(14, 0, 0, 0);
        card.add(emptyNewGame, c);
        card.setVisible(false);
        return card;
    }

    /**
     * The table with the empty-history card on top of it, in the middle.
     */
    private static final class TableArea extends JPanel {

        private final Component table;
        private final Component card;

        /**
         * @param table the scroll pane of the table
         * @param card  the card shown over it when there are no games
         */
        TableArea(Component table, Component card) {
            super(null);
            this.table = table;
            this.card = card;
            setOpaque(false);
            add(card);
            add(table);
        }

        @Override
        public void doLayout() {
            table.setBounds(0, 0, getWidth(), getHeight());
            Dimension size = card.getPreferredSize();
            int w = Math.min(size.width, getWidth());
            int h = Math.min(size.height, getHeight());
            card.setBounds((getWidth() - w) / 2, (getHeight() - h) / 2, w, h);
        }

        @Override
        public Dimension getPreferredSize() {
            return table.getPreferredSize();
        }

        @Override
        public boolean isOptimizedDrawingEnabled() {
            return false;
        }
    }

    /**
     * @param handler called when Back is pressed
     */
    private void setOnBack(Runnable handler) {
        back.addActionListener(e -> handler.run());
    }

    /**
     * Look of the table and how each column is shown and sorted (FR-58).
     */
    private void styleTable() {
        table.setRowSorter(sorter);
        sorter.setComparator(0, Comparator.comparingInt(o -> (Integer) o));
        sorter.setComparator(1, Comparator.comparing(o -> (Game.Level) o));
        sorter.setComparator(2, Comparator.comparing(o -> (LocalDateTime) o));
        sorter.setComparator(7, Comparator.comparing(o -> (Duration) o));
        for (int place = 3; place <= 6; place++) {
            sorter.setComparator(place, Comparator.comparing(Object::toString, String.CASE_INSENSITIVE_ORDER));
        }
        sorter.setSortsOnUpdates(true);
        Widgets.PageLayout.styleTable(table);
        table.getTableHeader().setToolTipText(Assets.Texts.get("admin.sortHint"));
        // Light striped rows: the game number in comic letters, the level on a pill, a medal before each name.
        Decor.HistoryCell cells = new Decor.HistoryCell();
        for (int i = 0; i < model.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(cells);
        }
        table.getTableHeader().setDefaultRenderer(
                new AdminHomePanel.HeaderCell(table.getTableHeader().getDefaultRenderer()));
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setRowHeight(44);
        table.setFillsViewportHeight(true);
        table.setBackground(Decor.face());
        int[] widths = {90, 110, 200, 140, 140, 140, 140, 110};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    /**
     * Sorts the table by one of the Sort-by choices.
     */
    private void applySort(Sort sort) {
        if (sort != null) {
            sorter.setSortKeys(List.of(new RowSorter.SortKey(sort.column, sort.order)));
        }
    }

    /**
     * Shows only the games of the chosen level (FR-58); the counter shows how many are left.
     */
    private void applyFilter() {
        Object level = levelFilter.getSelectedItem();
        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                return !(level instanceof Game.Level l) || rows.get(entry.getIdentifier()).level() == l;
            }
        });
        counter.repaint();
        phoneList.refresh();
    }

    /**
     * Arranges the screen again when the window becomes the shape of a phone held upright or stops being one.
     */
    @Override
    public void doLayout() {
        boolean forPhone = Theme.Phone.upright(this);
        if (forPhone != phone) {
            arrange(forPhone);
        }
        super.doLayout();
    }

    /**
     * Arranges the screen: on a computer the card with the title and the tools over the table; on a phone held
     * upright, as in the approved phone screen, the back key, the title, the level filter as pills, and every game as a
     * card one under the other (the admin's import and export keys under the filter).
     *
     * @param forPhone {@code true} for a phone held upright
     */
    private void arrange(boolean forPhone) {
        phone = forPhone;
        removeAll();
        back.setPhoneLook(forPhone ? Keys.PhoneLook.TAG : null, Keys.PhoneLook.BLUE);
        for (int i = 0; i < levelKeys.size(); i++) {
            Object item = levelFilter.getItemAt(i);
            levelKeys.get(i).setPhoneLook(!forPhone ? null : item instanceof Game.Level level ? switch (level) {
                case EASY -> Keys.PhoneLook.EASY;
                case MEDIUM -> Keys.PhoneLook.MEDIUM;
                case HARD -> Keys.PhoneLook.HARD;
            } : Keys.PhoneLook.LILAC);
        }
        importFile.setPhoneLook(forPhone ? Keys.PhoneLook.SMALL : null, Keys.PhoneLook.BLUE);
        exportFile.setPhoneLook(forPhone ? Keys.PhoneLook.SMALL : null, Keys.PhoneLook.PURPLE);
        if (!forPhone) {
            setLayout(new BorderLayout(0, 14));
            setBorder(BorderFactory.createEmptyBorder(26, 26, 20, 26));
            JPanel heading = (JPanel) north.getComponent(0);
            heading.add(Widgets.PageLayout.backRow(back), BorderLayout.NORTH);
            reattachTools();
            frame.removeAll();
            frame.add(new TableArea(Widgets.PageLayout.scrollPane(table), emptyCard));
            add(north, BorderLayout.NORTH);
            add(frame, BorderLayout.CENTER);
            add(summary, BorderLayout.SOUTH);
            revalidate();
            repaint();
            return;
        }
        setLayout(new GridBagLayout());
        int side = Theme.Phone.SIDE;
        setBorder(BorderFactory.createEmptyBorder(Theme.Phone.TOP + 1, side, Theme.Phone.BOTTOM, side));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.anchor = GridBagConstraints.LINE_START;
        add(back, c);
        c.anchor = GridBagConstraints.CENTER;
        c.insets = new Insets(14, 0, 0, 0);
        // The head of the computer's page: its picture, the title, the line under it and the neon line.
        c.fill = GridBagConstraints.HORIZONTAL;
        add(Decor.phoneHeaderCard(Theme.iconOf("icon_history", 36), Assets.Texts.get("history.title"),
                Assets.Texts.get("history.subtitle")), c);
        c.fill = GridBagConstraints.NONE;
        JPanel pills = new JPanel(new Widgets.WrapLayout(FlowLayout.CENTER, 6, 4)) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(100, super.getPreferredSize().height);
            }
        };
        pills.setOpaque(false);
        levelKeys.forEach(pills::add);
        c.fill = GridBagConstraints.HORIZONTAL;
        add(pills, c);
        // As on the computer: Sort by, with a drop-down in the look of the other phone drop-downs. It shares its
        // choices with the drop-down of the computer, so both always show the same order.
        AdminHomePanel.FilterBox<Sort> phoneSort = new AdminHomePanel.FilterBox<>(sortBy.getModel());
        AdminHomePanel.styleFilter(phoneSort, SORT_BLUE);
        phoneSort.setFont(Theme.Fonts.baseFont(13, true));
        phoneSort.setPreferredSize(new Dimension(200, 32));
        JPanel sortRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        sortRow.setOpaque(false);
        JLabel sortCaption = new JLabel(Assets.Texts.get("history.sort"));
        sortCaption.setFont(Theme.Fonts.baseFont(13, true));
        sortCaption.setForeground(Keys.dark() ? Theme.textMuted() : Keys.PhoneLook.LABEL);
        sortRow.add(sortCaption);
        sortRow.add(AdminHomePanel.raised(phoneSort, SORT_BLUE));
        c.insets = new Insets(8, 0, 0, 0);
        add(sortRow, c);
        c.insets = new Insets(14, 0, 0, 0);
        if (importFile.isVisible() || exportFile.isVisible()) {
            JPanel files = new JPanel(new GridLayout(1, 0, 10, 0));
            files.setOpaque(false);
            files.add(importFile);
            files.add(exportFile);
            add(files, c);
        }
        JScrollPane list = new JScrollPane(phoneList, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        // The scroll bar in the look of the game.
        Decor.RibbonScrollBar.on(list);
        list.setBorder(BorderFactory.createEmptyBorder());
        list.setOpaque(false);
        list.getViewport().setOpaque(false);
        list.getVerticalScrollBar().setUnitIncrement(24);
        list.setPreferredSize(new Dimension(100, 100));
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        JPanel listArea = new JPanel(new BorderLayout());
        listArea.setOpaque(false);
        listArea.add(new TableArea(list, emptyCard), BorderLayout.CENTER);
        add(listArea, c);
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(6, 0, 0, 0);
        add(summary, c);
        phoneList.refresh();
        Assets.Texts.applyOrientation(this);
        revalidate();
        repaint();
    }

    /**
     * Puts the level keys back into the tools of the computer card, in their order, before the sorting.
     */
    private void reattachTools() {
        JPanel card = (JPanel) ((JPanel) ((JPanel) north.getComponent(0)).getComponent(1)).getComponent(0);
        JPanel tools = (JPanel) ((BorderLayout) card.getLayout()).getLayoutComponent(BorderLayout.CENTER);
        JPanel titleRow = (JPanel) ((BorderLayout) card.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        for (int i = 0; i < levelKeys.size(); i++) {
            tools.add(levelKeys.get(i), 1 + i);
        }
        JPanel buttonsBox = (JPanel) ((BorderLayout) titleRow.getLayout()).getLayoutComponent(BorderLayout.LINE_END);
        JPanel buttons = (JPanel) buttonsBox.getComponent(0);
        buttons.add(importFile);
        buttons.add(exportFile);
    }

    /**
     * The games of the phone screen, as in the approved phone screen: one white card for every game in the order and
     * with the filter of the table, its level on a pill, when it was played and how long it took, and the winner with
     * the other players.
     */
    private final class PhoneList extends JComponent implements Scrollable {

        /** The height of a card with its shadow, and the room between two cards. */
        private static final int CARD = 92;
        private static final int GAP = 14;

        PhoneList() {
            setOpaque(false);
        }

        /**
         * Measures the list again after the table changed.
         */
        void refresh() {
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            int count = table.getRowCount();
            return new Dimension(100, count == 0 ? 0 : count * CARD + (count - 1) * GAP + 6);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return CARD + GAP;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return visible.height;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            java.time.format.DateTimeFormatter when = java.time.format.DateTimeFormatter.ofPattern("dd/MM \u00B7 HH:mm");
            for (int view = 0; view < table.getRowCount(); view++) {
                GameHistory.GameRecord game = rows.get(table.convertRowIndexToModel(view));
                int y = view * (CARD + GAP);
                Graphics2D card = (Graphics2D) g2.create();
                card.translate(0, y);
                Keys.paintPhoneCard(card, w, CARD);
                // As on the computer: the game number first, then the level on its pill.
                String number = "#" + game.gameId();
                Font numberFont = Theme.Fonts.comicFont(20f, number);
                FontMetrics numberMetrics = card.getFontMetrics(numberFont);
                int numberW = numberMetrics.stringWidth(number) + 10;
                String level = Assets.Texts.level(game.level());
                Font pillFont = Theme.Fonts.baseFont(14, true);
                FontMetrics pm = card.getFontMetrics(pillFont);
                int pillW = pm.stringWidth(level) + 24 + 5;
                int pillH = pm.getHeight() + 8 + 5;
                card.setFont(numberFont);
                card.setColor(Theme.text());
                card.drawString(number, (float) Widgets.startX(this, 14, numberW - 10),
                        12 + pillH / 2f + (numberMetrics.getAscent() - numberMetrics.getDescent()) / 2f - 1);
                Graphics2D pill = (Graphics2D) card.create();
                pill.translate(Widgets.startX(this, 14 + numberW, pillW), 12);
                Keys.PhoneLook.paintPill(pill, pillW, pillH + 2, true, switch (game.level()) {
                    case EASY -> Keys.PhoneLook.EASY;
                    case MEDIUM -> Keys.PhoneLook.MEDIUM;
                    case HARD -> Keys.PhoneLook.HARD;
                }, true);
                pill.setFont(pillFont);
                pill.setColor(Theme.Brand.INK);
                pill.drawString(level, 13, (pillH - 2) / 2 + (pm.getAscent() - pm.getDescent()) / 2 + 1);
                pill.dispose();
                // When, and how long with the clock, at the other end.
                String length = Assets.Texts.formatDuration(game.duration());
                String lengthOnly = length.startsWith("00:") ? length.substring(3) : length;
                String date = game.finishedAt().format(when);
                card.setFont(Theme.Fonts.baseFont(12, false));
                FontMetrics fm = card.getFontMetrics();
                card.setColor(Keys.dark() ? Theme.textMuted() : Keys.PhoneLook.LABEL);
                float factsY = 12 + pillH / 2f + 4;
                double lengthX = w - 14 - fm.stringWidth(lengthOnly);
                double clockX = lengthX - 4 - 14;
                double dateX = clockX - 10 - fm.stringWidth(date);
                card.drawString(lengthOnly, (float) Widgets.startX(this, lengthX, fm.stringWidth(lengthOnly)), factsY);
                card.drawString(date, (float) Widgets.startX(this, dateX, fm.stringWidth(date)), factsY);
                Icon clock = Theme.iconOf("icon_history", 14);
                if (clock != null) {
                    clock.paintIcon(this, card, (int) Widgets.startX(this, clockX, 14), (int) (factsY - 11));
                }
                // As on the computer: every player with the medal of their place.
                List<String> names = game.placeNames();
                Font bold = Theme.Fonts.baseFont(14, true);
                FontMetrics bm = card.getFontMetrics(bold);
                int line = 12 + pillH + 22;
                double x = 14;
                double d = 20;
                Color[] medals = {new Color(0xFFD23F), new Color(0xD6DCE5), new Color(0xF59E5B), new Color(0xEDE9FE)};
                for (int place = 0; place < names.size() && place < medals.length; place++) {
                    String name = names.get(place);
                    double width = d + 5 + bm.stringWidth(name);
                    if (x + width > w - 14) {
                        break;
                    }
                    double at = Widgets.startX(this, x, width);
                    boolean ltr = getComponentOrientation().isLeftToRight();
                    double mx = ltr ? at : at + width - d;
                    awt.geom.Ellipse2D medal = new awt.geom.Ellipse2D.Double(mx, line - d / 2 - 5, d, d);
                    card.setColor(medals[place]);
                    card.fill(medal);
                    card.setColor(Theme.Comic.inkColor());
                    card.setStroke(new BasicStroke(1.6f));
                    card.draw(medal);
                    String placeNumber = String.valueOf(place + 1);
                    Font n = Theme.Fonts.comicFont(13f, placeNumber);
                    FontMetrics nm = card.getFontMetrics(n);
                    card.setFont(n);
                    card.setColor(new Color(0x1E1B3A));
                    card.drawString(placeNumber, (float) (mx + (d - nm.stringWidth(placeNumber)) / 2),
                            (float) (line - 5 + (nm.getAscent() - nm.getDescent()) / 2.0));
                    card.setFont(bold);
                    card.setColor(Theme.text());
                    card.drawString(Assets.Texts.directional(name), (float) (ltr ? at + d + 5 : at),
                            (float) (line - 5 + (bm.getAscent() - bm.getDescent()) / 2.0));
                    x += width + 12;
                }
                card.dispose();
            }
            g2.dispose();
        }
    }
}
