package violetwall.gui;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import java.awt.*;

import violetwall.model.Category;

/**
 * Shared look-and-feel helpers so every panel looks consistent.
 * GUI-internal helper (not in the class diagram).
 */
public final class UiKit {
    public static final Color VIOLET = new Color(0x57, 0x06, 0x8C);   // NYU violet
    public static final Color VIOLET_LIGHT = new Color(0xEE, 0xE6, 0xF5);
    public static final Color MUTED = new Color(0x66, 0x66, 0x66);
    public static final Color ERROR = new Color(0xB0, 0x00, 0x20);

    public static final String ALL_CATEGORIES = "All categories";

    private UiKit() { }

    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 20f));
        return label;
    }

    public static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(MUTED);
        return label;
    }

    public static JButton primaryButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(VIOLET);
        button.setForeground(Color.WHITE);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        return button;
    }

    public static Border padding(int size) {
        return new EmptyBorder(size, size, size, size);
    }

    /** Text area that wraps words and cannot be edited, used for showing post content. */
    public static JTextArea readOnlyText() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setFont(UIManager.getFont("Label.font").deriveFont(14f));
        return area;
    }

    /** Combo box with "All categories" (value null) followed by the four categories. */
    public static JComboBox<Object> categoryFilterBox() {
        JComboBox<Object> box = new JComboBox<>();
        box.addItem(ALL_CATEGORIES);
        for (Category c : Category.values()) {
            box.addItem(c);
        }
        return box;
    }

    /** Returns the selected Category, or null when "All categories" is selected. */
    public static Category selectedCategory(JComboBox<Object> box) {
        Object item = box.getSelectedItem();
        return (item instanceof Category) ? (Category) item : null;
    }

    /**
     * Converts a category to the int id used by DataManager.getPosts(int).
     * Convention agreed with DataManager: 0 = all categories, otherwise ordinal() + 1.
     */
    public static int categoryId(Category category) {
        return category == null ? 0 : category.ordinal() + 1;
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "VioletWall", JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "VioletWall", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "VioletWall",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }
}
