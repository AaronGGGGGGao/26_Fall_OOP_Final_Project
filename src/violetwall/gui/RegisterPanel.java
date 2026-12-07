package violetwall.gui;

import javax.swing.*;
import java.awt.*;

import violetwall.logic.DataManager;

/** Use case 11 Register Account. Creates a Student account only. */
public class RegisterPanel extends JPanel {
    private final MainGUI mainGUI;
    private final DataManager dataManager;
    private String username;
    private String password;

    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JPasswordField confirmField = new JPasswordField(18);
    private final JLabel errorLabel = new JLabel(" ");

    public RegisterPanel(MainGUI mainGUI, DataManager dataManager) {
        this.mainGUI = mainGUI;
        this.dataManager = dataManager;
        buildUi();
    }

    public void enterCredentials(String username, String password) {
        this.username = username == null ? "" : username.trim();
        this.password = password == null ? "" : password;
    }

    public void register() {
        String confirm = new String(confirmField.getPassword());
        enterCredentials(usernameField.getText(), new String(passwordField.getPassword()));

        // UI-level checks so the user sees which rule failed; DataManager
        // still validates everything again.
        if (password.length() < DataManager.MIN_PASSWORD_LENGTH) {
            showError("Password must be at least "
                    + DataManager.MIN_PASSWORD_LENGTH + " characters.");
            return;
        }
        if (password.length() > DataManager.MAX_PASSWORD_LENGTH) {
            showError("Password must be at most "
                    + DataManager.MAX_PASSWORD_LENGTH + " characters.");
            return;
        }
        if (password.isBlank()) {
            showError("Password cannot be only spaces.");
            return;
        }
        if (!password.equals(confirm)) {
            showError("Passwords do not match.");
            return;
        }
        if (dataManager.registerStudent(username, password)) {
            UiKit.showInfo(this, "Account created. Please log in.");
            clear();
            mainGUI.showPanel(mainGUI.getLoginPanel());
        } else {
            showError("Username is taken or invalid.");
        }
    }

    public void clear() {
        usernameField.setText("");
        passwordField.setText("");
        confirmField.setText("");
        errorLabel.setText(" ");
        username = null;
        password = null;
    }

    /** Shows the message in the red error line under the form. */
    private void showError(String message) {
        errorLabel.setText(message);
    }

    private void buildUi() {
        setLayout(new GridBagLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiKit.VIOLET_LIGHT, 2), UiKit.padding(24)));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 0, 4, 0);

        JLabel title = UiKit.title("Create a student account");
        errorLabel.setForeground(UiKit.ERROR);

        JButton registerButton = UiKit.primaryButton("Register");
        JButton backButton = new JButton("Back to log in");
        registerButton.addActionListener(e -> register());
        confirmField.addActionListener(e -> register());
        backButton.addActionListener(e -> {
            clear();
            mainGUI.showPanel(mainGUI.getLoginPanel());
        });

        c.gridy = 0; c.insets = new Insets(0, 0, 16, 0); form.add(title, c);
        c.insets = new Insets(4, 0, 4, 0);
        c.gridy = 1; form.add(new JLabel("Username"), c);
        c.gridy = 2; form.add(usernameField, c);
        c.gridy = 3; form.add(new JLabel("Password"), c);
        c.gridy = 4; form.add(passwordField, c);
        c.gridy = 5; form.add(UiKit.muted("At least " + DataManager.MIN_PASSWORD_LENGTH
                + " characters (max " + DataManager.MAX_PASSWORD_LENGTH + ")"), c);
        c.gridy = 6; form.add(new JLabel("Confirm password"), c);
        c.gridy = 7; form.add(confirmField, c);
        c.gridy = 8; form.add(errorLabel, c);
        c.gridy = 9; form.add(registerButton, c);
        c.gridy = 10; form.add(backButton, c);

        add(form);
    }
}
