package violetwall.gui;

import javax.swing.*;
import java.awt.*;

import violetwall.logic.DataManager;
import violetwall.model.Role;
import violetwall.model.User;

/**
 * The single application window. All screens are JPanels inside a CardLayout;
 * switching screens never opens a new window.
 */
public class MainGUI extends JFrame {
    private final DataManager dataManager;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);

    private final HomePanel homePanel;
    private final SearchPanel searchPanel;
    private final CreatePostPanel createPostPanel;
    private final PostDetailPanel postDetailPanel;
    private final MyPostsPanel myPostsPanel;
    private final ReportPanel reportPanel;
    private final LoginPanel loginPanel;
    private final RegisterPanel registerPanel;

    // Top bar, only visible while someone is logged in.
    private final JPanel navBar = new JPanel(new BorderLayout());
    private final JButton homeButton = new JButton("Home");
    private final JLabel userLabel = new JLabel();

    public MainGUI(DataManager dataManager) {
        super("VioletWall - NYU Community Forum");
        this.dataManager = dataManager;

        homePanel = new HomePanel(this, dataManager);
        searchPanel = new SearchPanel(this, dataManager);
        createPostPanel = new CreatePostPanel(this, dataManager);
        postDetailPanel = new PostDetailPanel(this, dataManager);
        myPostsPanel = new MyPostsPanel(this, dataManager);
        reportPanel = new ReportPanel(dataManager);
        loginPanel = new LoginPanel(this, dataManager);
        registerPanel = new RegisterPanel(this, dataManager);

        addCard(homePanel);
        addCard(searchPanel);
        addCard(createPostPanel);
        addCard(postDetailPanel);
        addCard(myPostsPanel);
        addCard(reportPanel);
        addCard(loginPanel);
        addCard(registerPanel);

        buildNavBar();

        setLayout(new BorderLayout());
        add(navBar, BorderLayout.NORTH);
        add(cards, BorderLayout.CENTER);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 650);
        setMinimumSize(new Dimension(700, 500));
        setLocationRelativeTo(null);

        navBar.setVisible(false);
        showPanel(loginPanel);
    }

    // ---------- public API from the class diagram ----------

    /** Switches the visible screen. Panels that show live data are refreshed first. */
    public void showPanel(JPanel panel) {
        if (panel == homePanel) {
            homePanel.refresh();
        } else if (panel == myPostsPanel) {
            myPostsPanel.loadMyPosts();
        } else if (panel == reportPanel) {
            reportPanel.openReports();
        } else if (panel == createPostPanel) {
            createPostPanel.reset();
        }
        cardLayout.show(cards, panel.getName());
    }

    /** Opens a post in PostDetailPanel, or shows an error if it is unavailable. */
    public void showPost(int postId) {
        if (postDetailPanel.loadPost(postId)) {
            showPanel(postDetailPanel);
        } else {
            showError("Post unavailable");
        }
    }

    public void showHome() {
        showPanel(homePanel);
    }

    /** Called after a successful login. */
    public void openRoleHome(Role role) {
        User user = dataManager.getCurrentUser();
        userLabel.setText(user == null ? "" : "Signed in as " + user.getUsername()
                + (role == Role.ADMINISTRATOR ? " (Administrator)" : ""));
        homeButton.setVisible(role == Role.STUDENT);
        navBar.setVisible(true);
        showPanel(getStartPanel(role));
    }

    public void logout() {
        dataManager.logout();
        clearSessionViews();
        navBar.setVisible(false);
        showPanel(loginPanel);
    }

    // ---------- accessors so panels can navigate to each other ----------

    public SearchPanel getSearchPanel() { return searchPanel; }
    public CreatePostPanel getCreatePostPanel() { return createPostPanel; }
    public MyPostsPanel getMyPostsPanel() { return myPostsPanel; }
    public LoginPanel getLoginPanel() { return loginPanel; }
    public RegisterPanel getRegisterPanel() { return registerPanel; }

    // ---------- private helpers ----------

    private JPanel getStartPanel(Role role) {
        return role == Role.ADMINISTRATOR ? reportPanel : homePanel;
    }

    /** Wipes everything that belonged to the user who just logged out. */
    private void clearSessionViews() {
        homePanel.clear();
        searchPanel.clear();
        createPostPanel.reset();
        postDetailPanel.clear();
        myPostsPanel.clear();
        reportPanel.clear();
        loginPanel.clear();
        registerPanel.clear();
        userLabel.setText("");
    }

    private void showError(String message) {
        UiKit.showError(this, message);
    }

    private void addCard(JPanel panel) {
        panel.setName(panel.getClass().getSimpleName());
        cards.add(panel, panel.getName());
    }

    private void buildNavBar() {
        navBar.setBackground(UiKit.VIOLET);
        navBar.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

        JLabel brand = new JLabel("VioletWall");
        brand.setForeground(Color.WHITE);
        brand.setFont(brand.getFont().deriveFont(Font.BOLD, 18f));

        userLabel.setForeground(Color.WHITE);

        JButton logoutButton = new JButton("Log out");
        homeButton.addActionListener(e -> showHome());
        logoutButton.addActionListener(e -> logout());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(userLabel);
        right.add(homeButton);
        right.add(logoutButton);

        navBar.add(brand, BorderLayout.WEST);
        navBar.add(right, BorderLayout.EAST);
    }
}
