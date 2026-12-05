package violetwall.gui;

import javax.swing.*;
import java.awt.*;
import java.util.List;

import violetwall.logic.DataManager;
import violetwall.model.Post;
import violetwall.model.Report;

/** Administrator home. Use cases 09 Process Report and 10 Remove Post. */
public class ReportPanel extends JPanel {
    private final DataManager dataManager;
    private int reportId = -1;
    private Report report;

    private final DefaultListModel<Report> reportModel = new DefaultListModel<>();
    private final JList<Report> reportList = new JList<>(reportModel);
    private final JLabel emptyLabel = UiKit.muted("No pending reports.");
    private final CardLayout listCards = new CardLayout();
    private final JPanel listArea = new JPanel(listCards);

    private final JLabel reasonLabel = new JLabel();
    private final JLabel postTitleLabel = UiKit.title("");
    private final JLabel postMetaLabel = UiKit.muted("");
    private final JTextArea postContentArea = UiKit.readOnlyText();
    private final JButton processedButton = new JButton("Mark processed (keep post)");
    private final JButton removeButton = new JButton("Remove post");
    private final JPanel detailArea = new JPanel(new BorderLayout(0, 10));
    private final JLabel noSelectionLabel = UiKit.muted("Select a report to review it.");

    private boolean reloading = false;

    public ReportPanel(DataManager dataManager) {
        this.dataManager = dataManager;
        buildUi();
    }

    public void openReports() {
        List<Report> reports = dataManager.getPendingReports();
        displayReports(reports);
    }

    public void selectReport(int reportId) {
        Report loaded = dataManager.getReportDetails(reportId);
        if (loaded == null) {
            showError("Report unavailable");
            return;
        }
        this.reportId = reportId;
        this.report = loaded;
        displayReportDetails(loaded);
    }

    public void markProcessed() {
        if (report == null) return;
        if (dataManager.processReport(reportId)) {
            reloadReports();
        } else {
            showError("Cannot process report");
        }
    }

    public void removePost() {
        if (report == null) return;
        if (!UiKit.confirm(this, "Remove this post from the forum and close the report?")) {
            return;
        }
        if (dataManager.removeReportedPost(reportId)) {
            reloadReports();
        } else {
            showError("Cannot remove post");
        }
    }

    public void clear() {
        reportModel.clear();
        clearDetails();
    }

    // ---------- private helpers ----------

    private void displayReports(List<Report> reports) {
        reloading = true;
        reportModel.clear();
        if (reports != null) {
            for (Report r : reports) reportModel.addElement(r);
        }
        reloading = false;
        listCards.show(listArea, reportModel.isEmpty() ? "empty" : "list");
        clearDetails();
    }

    private void displayReportDetails(Report report) {
        reasonLabel.setText("<html><b>Reason:</b> " + escape(report.getReason()) + "</html>");
        Post p = report.getPost();
        if (p != null) {
            postTitleLabel.setText(p.getTitle());
            String category = p.getCategory() == null ? "" : p.getCategory().getDisplayName();
            // Admins may need the real author; post.getAuthorId() is retained even when anonymous.
            postMetaLabel.setText(category + "  |  shown as " + p.getPublicAuthorName()
                    + "  |  author id " + p.getAuthorId() + "  |  status " + p.getStatus());
            postContentArea.setText(p.getContent());
            postContentArea.setCaretPosition(0);
        }
        setDetailVisible(true);
    }

    private void reloadReports() {
        openReports();
    }

    private void clearDetails() {
        reportId = -1;
        report = null;
        reportList.clearSelection();
        setDetailVisible(false);
    }

    private void setDetailVisible(boolean visible) {
        detailArea.setVisible(visible);
        noSelectionLabel.setVisible(!visible);
    }

    private void showError(String message) {
        UiKit.showError(this, message);
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 10));
        setBorder(UiKit.padding(16));

        reportList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        reportList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean sel, boolean focus) {
                super.getListCellRendererComponent(list, value, index, sel, focus);
                Report r = (Report) value;
                String title = r.getPost() == null ? "Post #" + r.getPostId() : r.getPost().getTitle();
                setText("<html><b>Report #" + r.getReportId() + "</b><br>" + escape(title) + "</html>");
                setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
                if (sel) setBackground(UiKit.VIOLET);
                return this;
            }
        });
        reportList.addListSelectionListener(e -> {
            if (reloading || e.getValueIsAdjusting()) return;
            Report r = reportList.getSelectedValue();
            if (r != null) selectReport(r.getReportId());
        });

        emptyLabel.setHorizontalAlignment(SwingConstants.CENTER);
        listArea.add(new JScrollPane(reportList), "list");
        listArea.add(emptyLabel, "empty");
        listArea.setPreferredSize(new Dimension(260, 0));

        processedButton.addActionListener(e -> markProcessed());
        removeButton.addActionListener(e -> removePost());
        removeButton.setForeground(UiKit.ERROR);

        JPanel postHeader = new JPanel(new BorderLayout(0, 4));
        postHeader.add(reasonLabel, BorderLayout.NORTH);
        postHeader.add(postTitleLabel, BorderLayout.CENTER);
        postHeader.add(postMetaLabel, BorderLayout.SOUTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(processedButton);
        buttons.add(removeButton);

        JScrollPane contentScroll = new JScrollPane(postContentArea);
        contentScroll.setBorder(BorderFactory.createLineBorder(UiKit.VIOLET_LIGHT));
        detailArea.add(postHeader, BorderLayout.NORTH);
        detailArea.add(contentScroll, BorderLayout.CENTER);
        detailArea.add(buttons, BorderLayout.SOUTH);

        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 0));
        noSelectionLabel.setHorizontalAlignment(SwingConstants.CENTER);
        right.add(noSelectionLabel, BorderLayout.NORTH);
        right.add(detailArea, BorderLayout.CENTER);

        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> reloadReports());
        JPanel top = new JPanel(new BorderLayout());
        top.add(UiKit.title("Pending Reports"), BorderLayout.WEST);
        top.add(refreshButton, BorderLayout.EAST);

        add(top, BorderLayout.NORTH);
        add(listArea, BorderLayout.WEST);
        add(right, BorderLayout.CENTER);
    }
}
