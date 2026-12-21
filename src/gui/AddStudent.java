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
 * Phase 7: Student registration screen connected to the shared StudentService.
 */
public class AddStudent extends JPanel {

    private final StudentService studentService;
    private final Runnable onDataChanged;

    private final JTextField usnField;
    private final JTextField nameField;
    private final JComboBox<String> departmentCombo;
    private final JComboBox<String> semesterCombo;
    private final JComboBox<String> genderCombo;
    private final JTextField phoneField;
    private final JTextField emailField;
    private final JTextArea addressArea;
    private final JButton saveButton;
    private final JButton clearButton;

    public AddStudent(StudentService studentService) {
        this(studentService, () -> {});
    }

    public AddStudent(StudentService studentService, Runnable onDataChanged) {
        if (studentService == null) {
            throw new IllegalArgumentException("StudentService must not be null.");
        }
        this.studentService = studentService;
        this.onDataChanged = onDataChanged == null ? () -> {} : onDataChanged;

        setLayout(new BorderLayout(0, 16));
        setBackground(UiStyles.PAGE_BG);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel formCard = UiStyles.createCardPanel();
        formCard.setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        usnField = UiStyles.createTextField();
        nameField = UiStyles.createTextField();
        departmentCombo = UiStyles.createComboBox(UiStyles.DEPARTMENTS);
        semesterCombo = UiStyles.createComboBox(UiStyles.SEMESTERS);
        genderCombo = UiStyles.createComboBox(UiStyles.GENDERS);
        phoneField = UiStyles.createTextField();
        emailField = UiStyles.createTextField();
        addressArea = UiStyles.createTextArea();
        JScrollPane addressScroll = UiStyles.wrapTextArea(addressArea);

        int row = 0;
        addFormRow(formCard, gbc, row++, "USN *", usnField);
        addFormRow(formCard, gbc, row++, "Student Name *", nameField);
        addFormRow(formCard, gbc, row++, "Department *", departmentCombo);
        addFormRow(formCard, gbc, row++, "Semester *", semesterCombo);
        addFormRow(formCard, gbc, row++, "Gender *", genderCombo);
        addFormRow(formCard, gbc, row++, "Phone Number (10 digits) *", phoneField);
        addFormRow(formCard, gbc, row++, "Email Address *", emailField);
        addFormRow(formCard, gbc, row++, "Address *", addressScroll);

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        buttonBar.setOpaque(false);
        saveButton = UiStyles.createPrimaryButton("Save Student");
        clearButton = UiStyles.createSecondaryButton("Clear Form");
        buttonBar.add(saveButton);
        buttonBar.add(clearButton);

        gbc.gridx = 1;
        gbc.gridy = row;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(16, 10, 4, 10);
        formCard.add(buttonBar, gbc);

        JLabel title = new JLabel("Register a New Student Record");
        title.setFont(UiStyles.SECTION_FONT);
        title.setForeground(UiStyles.TEXT_PRIMARY);

        JPanel wrapper = new JPanel(new BorderLayout(0, 12));
        wrapper.setOpaque(false);
        wrapper.add(title, BorderLayout.NORTH);
        wrapper.add(formCard, BorderLayout.CENTER);

        add(wrapper, BorderLayout.NORTH);

        saveButton.addActionListener(e -> handleSaveStudent());
        clearButton.addActionListener(e -> clearForm());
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

    private void handleSaveStudent() {
        Student student;
        try {
            int semester = Student.parseSemester((String) semesterCombo.getSelectedItem());
            student = new Student(
                    usnField.getText(),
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

        OperationResult result = studentService.addStudent(student);
        if (result.isSuccess()) {
            UiStyles.showInfo(this, "Student Added", result.getMessage());
            clearForm();
            onDataChanged.run();
        } else {
            UiStyles.showError(this, "Unable to Add Student", result.getMessage());
        }
    }

    public void clearForm() {
        usnField.setText("");
        nameField.setText("");
        departmentCombo.setSelectedIndex(0);
        semesterCombo.setSelectedIndex(0);
        genderCombo.setSelectedIndex(0);
        phoneField.setText("");
        emailField.setText("");
        addressArea.setText("");
        usnField.requestFocusInWindow();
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

    public JButton getSaveButton() {
        return saveButton;
    }

    public JButton getClearButton() {
        return clearButton;
    }
}
