package JAVA_PROJECT;

import javax.swing.*;
import java.awt.*;

/** Panel putih dengan sudut membulat dan bayangan lembut. */
public class CardPanel extends JPanel {

    private static final int SHADOW = 8;
    private final int arc;

    public CardPanel() {
        this(new BorderLayout(), 16, 28);
    }

    public CardPanel(LayoutManager layout) {
        this(layout, 16, 28);
    }

    public CardPanel(LayoutManager layout, int padding) {
        this(layout, padding, 28);
    }

    public CardPanel(LayoutManager layout, int padding, int arc) {
        super(layout);
        this.arc = arc;
        setOpaque(false);
        int p = SHADOW + padding;
        setBorder(BorderFactory.createEmptyBorder(p, p, p, p));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();

        for (int i = 0; i < SHADOW; i++) {
            g2.setColor(new Color(0, 0, 0, 10));
            g2.fillRoundRect(i, i + 2, w - 2 * i, h - 2 * i - 2, arc + 8, arc + 8);
        }

        g2.setColor(new Color(255, 255, 255, 245));
        g2.fillRoundRect(SHADOW, SHADOW, w - 2 * SHADOW, h - 2 * SHADOW, arc, arc);
        g2.dispose();
    }
}