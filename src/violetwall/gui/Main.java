package violetwall.gui;

import javax.swing.*;
import java.util.Locale;

import violetwall.data.Database;
import violetwall.logic.DataManager;

/** Application entry point. */
public class Main {
    public static void main(String[] args) {
        // Force English UI regardless of the OS language, so Swing's built-in
        // dialog buttons/titles (OK, Cancel, Yes, No, ...) are not localized.
        Locale.setDefault(Locale.ENGLISH);
        JComponent.setDefaultLocale(Locale.ENGLISH);

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
                // fall back to the default look and feel
            }
            DataManager dataManager = new DataManager(new Database());
            new MainGUI(dataManager).setVisible(true);
        });
    }
}
