package view;

import model.Security;

import swing.*;
import awt.*;
import java.util.Arrays;
import java.util.List; // java.util.List, not awt.List
import java.util.Locale;

/**
 * Edit Profile (FR-62), opened from MANAGE on the main menu by the logged-in admin: the admin can change the username,
 * the password or both. The current password is always needed; a new password is typed twice, and leaving both
 * new-password fields empty keeps the password. Passwords are handed to the controller as {@code char[]} and the
 * fields are cleared at once. The card has the same colored band, logo and comic letters as the login screen, and Back
 * sits in the top corner like on every screen.
 */
public final class ProfilePanel extends Widgets.Background {

    /**
     * Receives what happens on Edit Profile. The password arrays should be wiped after use.
     */
    public interface Listener {

        /**
         * Save was pressed.
         *
         * @param username    the username to have from now on
         * @param current     the current password
         * @param newPassword the new password, or empty to keep the password
         * @param repeat      the new password again
         */
        void profileSaveRequested(String username, char[] current, char[] newPassword, char[] repeat);

        /**
         * Back was pressed.
         */
        void profileClosed();
    }

    private static final Color BLUE = Theme.Brand.BLUE;
    private static final Color PINK = Theme.Brand.PINK;

    private final Widgets.TextField username = new Widgets.TextField(20, Assets.Texts.get("login.username"));
    private final Widgets.PasswordField current = new Widgets.PasswordField(20, Assets.Texts.get("profile.current"));
    private final Widgets.PasswordField newPassword = new Widgets.PasswordField(20, Assets.Texts.get("profile.new"));
    private final Widgets.PasswordField repeat = new Widgets.PasswordField(20, Assets.Texts.get("profile.repeat"));
    private final AbstractButton showPasswordButton = new Keys.Chip(Assets.Texts.get("login.show"),
            new Color(0x7DD3FC), new Color(0x0284C7));
    private final Widgets.Paragraph message = new Widgets.Paragraph(" ", Theme.Fonts.BASE, Theme.text(), 440);
    private final Widgets.Button save = new Widgets.Button(Assets.Texts.get("profile.save"), PINK, true);
    private final Widgets.Button back = Widgets.PageLayout.backButton();
    /** {@code true} while the passwords are shown in plain text. */
    private boolean revealed;

    /**
     * Builds the screen.
     */
    public ProfilePanel() {
        super(new GridBagLayout());
        showPasswordButton.setFocusable(false);
        showPasswordButton.setToolTipText(Assets.Texts.get("login.showTip"));
        showPasswordButton.addActionListener(e -> setRevealed(!revealed));
        message.setFont(Theme.Fonts.BASE);
        arrange(false);
        username.addActionListener(e -> current.requestFocusInWindow());
        current.addActionListener(e -> newPassword.requestFocusInWindow());
        newPassword.addActionListener(e -> repeat.requestFocusInWindow());
        repeat.addActionListener(e -> save.doClick());
        Assets.Texts.applyOrientation(this);
    }

    /** {@code true} while the screen is arranged for a phone held upright. */
    private boolean phone;

    /**
     * On a phone the screen is as wide as the window, whatever its fields would like.
     */
    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return phone ? new Dimension(300, size.height) : size;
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
     * Arranges the screen: on a computer the card in the middle; on a phone held upright, as in the approved phone
     * screen, the back key, the title, the fields under their small captions in a white card, and SAVE along the
     * bottom.
     *
     * @param forPhone {@code true} for a phone held upright
     */
    private void arrange(boolean forPhone) {
        phone = forPhone;
        removeAll();
        back.setPhoneLook(forPhone ? Keys.PhoneLook.TAG : null, Keys.PhoneLook.BLUE);
        save.setPhoneLook(forPhone ? Keys.PhoneLook.BIG : null, Keys.PhoneLook.PINK);
        for (swing.text.JTextComponent field : List.of(username, current, newPassword, repeat)) {
            Widgets.TextField.setPhoneLook(field, forPhone ? 10 : 0, 9, 12, 15f);
            ((JTextField) field).setColumns(forPhone ? 8 : 20);
        }
        ((Keys.Chip) showPasswordButton).setPhoneLook(forPhone ? new Color(0xBAE6FD) : null);
        message.setFlexible(forPhone);
        if (forPhone) {
            buildForPhone();
        } else {
            buildForComputer();
        }
        Assets.Texts.applyOrientation(this);
        revalidate();
        repaint();
    }

