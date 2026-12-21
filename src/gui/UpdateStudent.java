package gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import model.Student;
import service.StudentService;
import service.StudentService.OperationResult;

/**
 * Phase 10: Update Student screen. Locates a record by USN and updates details while keeping USN locked.
 */
public class UpdateStudent extends JPanel {

    private final StudentService studentService;
    private final Runnable onDataChanged;

    private final JTextField searchUsnField;
    private final JButton searchButton;
    private final JTextField usnField;
    private final JTextField nameField;
    private final JComboBox<String> departmentCombo;
    private final JComboBox<String> semesterCombo;
    private final JComboBox<String> genderCombo;
    private final JTextField phoneField;
    private final JTextField emailField;
    private final JTextArea addressArea;
    private final JButton updateButton;
    private final JButton clearButton;

    private String loadedUsn;

    public UpdateStudent(StudentService studentService) {
        this(studentService, () -> {});
    }

    public UpdateStudent(StudentService studentService, Runnable onDataChanged) {
        if (studentService == null) {
            throw new IllegalArgumentException("StudentService must not be null.");
        }
        this.studentService = studentService;
        this.onDataChanged = onDataChanged == null ? () -> {} : onDataChanged;

        setLayout(new BorderLayout(0, 14));
        setBackground(UiStyles.PAGE_BG);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel("Update Student Details");
        title.setFont(UiStyles.SECTION_FONT);
        title.setForeground(UiStyles.TEXT_PRIMARY);

        JPanel lookupCard = UiStyles.createCardPanel();
        lookupCard.setLayout(new FlowLayout(FlowLayout.LEFT, 12, 4));
        lookupCard.add(UiStyles.createFieldLabel("Find by USN:"));
        searchUsnField = UiStyles.createTextField();
        searchButton = UiStyles.createPrimaryButton("Search Student");
        lookupCard.add(searchUsnField);
        lookupCard.add(searchButton);

        JPanel formCard = UiStyles.createCardPanel();
        formCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 10, 7, 10);
        gbc.anchor = GridBagConstraints.WEST;

        usnField = UiStyles.createTextField();
        usnField.setEditable(false);
        usnField.setBackground(UiStyles.READONLY_BG);

        nameField = UiStyles.createTextField();
        departmentCombo = UiStyles.createComboBox(UiStyles.DEPARTMENTS);
        semesterCombo = UiStyles.createComboBox(UiStyles.SEMESTERS);
        genderCombo = UiStyles.createComboBox(UiStyles.GENDERS);
        phoneField = UiStyles.createTextField();
        emailField = UiStyles.createTextField();
        addressArea = UiStyles.createTextArea();
        JScrollPane addressScroll = UiStyles.wrapTextArea(addressArea);

        int row = 0;
        addFormRow(formCard, gbc, row++, "USN (Locked)", usnField);
        addFormRow(formCard, gbc, row++, "Student Name *", nameField);
        addFormRow(formCard, gbc, row++, "Department *", departmentCombo);
        addFormRow(formCard, gbc, row++, "Semester *", semesterCombo);
        addFormRow(formCard, gbc, row++, "Gender *", genderCombo);
        addFormRow(formCard, gbc, row++, "Phone Number *", phoneField);
        addFormRow(formCard, gbc, row++, "Email Address *", emailField);
        addFormRow(formCard, gbc, row++, "Address *", addressScroll);

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        actionBar.setOpaque(false);
        updateButton = UiStyles.createPrimaryButton("Update Student");
        clearButton = UiStyles.createSecondaryButton("Clear");
        actionBar.add(updateButton);
        actionBar.add(clearButton);

        gbc.gridx = 1;
        gbc.gridy = row;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(14, 10, 4, 10);
        formCard.add(actionBar, gbc);

        JPanel contentStack = new JPanel(new BorderLayout(0, 12));
        contentStack.setOpaque(false);
        contentStack.add(title, BorderLayout.NORTH);
        contentStack.add(lookupCard, BorderLayout.CENTER);
        contentStack.add(formCard, BorderLayout.SOUTH);

        add(contentStack, BorderLayout.NORTH);

