package violetwall.gui;

import javax.swing.*;
import java.awt.*;

import violetwall.logic.DataManager;
import violetwall.model.Category;
import violetwall.model.Post;

/** Use cases 03 Create Post, 04 Disable Comment, 15 Post Anonymously. */
public class CreatePostPanel extends JPanel {
    private static final String CHOOSE = "-- Choose a category --";

    private final MainGUI mainGUI;
    private final DataManager dataManager;
    private String title;
    private String content;
    private Category category;
    private boolean anonymous;
    private boolean commentsEnabled = true;   // comments are on by default

    private final JTextField titleField = new JTextField();
    private final JTextArea contentArea = new JTextArea(10, 40);
    private final JComboBox<Object> categoryBox = new JComboBox<>();
    private final JCheckBox anonymousBox = new JCheckBox("Post anonymously");
    private final JCheckBox disableCommentsBox = new JCheckBox("Disable comments");

    public CreatePostPanel(MainGUI mainGUI, DataManager dataManager) {
        this.mainGUI = mainGUI;
        this.dataManager = dataManager;
        buildUi();
    }

    public void enterPost(String title, String content, Category category) {
        this.title = title == null ? "" : title.trim();
        this.content = content == null ? "" : content.trim();
        this.category = category;
    }

    public void setAnonymous(boolean anonymous) {
        this.anonymous = anonymous;
    }

    public void setCommentsEnabled(boolean commentsEnabled) {
        this.commentsEnabled = commentsEnabled;
    }

    public void submit() {
        Object selected = categoryBox.getSelectedItem();
        enterPost(titleField.getText(), contentArea.getText(),
                selected instanceof Category ? (Category) selected : null);
        setAnonymous(anonymousBox.isSelected());
        setCommentsEnabled(!disableCommentsBox.isSelected());

        if (category == null) {
            showError("Please choose a category.");
            return;
        }
        Post savedPost = dataManager.createPost(title, content, category, anonymous, commentsEnabled);
        if (savedPost == null) {
            showError("Invalid post. Please check the title and content.");
            return;
        }
        reset();
        mainGUI.showPost(savedPost.getPostId());
    }

    /** Clears the draft (called each time the panel is opened and on logout). */
    public void reset() {
        titleField.setText("");
        contentArea.setText("");
        categoryBox.setSelectedIndex(0);
        anonymousBox.setSelected(false);
        disableCommentsBox.setSelected(false);
        title = null;
        content = null;
        category = null;
        anonymous = false;
        commentsEnabled = true;
    }

    private void showError(String message) {
        UiKit.showError(this, message);
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 12));
        setBorder(UiKit.padding(16));

        categoryBox.addItem(CHOOSE);
        for (Category c : Category.values()) {
            categoryBox.addItem(c);
        }
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.NORTHWEST;

        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Title"), c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; form.add(titleField, c);

        c.gridx = 0; c.gridy = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        form.add(new JLabel("Category"), c);
        c.gridx = 1; form.add(categoryBox, c);

        c.gridx = 0; c.gridy = 2; form.add(new JLabel("Content"), c);
        c.gridx = 1; c.weightx = 1; c.weighty = 1; c.fill = GridBagConstraints.BOTH;
        form.add(new JScrollPane(contentArea), c);

        JPanel options = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        options.add(anonymousBox);
        options.add(disableCommentsBox);
        c.gridx = 1; c.gridy = 3; c.weighty = 0; c.fill = GridBagConstraints.HORIZONTAL;
        form.add(options, c);

        JButton submitButton = UiKit.primaryButton("Submit");
        JButton cancelButton = new JButton("Cancel");
        submitButton.addActionListener(e -> submit());
        cancelButton.addActionListener(e -> mainGUI.showHome());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(cancelButton);
        buttons.add(submitButton);

        add(UiKit.title("New Post"), BorderLayout.NORTH);
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }
}
