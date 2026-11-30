package JAVA_PROJECT;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.net.URL;
import java.security.MessageDigest;
import java.sql.*;

public class LoginFrame extends JFrame {

    private final JTextField emailField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);

    public LoginFrame() {

        setTitle("Bus Ticket Online - Ansel Makai");
        setSize(960, 600);
        setMinimumSize(new Dimension(760, 560));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        HeroPanel root = new HeroPanel(loadHeroImage());
        root.setLayout(new GridBagLayout());
        setContentPane(root);

        // LOGO
        JLabel logo = new JLabel("BusTicket");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 34));
        logo.setForeground(Color.WHITE);

        GridBagConstraints rootGbc = new GridBagConstraints();
        rootGbc.gridx = 0;
        rootGbc.gridy = 0;
        rootGbc.insets = new Insets(0, 0, 18, 0);

        root.add(logo, rootGbc);

        // LOGIN CARD
        RoundedPanel card = new RoundedPanel(
                new GridBagLayout(), 20);

        card.setBorder(
                BorderFactory.createEmptyBorder(30, 38, 30, 38)
        );

        GridBagConstraints c = new GridBagConstraints();

        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;

        // TITLE
        JLabel title = new JLabel("Welcome back");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(Theme.TEXT);

        c.gridy = 0;
        card.add(title, c);

        // SUBTITLE
        JLabel subtitle = new JLabel(
                "Log in to search and book your bus tickets");

        subtitle.setFont(Theme.BODY);
        subtitle.setForeground(Theme.TEXT_MUTED);

        c.gridy = 1;
        c.insets = new Insets(4, 0, 22, 0);
        card.add(subtitle, c);

        // EMAIL
        c.gridy = 2;
        c.insets = new Insets(0, 0, 12, 0);

        card.add(fieldBox("EMAIL", emailField), c);

        // PASSWORD
        c.gridy = 3;
        c.insets = new Insets(0, 0, 20, 0);

        card.add(fieldBox("PASSWORD", passwordField), c);

        // LOGIN BUTTON
        RoundButton loginBtn = new RoundButton(
                "Login",
                Theme.PRIMARY,
                Theme.PRIMARY_DARK,
                Color.WHITE
        );

        c.gridy = 4;
        c.insets = new Insets(0, 0, 18, 0);

        card.add(loginBtn, c);

        // REGISTER LABEL
        JLabel newHere = new JLabel(
                "New to BusTicket?", JLabel.CENTER);

        newHere.setFont(Theme.SMALL);
        newHere.setForeground(Theme.TEXT_MUTED);

        c.gridy = 5;
        c.insets = new Insets(0, 0, 8, 0);

        card.add(newHere, c);

        // REGISTER BUTTON
        RoundButton registerBtn = new RoundButton(
                "Create account",
                Theme.PRIMARY_LIGHT,
                new Color(0xF8, 0xD7, 0xDA),
                Theme.PRIMARY_DARK
        );

        c.gridy = 6;
        c.insets = new Insets(0, 0, 0, 0);

        card.add(registerBtn, c);

        rootGbc.gridy = 1;
        root.add(card, rootGbc);

        // BUTTON ACTIONS
        loginBtn.addActionListener(e -> login());

        registerBtn.addActionListener(e ->
                new RegisterFrame().setVisible(true));

        // ENTER TO LOGIN
        getRootPane().setDefaultButton(loginBtn);
    }


    // ================= FIELD BOX =================

    private JPanel fieldBox(String caption, JTextField field) {

        field.setFont(Theme.SUBTITLE);
        field.setForeground(Theme.TEXT);
        field.setOpaque(false);

        field.setBorder(
                BorderFactory.createEmptyBorder(2, 0, 0, 0)
        );

        JLabel cap = new JLabel(caption);
        cap.setFont(Theme.SMALL);
        cap.setForeground(Theme.TEXT_MUTED);

        JPanel box = new JPanel(new BorderLayout());

        box.setBackground(Color.WHITE);

        box.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.BORDER),
                        BorderFactory.createEmptyBorder(8, 14, 8, 14)
                )
        );

        box.add(cap, BorderLayout.NORTH);
        box.add(field, BorderLayout.CENTER);

        return box;
    }


    // ================= LOGIN FUNCTION =================

    private void login() {

        String email = emailField.getText().trim();
        String pass = new String(passwordField.getPassword());

        if (email.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Email and password are required."
            );
            return;
        }

        String sql = "SELECT id, name, password FROM users "
                + "WHERE LOWER(TRIM(email)) = LOWER(?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email);

            int userId = -1;
            String name = null;
            boolean needsUpgrade = false;

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next() && userId < 0) {
                    String stored = rs.getString("password");
                    stored = stored == null ? "" : stored.trim();

                    if (passwordMatches(stored, pass)) {
                        userId = rs.getInt("id");
                        name = rs.getString("name");
                        needsUpgrade = !stored.equalsIgnoreCase(PasswordUtil.hash(pass));
                    }
                }
            }

            if (userId < 0) {
                JOptionPane.showMessageDialog(
                        this,
                        "Incorrect email or password."
                );
                return;
            }

            // Accounts from older versions get their password upgraded (SHA-256)
            if (needsUpgrade) {
                try (PreparedStatement up = conn.prepareStatement(
                        "UPDATE users SET password = ? WHERE id = ?")) {
                    up.setString(1, PasswordUtil.hash(pass));
                    up.setInt(2, userId);
                    up.executeUpdate();
                }
            }

            if (name == null || name.trim().isEmpty()) {
                name = email.contains("@")
                        ? email.substring(0, email.indexOf('@'))
                        : email;
            }

            new DashboardFrame(userId, name).setVisible(true);
            dispose();

        } catch (SQLException ex) {

            JOptionPane.showMessageDialog(
                    this,
                    "Database error: " + ex.getMessage()
            );

            ex.printStackTrace();
        }
    }

    // The password may be stored as SHA-256 (current), MD5 or plain text (old versions)
    private static boolean passwordMatches(String stored, String typed) {
        return stored.equalsIgnoreCase(PasswordUtil.hash(typed))
                || stored.equalsIgnoreCase(md5Hex(typed))
                || stored.equals(typed);
    }

    private static String md5Hex(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] bytes = md.digest(text.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }


    // ================= BACKGROUND IMAGE =================

    private static Image loadHeroImage() {

        URL imageURL = LoginFrame.class.getResource(
                "/bus-station.png");

        if (imageURL != null) {

            return new ImageIcon(imageURL).getImage();
        }

        File[] locations = {

                new File("bus-station.png"),
                new File("src/bus-station.png"),
                new File("images/bus-station.png")
        };

        for (File file : locations) {

            if (file.isFile()) {

                return new ImageIcon(
                        file.getAbsolutePath()).getImage();
            }
        }

        System.err.println(
                "bus-station.png not found. Check the image location.");

        return null;
    }


    // ================= HERO PANEL =================

    private static class HeroPanel extends JPanel {

        private final Image image;

        HeroPanel(Image image) {

            this.image = image;

            setOpaque(true);
            setBackground(Theme.PRIMARY_DARK);
        }

        @Override
        protected void paintComponent(Graphics g) {

            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR
            );

            int w = getWidth();
            int h = getHeight();

            if (image != null) {

                int iw = image.getWidth(null);
                int ih = image.getHeight(null);

                if (iw > 0 && ih > 0) {

                    double scale = Math.max(
                            (double) w / iw,
                            (double) h / ih
                    );

                    int dw = (int) (iw * scale);
                    int dh = (int) (ih * scale);

                    g2.drawImage(
                            image,
                            (w - dw) / 2,
                            (h - dh) / 2,
                            dw,
                            dh,
                            this
                    );
                }
            }

            // Lapisan merah tipis: foto tetap terlihat jelas, tulisan putih tetap terbaca
            g2.setPaint(new GradientPaint(
                    0, 0, new Color(184, 58, 65, 95),
                    0, h, new Color(90, 20, 25, 150)));

            g2.fillRect(0, 0, w, h);

            g2.dispose();
        }
    }


    // ================= ROUNDED PANEL =================

    private static class RoundedPanel extends JPanel {

        private final int arc;

        RoundedPanel(LayoutManager layout, int arc) {

            super(layout);

            this.arc = arc;

            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            // Shadow
            g2.setColor(new Color(0, 0, 0, 40));

            g2.fillRoundRect(
                    0, 4,
                    getWidth(),
                    getHeight() - 4,
                    arc, arc
            );

            // White card
            g2.setColor(Color.WHITE);

            g2.fillRoundRect(
                    0, 0,
                    getWidth(),
                    getHeight() - 4,
                    arc, arc
            );

            g2.dispose();

            super.paintComponent(g);
        }
    }


    // ================= ROUND BUTTON =================

    private static class RoundButton extends JButton {

        private final Color base;
        private final Color hover;

        private boolean over;

        RoundButton(
                String text,
                Color base,
                Color hover,
                Color foreground) {

            super(text);

            this.base = base;
            this.hover = hover;

            setForeground(foreground);
            setFont(Theme.BUTTON);

            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);

            setCursor(
                    new Cursor(Cursor.HAND_CURSOR)
            );

            setBorder(
                    BorderFactory.createEmptyBorder(
                            12, 22, 12, 22)
            );

            addMouseListener(new java.awt.event.MouseAdapter() {

                @Override
                public void mouseEntered(
                        java.awt.event.MouseEvent e) {

                    over = true;
                    repaint();
                }

                @Override
                public void mouseExited(
                        java.awt.event.MouseEvent e) {

                    over = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setColor(over ? hover : base);

            g2.fillRoundRect(
                    0, 0,
                    getWidth(),
                    getHeight(),
                    getHeight(),
                    getHeight()
            );

            g2.dispose();

            super.paintComponent(g);
        }
    }
}