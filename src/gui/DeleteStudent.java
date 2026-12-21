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
import javax.swing.JTextArea;
import javax.swing.JTextField;
import model.Student;
import service.StudentService;
import service.StudentService.OperationResult;

/**
 * Phase 11: Delete Student screen with complete details preview and explicit confirmation dialog.
 */
public class DeleteStudent extends JPanel {

    private final StudentService studentService;
    private final Runnable onDataChanged;

    private final JTextField searchUsnField;
    private final JButton searchButton;
    private final JTextField usnField;
    private final JTextField nameField;
    private final JTextField departmentField;
    private final JTextField semesterField;
    private final JTextField genderField;
    private final JTextField phoneField;
    private final JTextField emailField;
    private final JTextArea addressArea;
    private final JButton deleteButton;
    private final JButton clearButton;

    private String loadedUsn;

    public DeleteStudent(StudentService studentService) {
        this(studentService, () -> {});
    }

    public DeleteStudent(StudentService studentService, Runnable onDataChanged) {
        if (studentService == null) {
            throw new IllegalArgumentException("StudentService must not be null.");
        }
        this.studentService = studentService;
        this.onDataChanged = onDataChanged == null ? () -> {} : onDataChanged;

        setLayout(new BorderLayout(0, 14));
        setBackground(UiStyles.PAGE_BG);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel("Delete Student Record");
        title.setFont(UiStyles.SECTION_FONT);
        title.setForeground(UiStyles.TEXT_PRIMARY);

        JPanel lookupCard = UiStyles.createCardPanel();
        lookupCard.setLayout(new FlowLayout(FlowLayout.LEFT, 12, 4));
        lookupCard.add(UiStyles.createFieldLabel("Find by USN:"));
        searchUsnField = UiStyles.createTextField();
        searchButton = UiStyles.createPrimaryButton("Search Student");
        lookupCard.add(searchUsnField);
        lookupCard.add(searchButton);

        JPanel detailsCard = UiStyles.createCardPanel();
        detailsCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 10, 7, 10);
        gbc.anchor = GridBagConstraints.WEST;

        usnField = createReadOnlyField();
        nameField = createReadOnlyField();
        departmentField = createReadOnlyField();
        semesterField = createReadOnlyField();
        genderField = createReadOnlyField();
        phoneField = createReadOnlyField();
        emailField = createReadOnlyField();
        addressArea = UiStyles.createTextArea();
        addressArea.setEditable(false);
        addressArea.setBackground(UiStyles.READONLY_BG);
        JScrollPane addressScroll = UiStyles.wrapTextArea(addressArea);

        int row = 0;
        addDetailRow(detailsCard, gbc, row++, "USN", usnField);
        addDetailRow(detailsCard, gbc, row++, "Student Name", nameField);
        addDetailRow(detailsCard, gbc, row++, "Department", departmentField);
        addDetailRow(detailsCard, gbc, row++, "Semester", semesterField);
        addDetailRow(detailsCard, gbc, row++, "Gender", genderField);
        addDetailRow(detailsCard, gbc, row++, "Phone Number", phoneField);
        addDetailRow(detailsCard, gbc, row++, "Email Address", emailField);
        addDetailRow(detailsCard, gbc, row++, "Address", addressScroll);

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        actionBar.setOpaque(false);
        deleteButton = UiStyles.createDangerButton("Delete Student");
        deleteButton.setEnabled(false);
        clearButton = UiStyles.createSecondaryButton("Clear");
        actionBar.add(deleteButton);
        actionBar.add(clearButton);

        gbc.gridx = 1;
        gbc.gridy = row;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(14, 10, 4, 10);
        detailsCard.add(actionBar, gbc);

        JPanel contentStack = new JPanel(new BorderLayout(0, 12));
        contentStack.setOpaque(false);
        contentStack.add(title, BorderLayout.NORTH);
        contentStack.add(lookupCard, BorderLayout.CENTER);
        contentStack.add(detailsCard, BorderLayout.SOUTH);

