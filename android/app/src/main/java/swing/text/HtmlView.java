package swing.text;

import awt.Color;
import awt.Font;
import awt.FontMetrics;
import awt.Graphics;
import awt.Rectangle;
import awt.Shape;
import swing.JComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The HTML of a label on Android: plain text with line breaks, in the label's font and color, wrapped at the width a
 * div asks for and centered or aligned as its style says (the HTML the game's labels use).
 */
public class HtmlView extends View {
    private static final Pattern WIDTH = Pattern.compile("width\\s*:\\s*(\\d+)\\s*(px)?", Pattern.CASE_INSENSITIVE);
    private static final Pattern ALIGN = Pattern.compile("text-align\\s*:\\s*(\\w+)", Pattern.CASE_INSENSITIVE);
    private final JComponent component;
    private final String text;
    private final int fixedWidth;
    private final String align;
    private final boolean bold;
    private float width = -1;

    public HtmlView(JComponent component, String html) {
        this.component = component;
        Matcher w = WIDTH.matcher(html);
        fixedWidth = w.find() ? Integer.parseInt(w.group(1)) : -1;
        Matcher a = ALIGN.matcher(html);
        align = a.find() ? a.group(1).toLowerCase(Locale.ROOT) : "left";
        String lower = html.toLowerCase(Locale.ROOT);
        bold = lower.contains("<b>") && lower.replaceAll("<[^>]*>", "").length() > 0 && lower.indexOf("<b>") < 20;
        String t = html.replaceAll("(?i)<br\\s*/?>", "\n").replaceAll("(?i)</p>|</div>|<p[^>]*>", "\n");
        t = t.replaceAll("<[^>]*>", "");
        t = t.replace("&nbsp;", "\u00a0").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&#39;", "'").replace("&amp;", "&");
        Matcher num = Pattern.compile("&#(\\d+);").matcher(t);
        StringBuilder sb = new StringBuilder();
        while (num.find()) {
            num.appendReplacement(sb, Matcher.quoteReplacement(String.valueOf((char) Integer.parseInt(num.group(1)))));
        }
        num.appendTail(sb);
        this.text = sb.toString().replaceAll("^\\n+|\\n+$", "");
    }

    private Font font() {
        Font f = component.getFont();
        if (f == null) {
            f = new Font(Font.DIALOG, Font.PLAIN, 12);
        }
        return bold ? f.deriveFont(Font.BOLD) : f;
    }

    private List<String> lines(float wrapWidth) {
        FontMetrics fm = FontMetrics.of(font());
        List<String> out = new ArrayList<>();
        for (String para : text.split("\n", -1)) {
            if (wrapWidth <= 0) {
                out.add(para);
                continue;
            }
            String[] words = para.split(" ");
            StringBuilder line = new StringBuilder();
            for (String word : words) {
                String candidate = line.length() == 0 ? word : line + " " + word;
                if (line.length() > 0 && fm.stringWidth(candidate) > wrapWidth) {
                    out.add(line.toString());
                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(candidate);
                }
            }
            out.add(line.toString());
        }
        return out;
    }

    private float wrapWidth() {
        if (fixedWidth > 0) {
            return fixedWidth;
        }
        return width > 0 ? width : -1;
    }

    @Override
    public float getPreferredSpan(int axis) {
        FontMetrics fm = FontMetrics.of(font());
        List<String> ls = lines(wrapWidth());
        if (axis == X_AXIS) {
            if (fixedWidth > 0) {
                return fixedWidth;
            }
            int max = 0;
            for (String l : ls) {
                max = Math.max(max, fm.stringWidth(l));
            }
            return max;
        }
        return ls.size() * fm.getHeight();
    }

    @Override
    public float getMinimumSpan(int axis) {
        return getPreferredSpan(axis);
    }

    @Override
    public void setSize(float width, float height) {
        this.width = width;
    }

    @Override
    public void paint(Graphics g, Shape allocation) {
        Rectangle r = allocation.getBounds();
        Font f = font();
        FontMetrics fm = FontMetrics.of(f);
        Color old = g.getColor();
        Font oldFont = g.getFont();
        g.setFont(f);
        g.setColor(component.isEnabled() ? component.getForeground() : swing.UIManager.getColor("Label.disabledForeground"));
        float wrap = fixedWidth > 0 ? Math.min(fixedWidth, r.width) : r.width;
        List<String> ls = lines(wrap);
        int y = r.y + fm.getAscent();
        boolean rtl = !component.getComponentOrientation().isLeftToRight();
        for (String l : ls) {
            int w = fm.stringWidth(l);
            int x;
            if ("center".equals(align)) {
                x = r.x + (r.width - w) / 2;
            } else if ("right".equals(align) || (rtl && !"left".equals(align))) {
                x = r.x + r.width - w;
            } else {
                x = r.x;
            }
            g.drawString(l, x, y);
            y += fm.getHeight();
        }
        g.setColor(old);
        g.setFont(oldFont);
    }
}
