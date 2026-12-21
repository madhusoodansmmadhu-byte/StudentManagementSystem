package gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import model.Student;
import service.StudentService;

/**
 * Phase 8: Displays all registered students in a scrollable JTable using StudentService.
 */
public class ViewStudents extends JPanel {

    private final StudentService studentService;
    private final DefaultTableModel tableModel;
    private final JTable studentsTable;
    private final JLabel statusLabel;
    private final JButton refreshButton;

    public ViewStudents(StudentService studentService) {
        if (studentService == null) {
            throw new IllegalArgumentException("StudentService must not be null.");
        }
        this.studentService = studentService;

        setLayout(new BorderLayout(0, 14));
        setBackground(UiStyles.PAGE_BG);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);

        JLabel title = new JLabel("All Registered Students");
        title.setFont(UiStyles.SECTION_FONT);
        title.setForeground(UiStyles.TEXT_PRIMARY);

        statusLabel = new JLabel();
        statusLabel.setFont(UiStyles.SUBTITLE_FONT);
        statusLabel.setForeground(UiStyles.TEXT_MUTED);

        JPanel titleGroup = new JPanel(new BorderLayout(0, 4));
        titleGroup.setOpaque(false);
        titleGroup.add(title, BorderLayout.NORTH);
        titleGroup.add(statusLabel, BorderLayout.SOUTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        refreshButton = UiStyles.createPrimaryButton("Refresh");
        actions.add(refreshButton);

        topBar.add(titleGroup, BorderLayout.WEST);
        topBar.add(actions, BorderLayout.EAST);

        tableModel = UiStyles.createReadOnlyTableModel(UiStyles.STUDENT_COLUMNS);
        studentsTable = UiStyles.createStyledTable(tableModel);
        JScrollPane scrollPane = new JScrollPane(studentsTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiStyles.BORDER_COLOR, 1));

        JPanel tableCard = UiStyles.createCardPanel();
        tableCard.setLayout(new BorderLayout());
        tableCard.add(scrollPane, BorderLayout.CENTER);

        add(topBar, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);

        refreshButton.addActionListener(e -> refreshData());
        refreshData();
    }

    /**
     * Reloads the table rows from the shared StudentService in-memory list.
     */
    public void refreshData() {
        List<Student> students = studentService.getAllStudents();
        UiStyles.populateStudentTable(tableModel, students);
        if (students.isEmpty()) {
            statusLabel.setText("No student records found. Use Add Student to register a student.");
        } else {
            statusLabel.setText("Displaying " + students.size() + " registered student record(s).");
        }
    }

    public JTable getStudentsTable() {
        return studentsTable;
    }

    public JLabel getStatusLabel() {
        return statusLabel;
    }

    public JButton getRefreshButton() {
        return refreshButton;
    }
}
