package swing;

import swing.text.Document;

/** Stands in for javax.swing.JPasswordField on Android: the letters are shown as dots. */
public class JPasswordField extends JTextField {
    private char echoChar = '\u2022';

    public JPasswordField() {
        this(null, null, 0);
    }

    public JPasswordField(String text) {
        this(null, text, 0);
    }

    public JPasswordField(int columns) {
        this(null, null, columns);
    }

    public JPasswordField(String text, int columns) {
        this(null, text, columns);
    }

    public JPasswordField(Document doc, String txt, int columns) {
        super(doc, txt, columns);
    }

    @Override
    protected String prefix() {
        return "PasswordField";
    }

    @Override
    public String getUIClassID() {
        return "PasswordFieldUI";
    }

    public char getEchoChar() {
        return echoChar;
    }

    public void setEchoChar(char c) {
        echoChar = c;
        repaint();
        revalidate();
    }

    public boolean echoCharIsSet() {
        return echoChar != 0;
    }

    public char[] getPassword() {
        String t = getText();
        return t == null ? new char[0] : t.toCharArray();
    }

    @Override
    protected String shownText() {
        String t = getText();
        if (t == null || echoChar == 0) {
            return t == null ? "" : t;
        }
        return String.valueOf(echoChar).repeat(t.length());
    }

    @Override
    public void copy() {
    }

    @Override
    public void cut() {
    }
}