    /**
     * The screen on a phone held upright.
     */
    private void buildForPhone() {
        int side = Theme.Phone.SIDE;
        setBorder(BorderFactory.createEmptyBorder(Theme.Phone.TOP + 1, side, Theme.Phone.BOTTOM, side));
        JPanel card = new Keys.PhoneCard(new GridBagLayout());
        GridBagConstraints f = new GridBagConstraints();
        f.gridx = 0;
        f.weightx = 1;
        f.fill = GridBagConstraints.HORIZONTAL;
        // As on the computer: what the page does, in the box with the (i) sign.
        f.insets = new Insets(0, 0, 12, 0);
        card.add(new Decor.InfoBox(Assets.Texts.get("profile.intro"), new Color(0xFF4FB8)), f);
        Object[][] fields = {{"profile.usernameCaption", username}, {"profile.currentCaption", current},
                {"profile.newCaption", newPassword}, {"profile.repeatCaption", repeat}};
        for (int i = 0; i < fields.length; i++) {
            f.insets = new Insets(i == 0 ? 0 : 14, 0, 6, 0);
            card.add(Keys.phoneCaption(Assets.Texts.get((String) fields[i][0])), f);
            f.insets = new Insets(0, 0, 0, 0);
            JComponent field = (JComponent) fields[i][1];
            if (field == current) {
                JPanel row = new JPanel(new BorderLayout(8, 0));
                row.setOpaque(false);
                row.add(current, BorderLayout.CENTER);
                row.add(showPasswordButton, BorderLayout.LINE_END);
                card.add(row, f);
            } else {
                card.add(field, f);
            }
        }
        Widgets.Paragraph rules = new Widgets.Paragraph(Assets.Texts.get("profile.rules", Security.PASSWORD_MIN,
                Security.USERNAME_MIN, Security.USERNAME_MAX), Theme.Fonts.baseFont(12, false),
                Keys.dark() ? Theme.textMuted() : Keys.PhoneLook.LABEL, 290);
        rules.setFlexible(true);
        f.insets = new Insets(10, 0, 0, 0);
        card.add(rules, f);
        card.add(message, f);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.anchor = GridBagConstraints.LINE_START;
        add(back, c);
        c.anchor = GridBagConstraints.CENTER;
        c.insets = new Insets(14, 0, 0, 0);
        Decor.ComicTitle title = new Decor.ComicTitle(Assets.Texts.get("profile.title").toUpperCase(Locale.ROOT), 32f);
        title.setPhoneLook(true);
        add(title, c);
        // The admin's panther, as in the approved phone screen: a picture only.
        JLabel panther = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                double size = Math.min(getWidth(), getHeight()) - 8;
                double cx = getWidth() / 2.0;
                double cy = getHeight() / 2.0;
                g2.setColor(Theme.success());
                g2.fill(new awt.geom.Ellipse2D.Double(cx - size / 2 - 4, cy - size / 2 - 4, size + 8, size + 8));
                g2.setColor(Theme.Brand.INK);
                g2.fill(new awt.geom.Ellipse2D.Double(cx - size / 2, cy - size / 2, size, size));
                Theme.Panther.paintAvatar(g2, cx, cy, size - 4, new Color(0x22C55E), 0);
                g2.dispose();
            }
        };
        panther.setPreferredSize(new Dimension(80, 80));
        panther.getAccessibleContext().setAccessibleName(Assets.Texts.get("profile.title"));
        c.insets = new Insets(10, 0, 0, 0);
        add(panther, c);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(Theme.Phone.GAP, 0, 0, 0);
        add(card, c);
        c.weighty = 1;
        add(Box.createGlue(), c);
        c.weighty = 0;
        c.insets = new Insets(Theme.Phone.GAP, 0, 0, 0);
        save.setPreferredSize(null);
        add(save, c);
    }

    /**
     * The screen on a computer: one card in the middle with the back key in the corner.
     */
    private void buildForComputer() {
        setBorder(null);
        JPanel card = new Widgets.GlowCard(new GridBagLayout(), 112);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.insets = new Insets(4, 0, 4, 0);
        card.add(new Widgets.Logo(86), c);
        c.gridy++;
        card.add(new Decor.ComicTitle(Assets.Texts.get("profile.title").toUpperCase(Locale.ROOT), 36f), c);
        c.gridy++;
        c.fill = GridBagConstraints.HORIZONTAL;
        card.add(new Decor.InfoBox(Assets.Texts.get("profile.intro"), PINK), c);

        addField(card, c, Assets.Texts.get("profile.usernameCaption"), BLUE, username, 8);
        JPanel currentRow = new JPanel(new BorderLayout(6, 0));
        currentRow.setOpaque(false);
        currentRow.add(Keys.raised(current, Theme.Brand.LIGHT_PINK), BorderLayout.CENTER);
        currentRow.add(showPasswordButton, BorderLayout.LINE_END);
        addField(card, c, Assets.Texts.get("profile.currentCaption"), PINK, currentRow, 6);
        addField(card, c, Assets.Texts.get("profile.newCaption"), PINK, newPassword, 6);
        addField(card, c, Assets.Texts.get("profile.repeatCaption"), PINK, repeat, 4);
        Widgets.Paragraph rules = new Widgets.Paragraph(Assets.Texts.get("profile.rules", Security.PASSWORD_MIN,
                Security.USERNAME_MIN, Security.USERNAME_MAX), Theme.Fonts.baseFont(13, true), Theme.textMuted(), 440);
        c.gridy++;
        c.insets = new Insets(4, 0, 2, 0);
        card.add(rules, c);

        c.insets = new Insets(6, 0, 4, 0);
        c.gridy++;
        card.add(message, c);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 6, 0));
        buttons.setOpaque(false);
        buttons.add(save);
        c.gridy++;
        card.add(buttons, c);
        Widgets.PageLayout.centerWithBack(this, back, card);
    }

    /**
     * Connects the screen to its controller.
     *
     * @param listener receives what the user does on this screen
     */
    public void setListener(Listener listener) {
        save.addActionListener(e -> {
            if (save.isEnabled()) {
                listener.profileSaveRequested(username.getText().strip(), current.takePassword(),
                        newPassword.takePassword(), repeat.takePassword());
                setRevealed(false);
            }
        });
        back.addActionListener(e -> listener.profileClosed());
    }

    /**
     * Opens the form for the logged-in admin: the username filled in, every password field empty.
     *
     * @param name the admin's current username
     */
    public void reset(String name) {
        username.setText(name);
        current.clear();
        newPassword.clear();
        repeat.clear();
        setRevealed(false);
        setBusy(false);
        showText(" ", Theme.text());
        current.requestFocusInWindow();
    }

    /**
     * @param busy {@code true} while the new password is being hashed
     */
    public void setBusy(boolean busy) {
        for (JComponent field : new JComponent[]{username, current, newPassword, repeat, showPasswordButton, save, back}) {
            field.setEnabled(!busy);
        }
        if (busy) {
            showText(Assets.Texts.get("admin.saving"), Theme.textMuted());
        }
    }

    /**
     * Shows the result of Save.
     *
     * @param problems problems from the model; empty means the profile was saved
     * @param name     the username now in use
     */
    public void showResult(List<Security.Problem> problems, String name) {
        if (problems.isEmpty()) {
            username.setText(name);
            showText(Assets.Texts.get("profile.saved"), Theme.success());
        } else {
            StringBuilder text = new StringBuilder();
            problems.forEach(p -> text.append("• ").append(Assets.Texts.get("account.problem." + p.name())).append('\n'));
            showText(text.toString().strip(), Theme.error());
        }
    }

    /**
     * Shows the passwords in plain text or hides them again.
     */
    private void setRevealed(boolean reveal) {
        revealed = reveal;
        for (Widgets.PasswordField field : Arrays.asList(current, newPassword, repeat)) {
            field.setRevealed(reveal);
        }
        showPasswordButton.setText(Assets.Texts.get(reveal ? "login.hide" : "login.show"));
    }

    /**
     * Adds a caption and its field to the card. A text field sits on a raised key in light blue for the username, or
     * in light pink for the passwords.
     */
    private static void addField(JPanel card, GridBagConstraints c, String caption, Color color, JComponent field,
                                 int gap) {
        c.insets = new Insets(gap, 0, 2, 0);
        c.gridy++;
        card.add(Decor.fieldLabel(createLabel(caption, Theme.text(), Theme.Fonts.BOLD)), c);
        c.insets = new Insets(2, 0, 2, 0);
        c.gridy++;
        Color key = color == PINK ? Theme.Brand.LIGHT_PINK : new Color(0x60A5FA);
        card.add(field instanceof swing.text.JTextComponent ? Keys.raised(field, key) : field, c);
    }

    /**
     * Shows a status line in the given color.
     */
    private void showText(String text, Color color) {
        message.setForeground(color);
        message.setText(text);
    }

    /**
     * A label in the given color and font.
     */
    private static JLabel createLabel(String value, Color color, Font font) {
        JLabel label = new JLabel(value);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }
}
