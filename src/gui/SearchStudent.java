package gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import service.StudentService;
import service.StudentService.OperationResult;
import service.StudentService.Status;

/**
 * Phase 9: Search Student screen supporting USN only, Student Name only, or both (case-insensitive).
 */
public class SearchStudent extends JPanel {

    private final StudentService studentService;
    private final JTextField usnField;
    private final JTextField nameField;
    private final JButton searchButton;
    private final JButton clearButton;
    private final JLabel statusLabel;
    private final DefaultTableModel tableModel;
    private final JTable resultsTable;

    private boolean hasExecutedSearch;

    public SearchStudent(StudentService studentService) {
        if (studentService == null) {
            throw new IllegalArgumentException("StudentService must not be null.");
        }
        this.studentService = studentService;
        this.hasExecutedSearch = false;

        setLayout(new BorderLayout(0, 14));
        setBackground(UiStyles.PAGE_BG);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel("Search Student Records");
        title.setFont(UiStyles.SECTION_FONT);
        title.setForeground(UiStyles.TEXT_PRIMARY);

        JPanel criteriaCard = UiStyles.createCardPanel();
        criteriaCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.anchor = GridBagConstraints.WEST;

        usnField = UiStyles.createTextField();
        nameField = UiStyles.createTextField();
        searchButton = UiStyles.createPrimaryButton("Search");
        clearButton = UiStyles.createSecondaryButton("Clear");

        gbc.gridx = 0;
        gbc.gridy = 0;
        criteriaCard.add(UiStyles.createFieldLabel("USN"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        criteriaCard.add(usnField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        criteriaCard.add(UiStyles.createFieldLabel("Student Name"), gbc);

        gbc.gridx = 3;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        criteriaCard.add(nameField, gbc);

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttonBar.setOpaque(false);
        buttonBar.add(searchButton);
        buttonBar.add(clearButton);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(12, 8, 2, 8);
        criteriaCard.add(buttonBar, gbc);

        statusLabel = new JLabel("Enter USN, Student Name, or both to search.");
        statusLabel.setFont(UiStyles.SUBTITLE_FONT);
        statusLabel.setForeground(UiStyles.TEXT_MUTED);

        JPanel northSection = new JPanel(new BorderLayout(0, 10));
        northSection.setOpaque(false);
        northSection.add(title, BorderLayout.NORTH);
        northSection.add(criteriaCard, BorderLayout.CENTER);
        northSection.add(statusLabel, BorderLayout.SOUTH);

        tableModel = UiStyles.createReadOnlyTableModel(UiStyles.STUDENT_COLUMNS);
        resultsTable = UiStyles.createStyledTable(tableModel);
        JScrollPane scrollPane = new JScrollPane(resultsTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiStyles.BORDER_COLOR, 1));

        JPanel resultsCard = UiStyles.createCardPanel();
        resultsCard.setLayout(new BorderLayout());
        resultsCard.add(scrollPane, BorderLayout.CENTER);

        add(northSection, BorderLayout.NORTH);
        add(resultsCard, BorderLayout.CENTER);

        searchButton.addActionListener(e -> performSearch(true));
        clearButton.addActionListener(e -> clearSearch());
    }

    private void performSearch(boolean showFeedbackDialogOnMiss) {
        OperationResult result = studentService.searchStudents(usnField.getText(), nameField.getText());
        if (result.isSuccess()) {
            hasExecutedSearch = true;
            UiStyles.populateStudentTable(tableModel, result.getStudents());
            statusLabel.setText(result.getMessage());
        } else {
            tableModel.setRowCount(0);
            statusLabel.setText(result.getMessage());
            if (result.getStatus() == Status.INVALID_INPUT) {
                hasExecutedSearch = false;
                if (showFeedbackDialogOnMiss) {
                    UiStyles.showWarning(this, "Search Validation", result.getMessage());
                }
            } else {
                hasExecutedSearch = true;
                if (showFeedbackDialogOnMiss) {
                    UiStyles.showInfo(this, "No Matching Records", result.getMessage());
                }
            }
        }
    }

    /**
     * Re-runs the active search quietly if records were added, updated, or deleted.
     */
    public void refreshIfActive() {
        if (hasExecutedSearch) {
            performSearch(false);
        }
    }

    public void clearSearch() {
        hasExecutedSearch = false;
        usnField.setText("");
        nameField.setText("");
        tableModel.setRowCount(0);
        statusLabel.setText("Enter USN, Student Name, or both to search.");
        usnField.requestFocusInWindow();
    }

    public JTextField getUsnField() {
        return usnField;
    }

    public JTextField getNameField() {
        return nameField;
    }

    public JButton getSearchButton() {
        return searchButton;
    }

    public JButton getClearButton() {
        return clearButton;
    }

    public JLabel getStatusLabel() {
        return statusLabel;
    }

    public JTable getResultsTable() {
        return resultsTable;
    }
}
