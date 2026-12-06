package violetwall.gui;

import javax.swing.*;
import java.awt.*;

import violetwall.logic.DataManager;
import violetwall.model.User;

/** Use case 12 Login. Also the entry point to Register. */
public class LoginPanel extends JPanel {
    private final MainGUI mainGUI;
    private final DataManager dataManager;
    private String username;
    private String password;

    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JLabel errorLabel = new JLabel(" ");

    public LoginPanel(MainGUI mainGUI, DataManager dataManager) {
        this.mainGUI = mainGUI;
        this.dataManager = dataManager;
        buildUi();
    }

    public void openRegister() {
        clear();
        mainGUI.showPanel(mainGUI.getRegisterPanel());
    }

    public void enterCredentials(String username, String password) {
        this.username = username == null ? "" : username.trim();
        this.password = password == null ? "" : password;
    }

    public void login() {
        enterCredentials(usernameField.getText(), new String(passwordField.getPassword()));
        User user = dataManager.login(username, password);
        if (user == null) {
            showError("Invalid username or password.");
            passwordField.setText("");
            return;
        }
        clear();
        mainGUI.openRoleHome(user.getRole());
    }

    /** Empties the form (called on logout and after login). */
    public void clear() {
        usernameField.setText("");
        passwordField.setText("");
        errorLabel.setText(" ");
        username = null;
        password = null;
    }

    /** Shows the message in the red error line under the form. */
    private void showError(String message) {
        errorLabel.setText(message);
    }

    private void buildUi() {
        setLayout(new GridBagLayout());   // centers the card

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiKit.VIOLET_LIGHT, 2), UiKit.padding(24)));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 0, 4, 0);

        JLabel brand = UiKit.title("VioletWall");
        brand.setForeground(UiKit.VIOLET);
        brand.setFont(brand.getFont().deriveFont(28f));
        brand.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel subtitle = UiKit.muted("NYU Community Forum");
        subtitle.setHorizontalAlignment(SwingConstants.CENTER);

        errorLabel.setForeground(UiKit.ERROR);

        JButton loginButton = UiKit.primaryButton("Log in");
        JButton registerButton = new JButton("Create an account");
        loginButton.addActionListener(e -> login());
        registerButton.addActionListener(e -> openRegister());
        passwordField.addActionListener(e -> login());   // Enter key
        usernameField.addActionListener(e -> passwordField.requestFocusInWindow());

        c.gridy = 0; form.add(brand, c);
        c.gridy = 1; c.insets = new Insets(0, 0, 16, 0); form.add(subtitle, c);
        c.insets = new Insets(4, 0, 4, 0);
        c.gridy = 2; form.add(new JLabel("Username"), c);
        c.gridy = 3; form.add(usernameField, c);
        c.gridy = 4; form.add(new JLabel("Password"), c);
        c.gridy = 5; form.add(passwordField, c);
        c.gridy = 6; form.add(errorLabel, c);
        c.gridy = 7; form.add(loginButton, c);
        c.gridy = 8; form.add(registerButton, c);

        add(form);
    }
}
