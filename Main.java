package JAVA_PROJECT;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        DatabaseSetup.init();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}