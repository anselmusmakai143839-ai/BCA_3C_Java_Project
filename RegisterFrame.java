package JAVA_PROJECT;

import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import javax.swing.*;

/** Registration window for new BusTicket users. */
public class RegisterFrame extends JFrame {
    private final JTextField nameField = new JTextField(22);
    private final JTextField emailField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);

    public RegisterFrame() {
        setTitle("BusTicket - Create Account");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(520, 570);
        setMinimumSize(new Dimension(460, 520));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(Theme.BG);
        root.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        setContentPane(root);

        CardPanel card = new CardPanel(new GridBagLayout(), 28, 20);
        card.setPreferredSize(new Dimension(420, 460));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 12, 0);

        JLabel title = new JLabel("Create your account");
        title.setFont(Theme.TITLE);
        title.setForeground(Theme.TEXT);
        c.gridy = 0;
        card.add(title, c);

        JLabel subtitle = new JLabel("Register to book and manage your bus tickets.");
        subtitle.setFont(Theme.BODY);
        subtitle.setForeground(Theme.TEXT_MUTED);
        c.gridy = 1;
        c.insets = new Insets(0, 0, 24, 0);
        card.add(subtitle, c);

        Theme.plainInput(nameField);
        Theme.plainInput(emailField);
        Theme.plainInput(passwordField);

        c.insets = new Insets(0, 0, 14, 0);
        c.gridy = 2;
        card.add(Theme.labeledField("Full name", nameField), c);
        c.gridy = 3;
        card.add(Theme.labeledField("Email", emailField), c);
        c.gridy = 4;
        card.add(Theme.labeledField("Password (minimum 4 characters)", passwordField), c);

        Theme.PillButton registerButton = new Theme.PillButton("Register");
        registerButton.setPreferredSize(new Dimension(160, 46));
        c.gridy = 5;
        c.insets = new Insets(14, 0, 8, 0);
        card.add(registerButton, c);

        JLabel haveAccount = new JLabel("Already have an account?");
        haveAccount.setFont(Theme.SMALL);
        haveAccount.setForeground(Theme.TEXT_MUTED);
        haveAccount.setHorizontalAlignment(SwingConstants.CENTER);
        c.gridy = 6;
        c.insets = new Insets(4, 0, 0, 0);
        card.add(haveAccount, c);

        c.gridy = 7;
        card.add(Theme.link("Back to Login", this::backToLogin), c);

        root.add(card);
        registerButton.addActionListener(e -> register());
        getRootPane().setDefaultButton(registerButton);
    }

    private void register() {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please fill in all fields.", "Validation",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            JOptionPane.showMessageDialog(this,
                    "Please enter a valid email address.", "Validation",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (password.length() < 4) {
            JOptionPane.showMessageDialog(this,
                    "Password must contain at least 4 characters.", "Validation",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        String sql = "INSERT INTO users (name, email, password) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, PasswordUtil.hash(password));
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this,
                    "Account created successfully. You can now log in.",
                    "Registration successful", JOptionPane.INFORMATION_MESSAGE);
            backToLogin();
        } catch (SQLException ex) {
            String message = ex.getMessage() == null ? "Unknown database error" : ex.getMessage();
            if (message.toLowerCase().contains("duplicate")
                    || message.toLowerCase().contains("unique")) {
                message = "This email is already registered. Please use another email.";
            } else {
                message = "Could not create account: " + message;
            }
            JOptionPane.showMessageDialog(this, message,
                    "Registration error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void backToLogin() {
        // LoginFrame remains open behind this registration window.
        dispose();
    }
}
