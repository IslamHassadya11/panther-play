package view;

import model.Security;

import swing.*;
import awt.*;
import java.util.List; // java.util.List, not awt.List
import java.util.Locale;
import java.util.function.BiConsumer;

/**
 * Admin login screen (US-11, FR-60). Only the administrator logs in — players never need an account. Shows the
 * generic failure text (NFR-32) and counts down the wait after failed attempts (NFR-33). Passwords are handed to the
 * controller as {@code char[]} and the fields are cleared immediately.
 * <p>On the very first run no administrator account exists yet. The screen then asks for a username and a password
 * and creates the one admin account (FR-61, TD-20); after that it is a normal login screen. Instead of typing the
 * password twice, a Show button lets the admin check what was typed.
 */
public final class AdminLoginPanel extends Widgets.Background {

    /**
     * Receives what happens on the admin login screen. The password arrays should be wiped after use.
     */
    public interface Listener {

        /**
         * Log In was pressed.
         *
         * @param username the typed username
         * @param password the typed password
         */
        void loginRequested(String username, char[] password);

        /**
         * The first admin account should be created.
         *
         * @param username the new admin's username
         * @param password the password
         */
        void accountCreationRequested(String username, char[] password);

        /**
         * Back was pressed.
         */
        void loginCancelled();
    }

    private final Decor.ComicTitle title = new Decor.ComicTitle(upper(Assets.Texts.get("login.title")), 36f);
    private final Decor.InfoBox intro = new Decor.InfoBox(Assets.Texts.get("login.intro"), Theme.Brand.BLUE);
    private final Widgets.TextField username = new Widgets.TextField(18, Assets.Texts.get("login.username"));
    private final Widgets.PasswordField password = new Widgets.PasswordField(18, Assets.Texts.get("login.password"));
    private final AbstractButton showPasswordButton = new Keys.Chip(Assets.Texts.get("login.show"),
            new Color(0x7DD3FC), new Color(0x0284C7));
    private final Widgets.Paragraph message = new Widgets.Paragraph(" ", Theme.Fonts.BASE, Theme.text(), 420);
    private final Widgets.Button login = new Widgets.Button(Assets.Texts.get("login.logIn"), Theme.Brand.PINK, true);
    private final Widgets.Button back = Widgets.PageLayout.backButton();
    private final Timer countdown = new Timer(1000, e -> countdownTick());
    /** The eye inside the password field of the phone screen, which shows or hides the password. */
    private final EyeKey eye = new EyeKey();
    private BiConsumer<String, char[]> onLogin = (u, p) -> { };
    private java.util.function.BiConsumer<String, char[]> onCreate = (u, p) -> { };
    /** {@code true} while the screen creates the first admin account instead of logging in. */
    private boolean creating;
    /** {@code true} while the password is shown in plain text. */
    private boolean revealed;
    private String waitText = "";
    private int waitSeconds;

    /**
     * Builds the screen.
     */
    public AdminLoginPanel() {
        super(new GridBagLayout());
        showPasswordButton.setFocusable(false);
        showPasswordButton.setToolTipText(Assets.Texts.get("login.showTip"));
        showPasswordButton.addActionListener(e -> setRevealed(!revealed));
        eye.addActionListener(e -> setRevealed(!revealed));
        message.setFont(Theme.Fonts.BASE);
        build(false);

        username.addActionListener(e -> password.requestFocusInWindow());
        password.addActionListener(e -> login.doClick());
        login.addActionListener(e -> {
            if (!login.isEnabled()) {
                return;
            }
            if (creating) {
                onCreate.accept(username.getText().strip(), password.takePassword());
            } else {
                onLogin.accept(username.getText().strip(), password.takePassword());
            }
            setRevealed(false);
        });
        setCreating(false);
    }

    /** {@code true} while the screen is arranged for a phone held upright. */
    private boolean phone;

