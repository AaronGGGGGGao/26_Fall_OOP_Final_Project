package violetwall.gui;

import javax.swing.*;
import java.awt.*;

import violetwall.logic.DataManager;
import violetwall.model.Comment;
import violetwall.model.Post;
import violetwall.model.User;

/**
 * Shows one post with its comments.
 * Use cases 01 View Post (detail), 05a Delete Own Post, 06 Like/Unlike,
 * 07 Comment on Post, 08 Report Post.
 */
public class PostDetailPanel extends JPanel {
    private final MainGUI mainGUI;
    private final DataManager dataManager;
    private int postId = -1;
    private Post post;
    private String commentContent;
    private boolean commentAnonymous;
    private String reason;

    private final JLabel titleLabel = UiKit.title("");
    private final JLabel metaLabel = UiKit.muted("");
    private final JTextArea contentArea = UiKit.readOnlyText();
    private final JButton likeButton = new JButton();
    private final JButton reportButton = new JButton("Report");
    private final JButton deleteButton = new JButton("Delete");
    private final JPanel commentsBox = new JPanel();
    private final JLabel noCommentsLabel = UiKit.muted("No comments yet.");
    private final JTextArea commentInput = new JTextArea(3, 40);
    private final JCheckBox commentAnonymousBox = new JCheckBox("Comment anonymously");
    private final JButton submitCommentButton = UiKit.primaryButton("Post comment");
    private final JLabel commentsDisabledLabel = UiKit.muted("Comments are disabled for this post.");
    private final JPanel commentForm = new JPanel(new BorderLayout(0, 6));

    public PostDetailPanel(MainGUI mainGUI, DataManager dataManager) {
        this.mainGUI = mainGUI;
        this.dataManager = dataManager;
        buildUi();
    }

    /** Loads the post from DataManager. Returns false if it is unavailable. */
    public boolean loadPost(int postId) {
        Post loaded = dataManager.getPostDetails(postId);
        if (loaded == null) {
            return false;
        }
        this.postId = postId;
        this.post = loaded;
        displayPost(loaded);
        return true;
    }

    public void deletePost() {
        if (!UiKit.confirm(this, "Delete this post? This cannot be undone.")) {
            return;
        }
        if (dataManager.deleteOwnPost(postId)) {
            mainGUI.showHome();
        } else {
            showError("Cannot delete post");
        }
    }

    public void clickLike() {
        int count = dataManager.toggleLike(postId);
        if (count < 0) {
            showError("Cannot update like");
            return;
        }
        // toggleLike returns only the new count; the new liked state is the
        // opposite of the old one. Keep both on the Post object.
        post.setLiked(!post.isLiked());
        post.setLikeCount(count);
        updateLikeButton(post.isLiked(), count);
    }

    public void enterComment(String content) {
        this.commentContent = content == null ? "" : content.trim();
    }

    public void setCommentAnonymous(boolean anonymous) {
        this.commentAnonymous = anonymous;
    }

    public void submitComment() {
        enterComment(commentInput.getText());
        setCommentAnonymous(commentAnonymousBox.isSelected());
        Comment savedComment = dataManager.addComment(postId, commentContent, commentAnonymous);
        if (savedComment == null) {
            showError("Cannot add comment");
            return;
        }
        displayComment(savedComment);
        commentInput.setText("");
        commentAnonymousBox.setSelected(false);
    }

    public void openReportForm() {
        String input = JOptionPane.showInputDialog(this,
                "Why are you reporting this post?", "Report Post", JOptionPane.PLAIN_MESSAGE);
        if (input == null) {
            return;   // cancelled
        }
        enterReason(input);
        submitReport();
    }

    public void enterReason(String reason) {
        this.reason = reason == null ? "" : reason.trim();
    }

    public void submitReport() {
        if (dataManager.reportPost(postId, reason)) {
            showReportConfirmation();
        } else {
            showError("Cannot submit report");
        }
    }

    public void clear() {
        postId = -1;
        post = null;
        commentContent = null;
        reason = null;
        titleLabel.setText("");
        metaLabel.setText("");
        contentArea.setText("");
        commentsBox.removeAll();
        commentInput.setText("");
        commentAnonymousBox.setSelected(false);
    }

    // ---------- private display helpers ----------

