package swing;

import awt.event.FocusAdapter;
import awt.event.FocusEvent;

import java.text.Format;
import java.text.NumberFormat;
import java.text.ParseException;

/** Stands in for javax.swing.JFormattedTextField on Android: a field that holds a value as well as its text. */
public class JFormattedTextField extends JTextField {
    public static final int COMMIT = 0;
    public static final int COMMIT_OR_REVERT = 1;
    public static final int REVERT = 2;
    public static final int PERSIST = 3;
    private Object value;
    private Format format;
    private int focusLostBehavior = COMMIT_OR_REVERT;

    public JFormattedTextField() {
        super();
        init();
    }

    public JFormattedTextField(Object value) {
        this();
        setValue(value);
    }

    public JFormattedTextField(Format format) {
        this();
        this.format = format;
    }

    private void init() {
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                if (focusLostBehavior == COMMIT || focusLostBehavior == COMMIT_OR_REVERT) {
                    try {
                        commitEdit();
                    } catch (ParseException ex) {
                        if (focusLostBehavior == COMMIT_OR_REVERT) {
                            setValue(value);
                        }
                    }
                } else if (focusLostBehavior == REVERT) {
                    setValue(value);
                }
            }
        });
        addActionListener(e -> {
            try {
                commitEdit();
            } catch (ParseException ex) {
                setValue(value);
            }
        });
    }

    @Override
    protected String prefix() {
        return "FormattedTextField";
    }

    @Override
    public String getUIClassID() {
        return "FormattedTextFieldUI";
    }

    public void setFocusLostBehavior(int behavior) {
        focusLostBehavior = behavior;
    }

    public int getFocusLostBehavior() {
        return focusLostBehavior;
    }

    public void setFormat(Format format) {
        this.format = format;
        setValue(value);
    }

    public Format getFormat() {
        return format;
    }

    public void setValue(Object value) {
        Object old = this.value;
        this.value = value;
        setText(textOf(value));
        firePropertyChange("value", old, value);
    }

    public Object getValue() {
        return value;
    }

    private String textOf(Object v) {
        if (v == null) {
            return "";
        }
        if (format != null) {
            try {
                return format.format(v);
            } catch (IllegalArgumentException e) {
                return v.toString();
            }
        }
        return v.toString();
    }

    public void commitEdit() throws ParseException {
        String text = getText();
        Object parsed;
        if (format != null) {
            parsed = format.parseObject(text);
        } else if (value instanceof Integer) {
            try {
                parsed = Integer.parseInt(text.trim());
            } catch (NumberFormatException e) {
                throw new ParseException(text, 0);
            }
        } else if (value instanceof Number) {
            parsed = NumberFormat.getInstance().parse(text.trim());
        } else {
            parsed = text;
        }
        if (value instanceof Integer && parsed instanceof Number n) {
            parsed = n.intValue();
        }
        setValue(parsed);
    }

    public boolean isEditValid() {
        try {
            if (format != null) {
                format.parseObject(getText());
            } else if (value instanceof Integer) {
                Integer.parseInt(getText().trim());
            }
            return true;
        } catch (ParseException | NumberFormatException e) {
            return false;
        }
    }

    public void setFormatterFactory(Object tf) {
    }
}