    /**
     * Arranges the screen: on a computer the card in the middle with the logo on its colored band; on a phone held
     * upright, as in the approved phone screen, the back key, the logo, and under it the card from side to side with
     * the title, the fields and the log-in key from side to side.
     *
     * @param forPhone {@code true} for a phone held upright
     */
    private void build(boolean forPhone) {
        phone = forPhone;
        removeAll();
        back.setPhoneLook(forPhone ? Keys.PhoneLook.TAG : null, Keys.PhoneLook.BLUE);
        login.setPhoneLook(forPhone ? Keys.PhoneLook.BIG : null, Keys.PhoneLook.PINK);
        title.setPhoneLook(forPhone);
        Widgets.TextField.setPhoneLook(username, forPhone ? 10 : 0, 9, 12, 15f);
        Widgets.TextField.setPhoneLook(password, forPhone ? 10 : 0, 9, 12, 15f);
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
     * The screen on a computer: the card in the middle with the logo on its colored band.
     */
    private void buildForComputer() {
        JPanel card = new Widgets.GlowCard(new GridBagLayout(), 150);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.insets = new Insets(4, 0, 4, 0);
        Widgets.Logo logo = new Widgets.Logo(130);
        card.add(logo, c);
        c.gridy++;
        title.setTitleSize(36f);
        title.setMinimumSize(null);
        card.add(title, c);
        c.gridy++;
        c.fill = GridBagConstraints.HORIZONTAL;
        card.add(intro, c);

        c.insets = new Insets(14, 0, 2, 0);
        c.gridy++;
        card.add(Decor.fieldLabel(createLabel(Assets.Texts.get("login.username"), Theme.text())), c);
        c.insets = new Insets(2, 0, 2, 0);
        c.gridy++;
        card.add(Keys.raised(username, new Color(0x60A5FA)), c);
        c.insets = new Insets(10, 0, 2, 0);
        c.gridy++;
        card.add(Decor.fieldLabel(createLabel(Assets.Texts.get("login.password"), Theme.text())), c);
        c.insets = new Insets(2, 0, 2, 0);
        c.gridy++;
        JPanel passwordRow = new JPanel(new BorderLayout(6, 0));
        passwordRow.setOpaque(false);
        passwordRow.add(Keys.raised(password, Theme.Brand.LIGHT_PINK), BorderLayout.CENTER);
        passwordRow.add(showPasswordButton, BorderLayout.LINE_END);
        card.add(passwordRow, c);
        JLabel line = createLabel(Assets.Texts.get("login.secure"), Theme.textMuted());
        line.setFont(Theme.Fonts.baseFont(13, true));
        c.gridy++;
        card.add(line, c);

        c.insets = new Insets(10, 0, 6, 0);
        c.gridy++;
        card.add(message, c);

        c.gridy++;
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 6, 0));
        buttons.setOpaque(false);
        buttons.add(login);
        card.add(buttons, c);
        Widgets.PageLayout.centerWithBack(this, back, card);
    }

    /**
     * The screen on a phone held upright, as in the approved phone screen: the back key, the logo, and under it the
     * card from side to side with the title, the line under it, the fields under their small captions (the eye that
     * shows the password inside its field) and the log-in key from side to side.
     */
    private void buildForPhone() {
        JPanel card = new Keys.PhoneCard(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        title.setTitleSize(32f);
        title.setMinimumSize(title.getPreferredSize());
        card.add(title, c);
        c.gridy++;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(8, 0, 6, 0);
        // As on the computer: the words in the box with the (i) sign.
        card.add(intro, c);

        c.gridy++;
        c.insets = new Insets(0, 0, 6, 0);
        card.add(Keys.phoneCaption(Assets.Texts.get("login.username")), c);
        c.gridy++;
        c.insets = new Insets(0, 0, 0, 0);
        card.add(username, c);
        c.gridy++;
        c.insets = new Insets(14, 0, 6, 0);
        card.add(Keys.phoneCaption(Assets.Texts.get("login.password")), c);
        c.gridy++;
        c.insets = new Insets(0, 0, 0, 0);
        card.add(passwordWithEye(), c);
        c.gridy++;
        c.insets = new Insets(6, 0, 0, 0);
        Widgets.Paragraph secure = new Widgets.Paragraph(Assets.Texts.get("login.secure"), Theme.Fonts.baseFont(12,
                false), Keys.dark() ? Theme.textMuted() : Keys.PhoneLook.LABEL, 290);
        secure.setFlexible(true);
        card.add(secure, c);
        c.gridy++;
        c.insets = new Insets(6, 0, 0, 0);
        card.add(message, c);
        c.gridy++;
        c.insets = new Insets(18 - 6, 0, 0, 0);
        login.setPreferredSize(null);
        card.add(login, c);

        int side = Theme.Phone.SIDE;
        GridBagConstraints p = new GridBagConstraints();
        p.gridx = 0;
        p.weightx = 1;
        p.anchor = GridBagConstraints.LINE_START;
        // The back key in the row at the top, as in the approved phone screen.
        p.insets = new Insets(Theme.Phone.TOP + 1, side, 0, side);
        add(back, p);
        p.anchor = GridBagConstraints.CENTER;
        p.insets = new Insets(Theme.Phone.GAP, 0, 0, 0);
        add(new Widgets.Logo(110), p);
        p.fill = GridBagConstraints.HORIZONTAL;
        p.insets = new Insets(Theme.Phone.GAP, side, 0, side);
        add(card, p);
        // What is left of the height stays free under the card; the line for guests stands at the bottom.
        p.weighty = 1;
        add(Box.createGlue(), p);
        p.weighty = 0;
        p.insets = new Insets(0, side, Theme.Phone.BOTTOM, side);
        add(new Widgets.Paragraph(Assets.Texts.get("login.guests"), Theme.Fonts.baseFont(12, false),
                Keys.dark() ? Theme.textMuted() : Keys.PhoneLook.LABEL, 340).setFlexible(true).setCentered(true), p);
    }

    /**
     * @return the password field of the phone screen with the eye inside it, at its end
     */
    private JComponent passwordWithEye() {
        JPanel box = new JPanel(null) {
            @Override
            public Dimension getPreferredSize() {
                return password.getPreferredSize();
            }

            @Override
            public void doLayout() {
                password.setBounds(0, 0, getWidth(), getHeight());
                int size = 24;
                boolean ltr = getComponentOrientation().isLeftToRight();
                eye.setBounds(ltr ? getWidth() - 12 - size : 12, (getHeight() - 4 - size) / 2 + 1, size, size);
            }
        };
        box.setOpaque(false);
        // The eye is added first, so it is drawn over the field and gets its clicks.
        box.add(eye);
        box.add(password);
        Insets in = password.getInsets();
        boolean ltr = !Assets.Texts.language().isRightToLeft();
        password.setBorder(BorderFactory.createEmptyBorder(in.top, in.left + (ltr ? 0 : 30), in.bottom,
                in.right + (ltr ? 30 : 0)));
        return box;
    }

    /**
     * Arranges the screen again when the window becomes the shape of a phone held upright or stops being one.
     */
    @Override
    public void doLayout() {
        boolean forPhone = Theme.Phone.upright(this);
        if (forPhone != phone) {
            build(forPhone);
        }
        super.doLayout();
    }

    /**
     * Connects the screen to its controller.
     *
     * @param listener receives what the user does on this screen
     */
    public void setListener(Listener listener) {
        setOnLogin(listener::loginRequested);
        setOnCreate(listener::accountCreationRequested);
        setOnBack(listener::loginCancelled);
    }

    /**
     * @param handler called with username and password when Log In is pressed
     */
    private void setOnLogin(BiConsumer<String, char[]> handler) {
        this.onLogin = handler;
    }

    /**
     * @param handler called when the first admin account is to be created
     */
    private void setOnCreate(java.util.function.BiConsumer<String, char[]> handler) {
        this.onCreate = handler;
    }

    /**
     * @param handler called when Back is pressed
     */
    private void setOnBack(Runnable handler) {
        back.addActionListener(e -> handler.run());
    }

    /**
     * Clears the form for a new login.
     */
    public void reset() {
        countdown.stop();
        username.setText("");
        password.clear();
        setRevealed(false);
        setBusy(false);
        showText(" ", Theme.text());
        username.requestFocusInWindow();
    }

    /**
     * @param text a title
     * @return the title in capital letters, as the comic titles of the game are written
     */
    private static String upper(String text) {
        return text.toUpperCase(Locale.ROOT);
    }

    /**
     * Switches between logging in and creating the first admin account (TD-20).
     *
     * @param create {@code true} when no admin account exists yet
     */
    public void setCreating(boolean create) {
        creating = create;
        title.setText(upper(Assets.Texts.get(create ? "login.createTitle" : "login.title")));
        intro.setText(Assets.Texts.get(create ? "login.createIntro" : "login.intro"));
        login.setText(Assets.Texts.get(create ? "login.create" : "login.logIn"));
        revalidate();
        repaint();
    }

    /**
     * Shows the password in plain text or hides it again.
     */
    private void setRevealed(boolean reveal) {
        revealed = reveal;
        password.setRevealed(reveal);
        showPasswordButton.setText(Assets.Texts.get(reveal ? "login.hide" : "login.show"));
        eye.repaint();
    }

    /**
     * @param busy {@code true} while the password is being checked
     */
    public void setBusy(boolean busy) {
        username.setEnabled(!busy);
        password.setEnabled(!busy);
        showPasswordButton.setEnabled(!busy);
        eye.setEnabled(!busy);
        login.setEnabled(!busy && !countdown.isRunning());
        if (busy) {
            showText(Assets.Texts.get("login.checking"), Theme.textMuted());
        }
    }

    /**
     * Shows the generic failure text (NFR-32) and the seconds before the next attempt (NFR-33).
     *
     * @param waitSeconds seconds before the next attempt
     */
    public void showFailure(int waitSeconds) {
        startWait(Assets.Texts.get("login.failed"), waitSeconds);
        password.requestFocusInWindow();
    }

    /**
     * @param waitSeconds seconds before the next attempt
     */
    public void showLocked(int waitSeconds) {
        startWait(Assets.Texts.get("login.locked"), waitSeconds);
    }

    /**
     * Says that the admin account file was changed outside the game, so no login is accepted.
     */
    public void showTampered() {
        showText(Assets.Texts.get("login.tampered"), Theme.error());
    }

    /**
     * Shows why the new admin account could not be created.
     *
     * @param problems problems from the model
     */
    public void showCreateProblems(List<Security.Problem> problems) {
        StringBuilder text = new StringBuilder();
        problems.forEach(p -> text.append("• ").append(Assets.Texts.get("account.problem." + p.name())).append('\n'));
        showText(text.toString().strip(), Theme.error());
    }

    /**
     * Shows a failure message; if a wait is required (NFR-33) the Log In button stays disabled and a countdown runs.
     */
    private void startWait(String text, int seconds) {
        waitText = text;
        waitSeconds = seconds;
        username.setEnabled(true);
        password.setEnabled(true);
        if (seconds > 0) {
            login.setEnabled(false);
            countdown.restart();
        } else {
            login.setEnabled(true);
        }
        showWait();
    }

    /**
     * Runs once per second during a wait; re-enables Log In when the wait is over.
     */
    private void countdownTick() {
        waitSeconds--;
        if (waitSeconds <= 0) {
            countdown.stop();
            login.setEnabled(true);
        }
        showWait();
    }

    /**
     * Shows the failure message with the seconds still to wait.
     */
    private void showWait() {
        String suffix = waitSeconds > 0 ? Assets.Texts.get("login.wait", waitSeconds) : Assets.Texts.get("login.tryNow");
        showText(waitText + " " + suffix, Theme.error());
    }

    /**
     * Shows a status line in the given color.
     */
    private void showText(String text, Color color) {
        message.setForeground(color);
        message.setText(text);
    }


    /**
     * A label in the normal font.
     */
    private static JLabel createLabel(String value, Color color) {
        JLabel label = new JLabel(value);
        label.setFont(Theme.Fonts.BASE);
        label.setForeground(color);
        return label;
    }

    /**
     * The eye inside the password field of the phone screen: an open eye while the password is hidden, a crossed eye
     * while it is shown. A press shows or hides the password.
     */
    private final class EyeKey extends JButton {

        EyeKey() {
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(Assets.Texts.get("login.showTip"));
            getAccessibleContext().setAccessibleName(Assets.Texts.get("login.showTip"));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double w = getWidth();
            double h = getHeight();
            double cx = w / 2;
            double cy = h / 2;
            double r = w * 0.42;
            g2.setColor(isEnabled() ? Theme.text() : Theme.textMuted());
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            awt.geom.Path2D lid = new awt.geom.Path2D.Double();
            lid.moveTo(cx - r, cy);
            lid.quadTo(cx, cy - r * 1.15, cx + r, cy);
            lid.quadTo(cx, cy + r * 1.15, cx - r, cy);
            g2.draw(lid);
            double ball = r * 0.42;
            g2.fill(new awt.geom.Ellipse2D.Double(cx - ball, cy - ball, 2 * ball, 2 * ball));
            if (revealed) {
                g2.draw(new awt.geom.Line2D.Double(cx - r * 0.9, cy + r * 0.9, cx + r * 0.9, cy - r * 0.9));
            }
            g2.dispose();
        }
    }
}