        add(contentStack, BorderLayout.NORTH);

        searchButton.addActionListener(e -> handleFindStudent());
        deleteButton.addActionListener(e -> handleDeleteStudent());
        clearButton.addActionListener(e -> clearForm());
    }

    private static JTextField createReadOnlyField() {
        JTextField field = UiStyles.createTextField();
        field.setEditable(false);
        field.setBackground(UiStyles.READONLY_BG);
        return field;
    }

    private static void addDetailRow(JPanel panel, GridBagConstraints gbc, int row,
                                     String labelText, java.awt.Component component) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(UiStyles.createFieldLabel(labelText), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(component, gbc);
    }

    private void handleFindStudent() {
        String usnQuery = searchUsnField.getText() == null ? "" : searchUsnField.getText().trim();
        if (usnQuery.isEmpty()) {
            UiStyles.showWarning(this, "Search Validation", "Please enter a USN to search.");
            return;
        }

        Student found = studentService.findByUsn(usnQuery);
        if (found == null) {
            clearDisplayedDetails();
            UiStyles.showInfo(this, "Not Found", "Student with USN '" + usnQuery + "' was not found.");
            return;
        }

        loadedUsn = found.getUsn();
        usnField.setText(found.getUsn());
        nameField.setText(found.getStudentName());
        departmentField.setText(found.getDepartment());
        semesterField.setText(String.valueOf(found.getSemester()));
        genderField.setText(found.getGender());
        phoneField.setText(found.getPhoneNumber());
        emailField.setText(found.getEmailAddress());
        addressArea.setText(found.getAddress());
        deleteButton.setEnabled(true);
    }

    private void handleDeleteStudent() {
        if (loadedUsn == null || loadedUsn.isEmpty()) {
            UiStyles.showWarning(this, "No Student Loaded", "Please search and select a student by USN first.");
            return;
        }

        String confirmMessage = "Are you sure you want to permanently delete this student record?\n\n"
                + "USN: " + loadedUsn + "\n"
                + "Name: " + nameField.getText();
        boolean confirmed = UiStyles.confirmDelete(this, "Confirm Deletion", confirmMessage);
        if (!confirmed) {
            return;
        }

        OperationResult result = studentService.deleteStudent(loadedUsn);
        if (result.isSuccess()) {
            UiStyles.showInfo(this, "Student Deleted", result.getMessage());
            clearDisplayedDetails();
            searchUsnField.setText("");
            onDataChanged.run();
        } else {
            UiStyles.showError(this, "Deletion Failed", result.getMessage());
        }
    }

    private void clearDisplayedDetails() {
        loadedUsn = null;
        usnField.setText("");
        nameField.setText("");
        departmentField.setText("");
        semesterField.setText("");
        genderField.setText("");
        phoneField.setText("");
        emailField.setText("");
        addressArea.setText("");
        deleteButton.setEnabled(false);
    }

    public void clearForm() {
        searchUsnField.setText("");
        clearDisplayedDetails();
        searchUsnField.requestFocusInWindow();
    }

    public JTextField getSearchUsnField() {
        return searchUsnField;
    }

    public JButton getSearchButton() {
        return searchButton;
    }

    public JTextField getUsnField() {
        return usnField;
    }

    public JTextField getNameField() {
        return nameField;
    }

    public JTextField getDepartmentField() {
        return departmentField;
    }

    public JTextField getSemesterField() {
        return semesterField;
    }

    public JTextField getGenderField() {
        return genderField;
    }

    public JTextField getPhoneField() {
        return phoneField;
    }

    public JTextField getEmailField() {
        return emailField;
    }

    public JTextArea getAddressArea() {
        return addressArea;
    }

    public JButton getDeleteButton() {
        return deleteButton;
    }

    public JButton getClearButton() {
        return clearButton;
    }
}
