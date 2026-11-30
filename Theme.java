package JAVA_PROJECT;

import java.awt.*;
import javax.swing.*;

/**
 * Shared colors, fonts and reusable Swing components
 * for the BusTicket application.
 */
public final class Theme {

    private Theme() {
        // Prevent object creation
    }

    // ================= COLORS =================

    public static final Color PRIMARY = new Color(0xD8, 0x4E, 0x55);
    public static final Color PRIMARY_DARK = new Color(0xB8, 0x3A, 0x41);
    public static final Color PRIMARY_LIGHT = new Color(0xFD, 0xEC, 0xED);

    public static final Color ACCENT = PRIMARY;
    public static final Color RED = PRIMARY;
    public static final Color RED_LIGHT = PRIMARY_LIGHT;

    public static final Color BG = new Color(0xF5, 0xF5, 0xF5);
    public static final Color BACKGROUND = BG;

    public static final Color CARD = Color.WHITE;
    public static final Color WHITE = Color.WHITE;

    public static final Color TEXT = new Color(0x1C, 0x1C, 0x1C);
    public static final Color TEXT_DARK = TEXT;

    public static final Color TEXT_MUTED = new Color(0x75, 0x75, 0x75);
    public static final Color MUTED = TEXT_MUTED;

    public static final Color BORDER = new Color(0xE0, 0xE0, 0xE0);
    public static final Color GRID = BORDER;

    public static final Color ROW_ALT = new Color(0xFA, 0xFA, 0xFA);
    public static final Color SELECTION = PRIMARY_LIGHT;

    public static final Color SUCCESS = new Color(0x2E, 0x7D, 0x32);
    public static final Color ERROR = new Color(0xC6, 0x28, 0x28);


    // ================= FONTS =================

    public static final Font TITLE =
            new Font("Segoe UI", Font.BOLD, 24);

    public static final Font HEADING =
            new Font("Segoe UI", Font.BOLD, 18);

    public static final Font SUBTITLE =
            new Font("Segoe UI", Font.BOLD, 15);

    public static final Font BODY =
            new Font("Segoe UI", Font.PLAIN, 14);

    public static final Font BODY_BOLD =
            new Font("Segoe UI", Font.BOLD, 14);

    public static final Font BOLD = BODY_BOLD;

    public static final Font SMALL =
            new Font("Segoe UI", Font.PLAIN, 12);

    public static final Font BUTTON =
            new Font("Segoe UI", Font.BOLD, 14);

    public static final Font LABEL =
            new Font("Segoe UI", Font.PLAIN, 13);


    // ================= INPUT STYLING =================

    public static void plainInput(JTextField field) {
        styleInput(field);
    }

    public static void plainInput(JPasswordField field) {
        styleInput(field);
    }

    private static void styleInput(JTextField field) {

        field.setFont(BODY);
        field.setForeground(TEXT);
        field.setBackground(WHITE);
        field.setCaretColor(PRIMARY);

        field.setPreferredSize(new Dimension(300, 42));

        field.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER, 1),
                        BorderFactory.createEmptyBorder(8, 12, 8, 12)
                )
        );
    }


    // ================= LABELED FIELD =================

    public static JPanel labeledField(
            String labelText,
            JComponent field) {

        JPanel panel = new JPanel(new BorderLayout(0, 7));

        panel.setOpaque(false);

        JLabel label = new JLabel(labelText);
        label.setFont(LABEL);
        label.setForeground(TEXT_DARK);

        panel.add(label, BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);

        return panel;
    }


    // ================= LINK BUTTON =================

    public static JButton link(String text, Runnable action) {

        JButton button = new JButton(text);

        button.setFont(SMALL);
        button.setForeground(PRIMARY);

        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);

        button.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );

        button.setHorizontalAlignment(SwingConstants.CENTER);

        button.addActionListener(e -> action.run());

        return button;
    }


    // ================= PILL BUTTON =================

    public static class PillButton extends JButton {

        public PillButton(String text) {

            super(text);

            setFont(BUTTON);
            setForeground(Color.WHITE);
            setBackground(PRIMARY);

            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);

            setCursor(
                    Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            );

            setPreferredSize(new Dimension(140, 45));

            setBorder(
                    BorderFactory.createEmptyBorder(10, 20, 10, 20)
            );
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            ButtonModel model = getModel();

            Color color;

            if (model.isPressed()) {
                color = PRIMARY_DARK;
            } else if (model.isRollover()) {
                color = PRIMARY_DARK;
            } else {
                color = PRIMARY;
            }

            g2.setColor(color);

            g2.fillRoundRect(
                    0, 0,
                    getWidth(),
                    getHeight(),
                    40, 40
            );

            g2.dispose();

            super.paintComponent(g);
        }
    }
}