    private void displayPost(Post post) {
        titleLabel.setText(post.getTitle());
        String category = post.getCategory() == null ? "" : post.getCategory().getDisplayName();
        metaLabel.setText(category + "  |  by " + post.getPublicAuthorName());
        contentArea.setText(post.getContent());
        contentArea.setCaretPosition(0);

        updateLikeButton(post.isLiked(), post.getLikeCount());

        User me = dataManager.getCurrentUser();
        deleteButton.setVisible(me != null && me.getUserId() == post.getAuthorId());

        commentsBox.removeAll();
        if (post.getComments() == null || post.getComments().isEmpty()) {
            commentsBox.add(noCommentsLabel);
        } else {
            for (Comment c : post.getComments()) {
                addCommentRow(c);
            }
        }

        boolean open = post.isCommentsEnabled();
        commentForm.setVisible(open);
        commentsDisabledLabel.setVisible(!open);
        commentInput.setText("");
        commentAnonymousBox.setSelected(false);

        commentsBox.revalidate();
        commentsBox.repaint();
    }

    private void updateLikeButton(boolean liked, int count) {
        likeButton.setText((liked ? "Liked" : "Like") + " (" + count + ")");
        likeButton.setForeground(liked ? UiKit.VIOLET : null);
    }

    private void displayComment(Comment savedComment) {
        commentsBox.remove(noCommentsLabel);
        addCommentRow(savedComment);
        commentsBox.revalidate();
        commentsBox.repaint();
    }

    private void addCommentRow(Comment c) {
        JPanel row = new JPanel(new BorderLayout(0, 2));
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiKit.VIOLET_LIGHT),
                BorderFactory.createEmptyBorder(6, 0, 6, 0)));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel author = new JLabel(commentAuthor(c));
        author.setFont(author.getFont().deriveFont(Font.BOLD));
        JTextArea text = UiKit.readOnlyText();
        text.setText(c.getContent());
        row.add(author, BorderLayout.NORTH);
        row.add(text, BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height + 40));
        commentsBox.add(row);
    }

    /** Anonymous comments never reveal the author. */
    private String commentAuthor(Comment c) {
        if (c.isAnonymous()) {
            return "Anonymous";
        }
        User me = dataManager.getCurrentUser();
        if (me != null && me.getUserId() == c.getAuthorId()) {
            return "You";
        }
        String name = c.getPublicAuthorName();
        return (name == null || name.isBlank()) ? "Student #" + c.getAuthorId() : name;
    }

    private void showReportConfirmation() {
        UiKit.showInfo(this, "Thanks. Your report was sent to the administrators.");
    }

    private void showError(String message) {
        UiKit.showError(this, message);
    }

    private void buildUi() {
        setLayout(new BorderLayout());

        likeButton.addActionListener(e -> clickLike());
        reportButton.addActionListener(e -> openReportForm());
        deleteButton.addActionListener(e -> deletePost());
        deleteButton.setForeground(UiKit.ERROR);
        submitCommentButton.addActionListener(e -> submitComment());

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(UiKit.padding(16));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.add(likeButton);
        actions.add(reportButton);
        actions.add(deleteButton);

        commentsBox.setLayout(new BoxLayout(commentsBox, BoxLayout.Y_AXIS));

        commentInput.setLineWrap(true);
        commentInput.setWrapStyleWord(true);
        JPanel commentButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        commentButtons.add(commentAnonymousBox);
        commentButtons.add(submitCommentButton);
        commentForm.add(new JScrollPane(commentInput), BorderLayout.CENTER);
        commentForm.add(commentButtons, BorderLayout.SOUTH);

        JLabel commentsTitle = new JLabel("Comments");
        commentsTitle.setFont(commentsTitle.getFont().deriveFont(Font.BOLD, 15f));

        for (JComponent comp : new JComponent[]{titleLabel, metaLabel, contentArea, actions,
                commentsTitle, commentsBox, commentsDisabledLabel, commentForm}) {
            comp.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        body.add(titleLabel);
        body.add(Box.createVerticalStrut(4));
        body.add(metaLabel);
        body.add(Box.createVerticalStrut(12));
        body.add(contentArea);
        body.add(Box.createVerticalStrut(12));
        body.add(actions);
        body.add(Box.createVerticalStrut(20));
        body.add(new JSeparator());
        body.add(Box.createVerticalStrut(8));
        body.add(commentsTitle);
        body.add(Box.createVerticalStrut(6));
        body.add(commentsBox);
        body.add(Box.createVerticalStrut(10));
        body.add(commentsDisabledLabel);
        body.add(commentForm);

        // Wrap so the BoxLayout content sticks to the top and tracks the viewport width.
        JPanel wrapper = new ScrollablePanel(new BorderLayout());
        wrapper.add(body, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(wrapper);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    /** Panel that follows the scroll pane's width, so long text wraps instead of scrolling sideways. */
    private static class ScrollablePanel extends JPanel implements Scrollable {
        ScrollablePanel(LayoutManager layout) { super(layout); }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
