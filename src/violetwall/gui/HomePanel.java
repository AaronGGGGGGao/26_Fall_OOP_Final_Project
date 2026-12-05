package violetwall.gui;

import javax.swing.*;
import java.awt.*;
import java.util.List;

import violetwall.logic.DataManager;
import violetwall.model.Post;

/** Use case 01 View Post (home feed) and the student's starting point. */
public class HomePanel extends JPanel {
    private final MainGUI mainGUI;
    private final DataManager dataManager;
    private int categoryId = 0;   // 0 = all categories, otherwise Category.ordinal() + 1

    private final JComboBox<Object> categoryBox = UiKit.categoryFilterBox();
    private final PostListView postList;
    private boolean updatingBox = false;

    public HomePanel(MainGUI mainGUI, DataManager dataManager) {
        this.mainGUI = mainGUI;
        this.dataManager = dataManager;
        this.postList = new PostListView(this::selectPost);
        buildUi();
    }

    public void selectCategory(int categoryId) {
        this.categoryId = categoryId;
        List<Post> posts = dataManager.getPosts(categoryId);
        displayPosts(posts);
    }

    public void selectPost(int postId) {
        mainGUI.showPost(postId);
    }

    public void openSearch() {
        mainGUI.showPanel(mainGUI.getSearchPanel());
    }

    public void openCreatePost() {
        mainGUI.showPanel(mainGUI.getCreatePostPanel());
    }

    public void openMyPosts() {
        mainGUI.showPanel(mainGUI.getMyPostsPanel());
    }

    /** Reloads the feed with the current category (called whenever Home is shown). */
    public void refresh() {
        selectCategory(categoryId);
    }

    public void clear() {
        categoryId = 0;
        updatingBox = true;
        categoryBox.setSelectedIndex(0);
        updatingBox = false;
        postList.clear();
    }

    private void displayPosts(List<Post> posts) {
        postList.setPosts(posts, "No posts in this category yet. Be the first to post!");
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 10));
        setBorder(UiKit.padding(16));

        JButton searchButton = new JButton("Search");
        JButton myPostsButton = new JButton("My Posts");
        JButton newPostButton = UiKit.primaryButton("+ New Post");
        JButton openButton = new JButton("Open selected post");

        searchButton.addActionListener(e -> openSearch());
        myPostsButton.addActionListener(e -> openMyPosts());
        newPostButton.addActionListener(e -> openCreatePost());
        openButton.addActionListener(e -> {
            int id = postList.getSelectedPostId();
            if (id != -1) selectPost(id);
        });
        categoryBox.addActionListener(e -> {
            if (!updatingBox) selectCategory(UiKit.categoryId(UiKit.selectedCategory(categoryBox)));
        });

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.add(UiKit.title("Home"));
        left.add(categoryBox);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.add(searchButton);
        right.add(myPostsButton);
        right.add(newPostButton);

        JPanel top = new JPanel(new BorderLayout());
        top.add(left, BorderLayout.WEST);
        top.add(right, BorderLayout.EAST);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(UiKit.muted("Double-click a post to open it."), BorderLayout.WEST);
        bottom.add(openButton, BorderLayout.EAST);

        add(top, BorderLayout.NORTH);
        add(postList, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }
}
