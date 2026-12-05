package violetwall.gui;

import javax.swing.*;
import java.awt.*;
import java.util.List;

import violetwall.logic.DataManager;
import violetwall.model.Post;

/** Use cases 14 Browse Own Posts and 05b Delete Own Post (from My Posts). */
public class MyPostsPanel extends JPanel {
    private final MainGUI mainGUI;
    private final DataManager dataManager;

    private final PostListView postList;

    public MyPostsPanel(MainGUI mainGUI, DataManager dataManager) {
        this.mainGUI = mainGUI;
        this.dataManager = dataManager;
        this.postList = new PostListView(mainGUI::showPost);
        buildUi();
    }

    public void loadMyPosts() {
        List<Post> posts = dataManager.getOwnPosts();
        displayPosts(posts);
    }

    public void deletePost(int postId) {
        if (!UiKit.confirm(this, "Delete this post? This cannot be undone.")) {
            return;
        }
        if (dataManager.deleteOwnPost(postId)) {
            reloadMyPosts();
        } else {
            showError("Cannot delete post");
        }
    }

    public void clear() {
        postList.clear();
    }

    private void displayPosts(List<Post> posts) {
        postList.setPosts(posts, "You haven't posted anything yet.");
    }

    private void reloadMyPosts() {
        loadMyPosts();
    }

    private void showError(String message) {
        UiKit.showError(this, message);
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 10));
        setBorder(UiKit.padding(16));

        JButton openButton = new JButton("Open");
        JButton deleteButton = new JButton("Delete");
        deleteButton.setForeground(UiKit.ERROR);

        openButton.addActionListener(e -> {
            int id = postList.getSelectedPostId();
            if (id != -1) mainGUI.showPost(id);
        });
        deleteButton.addActionListener(e -> {
            int id = postList.getSelectedPostId();
            if (id == -1) {
                showError("Select a post first.");
            } else {
                deletePost(id);
            }
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(openButton);
        buttons.add(deleteButton);

        JPanel top = new JPanel(new BorderLayout());
        top.add(UiKit.title("My Posts"), BorderLayout.WEST);
        top.add(UiKit.muted("Anonymous posts are shown here too; only you can see they are yours."),
                BorderLayout.SOUTH);

        add(top, BorderLayout.NORTH);
        add(postList, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }
}
