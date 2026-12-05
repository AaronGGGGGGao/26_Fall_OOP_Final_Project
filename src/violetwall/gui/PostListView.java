package violetwall.gui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.IntConsumer;

import violetwall.model.Post;

/**
 * Reusable list of posts used by HomePanel, SearchPanel and MyPostsPanel.
 * Double-click or Enter on a row calls onOpen with the post id.
 * GUI-internal helper (not in the class diagram).
 */
public class PostListView extends JPanel {
    private static final String LIST = "list";
    private static final String EMPTY = "empty";

    private final DefaultListModel<Post> model = new DefaultListModel<>();
    private final JList<Post> list = new JList<>(model);
    private final JLabel emptyLabel = UiKit.muted("");
    private final CardLayout layout = new CardLayout();

    public PostListView(IntConsumer onOpen) {
        setLayout(layout);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new PostCellRenderer());
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && getSelectedPostId() != -1) {
                    onOpen.accept(getSelectedPostId());
                }
            }
        });
        list.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "open");
        list.getActionMap().put("open", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (getSelectedPostId() != -1) {
                    onOpen.accept(getSelectedPostId());
                }
            }
        });

        emptyLabel.setHorizontalAlignment(SwingConstants.CENTER);
        add(new JScrollPane(list), LIST);
        add(emptyLabel, EMPTY);
    }

    /** Shows the posts, or emptyMessage when the list is null or empty. */
    public void setPosts(List<Post> posts, String emptyMessage) {
        model.clear();
        if (posts == null || posts.isEmpty()) {
            emptyLabel.setText(emptyMessage);
            layout.show(this, EMPTY);
            return;
        }
        for (Post p : posts) {
            model.addElement(p);
        }
        layout.show(this, LIST);
    }

    public void clear() {
        setPosts(null, "");
    }

    /** Returns the selected post id, or -1 if nothing is selected. */
    public int getSelectedPostId() {
        Post p = list.getSelectedValue();
        return p == null ? -1 : p.getPostId();
    }

    /** Two-line row: title, then category | author | likes. */
    private static class PostCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            Post p = (Post) value;
            String category = p.getCategory() == null ? "" : p.getCategory().getDisplayName();
            String meta = category + "  |  by " + safe(p.getPublicAuthorName())
                    + "  |  " + p.getLikeCount() + " likes";
            setText("<html><b>" + escape(p.getTitle()) + "</b><br>"
                    + "<span style='color:" + (isSelected ? "#ffffff" : "#666666") + "'>"
                    + escape(meta) + "</span></html>");
            setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
            if (isSelected) {
                setBackground(UiKit.VIOLET);
            }
            return this;
        }

        private static String safe(String s) {
            return s == null ? "Unknown" : s;
        }

        private static String escape(String s) {
            if (s == null) return "";
            return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }
    }
}