        searchButton.addActionListener(e -> handleFindStudent());
        updateButton.addActionListener(e -> handleUpdateStudent());
        clearButton.addActionListener(e -> clearForm());

        setEditingEnabled(false);
    }

    private static void addFormRow(JPanel panel, GridBagConstraints gbc, int row,
                                   String labelText, java.awt.Component inputComponent) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(UiStyles.createFieldLabel(labelText), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(inputComponent, gbc);
    }

    private void handleFindStudent() {
        String usnQuery = searchUsnField.getText() == null ? "" : searchUsnField.getText().trim();
        if (usnQuery.isEmpty()) {
            UiStyles.showWarning(this, "Search Validation", "Please enter a USN to search.");
            return;
        }

        Student found = studentService.findByUsn(usnQuery);
        if (found == null) {
            clearLoadedFields();
            setEditingEnabled(false);
            UiStyles.showInfo(this, "Not Found", "Student with USN '" + usnQuery + "' was not found.");
            return;
        }

        populateStudentFields(found);
        setEditingEnabled(true);
    }

    private void handleUpdateStudent() {
        if (loadedUsn == null || loadedUsn.isEmpty()) {
            UiStyles.showWarning(this, "No Student Loaded", "Please search and load a student by USN first.");
            return;
        }

        Student updated;
        try {
            int semester = Student.parseSemester((String) semesterCombo.getSelectedItem());
            updated = new Student(
                    loadedUsn,
                    nameField.getText(),
                    (String) departmentCombo.getSelectedItem(),
                    semester,
                    (String) genderCombo.getSelectedItem(),
                    phoneField.getText(),
                    emailField.getText(),
                    addressArea.getText()
            );
        } catch (IllegalArgumentException ex) {
            UiStyles.showError(this, "Validation Error", ex.getMessage());
            return;
        }

        OperationResult result = studentService.updateStudent(loadedUsn, updated);
        if (result.isSuccess()) {
            UiStyles.showInfo(this, "Student Updated", result.getMessage());
            if (result.getStudent() != null) {
                populateStudentFields(result.getStudent());
            }
            onDataChanged.run();
        } else {
            UiStyles.showError(this, "Update Failed", result.getMessage());
        }
    }

    private void populateStudentFields(Student student) {
        loadedUsn = student.getUsn();
        usnField.setText(student.getUsn());
        nameField.setText(student.getStudentName());
        UiStyles.selectOrAddComboItem(departmentCombo, student.getDepartment());
        semesterCombo.setSelectedItem(String.valueOf(student.getSemester()));
        UiStyles.selectOrAddComboItem(genderCombo, student.getGender());
        phoneField.setText(student.getPhoneNumber());
        emailField.setText(student.getEmailAddress());
        addressArea.setText(student.getAddress());
    }

    private void clearLoadedFields() {
        loadedUsn = null;
        usnField.setText("");
        nameField.setText("");
        departmentCombo.setSelectedIndex(0);
        semesterCombo.setSelectedIndex(0);
        genderCombo.setSelectedIndex(0);
        phoneField.setText("");
        emailField.setText("");
        addressArea.setText("");
    }

    public void clearForm() {
        searchUsnField.setText("");
        clearLoadedFields();
        setEditingEnabled(false);
        searchUsnField.requestFocusInWindow();
    }

    private void setEditingEnabled(boolean enabled) {
        nameField.setEnabled(enabled);
        departmentCombo.setEnabled(enabled);
        semesterCombo.setEnabled(enabled);
        genderCombo.setEnabled(enabled);
        phoneField.setEnabled(enabled);
        emailField.setEnabled(enabled);
        addressArea.setEnabled(enabled);
        updateButton.setEnabled(enabled);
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

    public JComboBox<String> getDepartmentCombo() {
        return departmentCombo;
    }

    public JComboBox<String> getSemesterCombo() {
        return semesterCombo;
    }

    public JComboBox<String> getGenderCombo() {
        return genderCombo;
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

    public JButton getUpdateButton() {
        return updateButton;
    }

    public JButton getClearButton() {
        return clearButton;
    }
}
