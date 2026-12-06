package violetwall.gui;

import javax.swing.*;
import java.awt.*;
import java.util.List;

import violetwall.logic.DataManager;
import violetwall.model.Category;
import violetwall.model.Post;

/** Use case 02 Search Posts. */
public class SearchPanel extends JPanel {
    private final MainGUI mainGUI;
    private final DataManager dataManager;
    private String keyword;
    private Category category;    // null = any category

    private final JTextField keywordField = new JTextField(24);
    private final JComboBox<Object> categoryBox = UiKit.categoryFilterBox();
    private final PostListView results;

    public SearchPanel(MainGUI mainGUI, DataManager dataManager) {
        this.mainGUI = mainGUI;
        this.dataManager = dataManager;
        this.results = new PostListView(this.mainGUI::showPost);
        buildUi();
    }

    public void enterFilters(String keyword, Category category) {
        this.keyword = keyword == null ? "" : keyword.trim();
        this.category = category;
    }

    public void search() {
        enterFilters(keywordField.getText(), UiKit.selectedCategory(categoryBox));
        List<Post> posts = dataManager.searchPosts(keyword, category);
        displayResults(posts);
    }

    public void clear() {
        keywordField.setText("");
        categoryBox.setSelectedIndex(0);
        keyword = null;
        category = null;
        results.clear();
    }

    private void displayResults(List<Post> posts) {
        results.setPosts(posts, "No posts match \"" + keyword + "\".");
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 10));
        setBorder(UiKit.padding(16));

        JButton searchButton = UiKit.primaryButton("Search");
        searchButton.addActionListener(e -> search());
        keywordField.addActionListener(e -> search());   // Enter key

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.add(new JLabel("Keyword:"));
        bar.add(keywordField);
        bar.add(categoryBox);
        bar.add(searchButton);

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.add(UiKit.title("Search Posts"), BorderLayout.NORTH);
        top.add(bar, BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(results, BorderLayout.CENTER);
        add(UiKit.muted("Searches titles and content. Double-click a result to open it."),
                BorderLayout.SOUTH);
    }
}
