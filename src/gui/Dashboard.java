package gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import model.Student;
import service.StudentService;

/**
 * Phase 6 & 12: Main Java Swing Dashboard window hosting sidebar navigation
 * and sharing a single StudentService instance across all six application screens.
 */
public class Dashboard extends JFrame {

    public static final String CARD_DASHBOARD = "DASHBOARD";
    public static final String CARD_ADD = "ADD";
    public static final String CARD_VIEW = "VIEW";
    public static final String CARD_SEARCH = "SEARCH";
    public static final String CARD_UPDATE = "UPDATE";
    public static final String CARD_DELETE = "DELETE";

    private static final int MAX_RECENT_RECORDS = 8;

    private final StudentService studentService;
    private final CardLayout cardLayout;
    private final JPanel contentPanel;

    private final JLabel headerTitleLabel;
    private final JLabel headerSubtitleLabel;
    private final JLabel headerCountLabel;

    private final JLabel totalStudentsValueLabel;
    private final JLabel totalDepartmentsValueLabel;
    private final JLabel activeSemestersValueLabel;
    private final DefaultTableModel semesterTableModel;
    private final DefaultTableModel recentStudentsTableModel;
    private final JLabel recentInfoLabel;

    private final AddStudent addStudentPanel;
    private final ViewStudents viewStudentsPanel;
    private final SearchStudent searchStudentPanel;
    private final UpdateStudent updateStudentPanel;
    private final DeleteStudent deleteStudentPanel;

    private final Map<String, JButton> navButtons = new HashMap<>();

    public Dashboard(StudentService studentService) {
        if (studentService == null) {
            throw new IllegalArgumentException("StudentService must not be null.");
        }
        this.studentService = studentService;

        setTitle("Student Management System – JNNCE");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 740);
        setMinimumSize(new Dimension(1020, 660));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(createSidebarPanel(), BorderLayout.WEST);

        JPanel rightContainer = new JPanel(new BorderLayout());
        rightContainer.setBackground(UiStyles.PAGE_BG);

        headerTitleLabel = new JLabel("Dashboard");
        headerTitleLabel.setFont(UiStyles.TITLE_FONT);
        headerTitleLabel.setForeground(UiStyles.TEXT_PRIMARY);

        headerSubtitleLabel = new JLabel("Welcome to the Student Record Management System (JNNCE)");
        headerSubtitleLabel.setFont(UiStyles.SUBTITLE_FONT);
        headerSubtitleLabel.setForeground(UiStyles.TEXT_MUTED);

        headerCountLabel = new JLabel("Total Records: 0");
        headerCountLabel.setFont(UiStyles.LABEL_FONT);
        headerCountLabel.setForeground(UiStyles.PRIMARY_GREEN);
        headerCountLabel.setOpaque(true);
        headerCountLabel.setBackground(UiStyles.TABLE_HEADER_BG);
        headerCountLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyles.BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)
        ));

        rightContainer.add(createHeaderPanel(), BorderLayout.NORTH);

        totalStudentsValueLabel = createStatValueLabel();
        totalDepartmentsValueLabel = createStatValueLabel();
        activeSemestersValueLabel = createStatValueLabel();

        semesterTableModel = UiStyles.createReadOnlyTableModel(new String[] {"Semester", "Registered Students"});
        recentStudentsTableModel = UiStyles.createReadOnlyTableModel(
                new String[] {"USN", "Student Name", "Department", "Semester", "Email Address"});
        recentInfoLabel = new JLabel();
        recentInfoLabel.setFont(UiStyles.SUBTITLE_FONT);
        recentInfoLabel.setForeground(UiStyles.TEXT_MUTED);

        addStudentPanel = new AddStudent(studentService, this::refreshAllViews);
        viewStudentsPanel = new ViewStudents(studentService);
        searchStudentPanel = new SearchStudent(studentService);
        updateStudentPanel = new UpdateStudent(studentService, this::refreshAllViews);
        deleteStudentPanel = new DeleteStudent(studentService, this::refreshAllViews);

        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(UiStyles.PAGE_BG);

        contentPanel.add(wrapScrollable(createDashboardOverviewPanel()), CARD_DASHBOARD);
        contentPanel.add(wrapScrollable(addStudentPanel), CARD_ADD);
        contentPanel.add(viewStudentsPanel, CARD_VIEW);
        contentPanel.add(searchStudentPanel, CARD_SEARCH);
        contentPanel.add(wrapScrollable(updateStudentPanel), CARD_UPDATE);
        contentPanel.add(wrapScrollable(deleteStudentPanel), CARD_DELETE);

        rightContainer.add(contentPanel, BorderLayout.CENTER);
        add(rightContainer, BorderLayout.CENTER);

        refreshAllViews();
        navigateTo(CARD_DASHBOARD);
    }

    private JPanel createSidebarPanel() {
        JPanel sidebar = new JPanel();
        sidebar.setPreferredSize(new Dimension(235, 0));
        sidebar.setBackground(UiStyles.SIDEBAR_BG);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createEmptyBorder(22, 16, 22, 16));

        JLabel brandTitle = new JLabel("JNNCE SMS");
        brandTitle.setFont(new Font("Segoe UI", Font.BOLD, 22));
        brandTitle.setForeground(Color.WHITE);
        brandTitle.setAlignmentX(LEFT_ALIGNMENT);

        JLabel brandSubtitle = new JLabel("Student Management System");
        brandSubtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        brandSubtitle.setForeground(new Color(200, 230, 210));
        brandSubtitle.setAlignmentX(LEFT_ALIGNMENT);

        sidebar.add(brandTitle);
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(brandSubtitle);
        sidebar.add(Box.createVerticalStrut(24));

        addNavButton(sidebar, "Dashboard", CARD_DASHBOARD);
        addNavButton(sidebar, "Add Student", CARD_ADD);
        addNavButton(sidebar, "View Students", CARD_VIEW);
        addNavButton(sidebar, "Search Student", CARD_SEARCH);
        addNavButton(sidebar, "Update Student", CARD_UPDATE);
        addNavButton(sidebar, "Delete Student", CARD_DELETE);

        sidebar.add(Box.createVerticalGlue());

        JLabel footerLabel = new JLabel("Core Java • Swing • CSV");
        footerLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        footerLabel.setForeground(new Color(183, 215, 195));
        footerLabel.setAlignmentX(LEFT_ALIGNMENT);
        sidebar.add(footerLabel);

        return sidebar;
    }

    private void addNavButton(JPanel sidebar, String label, String cardName) {
        JButton button = new JButton(label);
        button.setFont(UiStyles.BUTTON_FONT);
        button.setForeground(UiStyles.SIDEBAR_TEXT);
        button.setBackground(UiStyles.SIDEBAR_BUTTON_BG);
        button.setFocusPainted(false);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.setPreferredSize(new Dimension(200, 42));
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        button.addActionListener(e -> navigateTo(cardName));

        navButtons.put(cardName, button);
        sidebar.add(button);
        sidebar.add(Box.createVerticalStrut(8));
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiStyles.BORDER_COLOR),
                BorderFactory.createEmptyBorder(16, 24, 16, 24)
        ));

        JPanel titleGroup = new JPanel(new BorderLayout(0, 4));
        titleGroup.setOpaque(false);
        titleGroup.add(headerTitleLabel, BorderLayout.NORTH);
        titleGroup.add(headerSubtitleLabel, BorderLayout.SOUTH);

        JPanel badgeWrapper = new JPanel(new BorderLayout());
        badgeWrapper.setOpaque(false);
        badgeWrapper.add(headerCountLabel, BorderLayout.CENTER);

        header.add(titleGroup, BorderLayout.WEST);
        header.add(badgeWrapper, BorderLayout.EAST);
        return header;
    }

    private JPanel createDashboardOverviewPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setBackground(UiStyles.PAGE_BG);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel statsRow = new JPanel(new GridLayout(1, 3, 16, 0));
        statsRow.setOpaque(false);
        statsRow.add(createStatCard("Total Registered Students", totalStudentsValueLabel,
                "Active records stored in memory & CSV"));
        statsRow.add(createStatCard("Departments Represented", totalDepartmentsValueLabel,
                "Unique departments across registered students"));
        statsRow.add(createStatCard("Semesters Represented", activeSemestersValueLabel,
                "Semesters (1–8) with enrolled students"));

        JPanel tablesRow = new JPanel(new GridLayout(1, 2, 16, 0));
        tablesRow.setOpaque(false);

        JPanel semesterCard = UiStyles.createCardPanel();
        semesterCard.setLayout(new BorderLayout(0, 10));
        JLabel semTitle = new JLabel("Students by Semester");
        semTitle.setFont(UiStyles.SECTION_FONT);
        semTitle.setForeground(UiStyles.TEXT_PRIMARY);
        JTable semesterTable = UiStyles.createStyledTable(semesterTableModel);
        JScrollPane semScroll = new JScrollPane(semesterTable);
        semScroll.setBorder(BorderFactory.createLineBorder(UiStyles.BORDER_COLOR, 1));
        semScroll.setPreferredSize(new Dimension(280, 265));
        semesterCard.add(semTitle, BorderLayout.NORTH);
        semesterCard.add(semScroll, BorderLayout.CENTER);

        JPanel recentCard = UiStyles.createCardPanel();
        recentCard.setLayout(new BorderLayout(0, 10));
        JPanel recentHeader = new JPanel(new BorderLayout(0, 2));
        recentHeader.setOpaque(false);
        JLabel recentTitle = new JLabel("Recently Added Student Records");
        recentTitle.setFont(UiStyles.SECTION_FONT);
        recentTitle.setForeground(UiStyles.TEXT_PRIMARY);
        recentHeader.add(recentTitle, BorderLayout.NORTH);
        recentHeader.add(recentInfoLabel, BorderLayout.SOUTH);

        JTable recentTable = UiStyles.createStyledTable(recentStudentsTableModel);
        JScrollPane recentScroll = new JScrollPane(recentTable);
        recentScroll.setBorder(BorderFactory.createLineBorder(UiStyles.BORDER_COLOR, 1));
        recentScroll.setPreferredSize(new Dimension(420, 265));
        recentCard.add(recentHeader, BorderLayout.NORTH);
        recentCard.add(recentScroll, BorderLayout.CENTER);

        tablesRow.add(semesterCard);
        tablesRow.add(recentCard);

        panel.add(statsRow, BorderLayout.NORTH);
        panel.add(tablesRow, BorderLayout.CENTER);
        return panel;
    }

    private static JLabel createStatValueLabel() {
        JLabel label = new JLabel("0");
        label.setFont(UiStyles.STAT_NUMBER_FONT);
        label.setForeground(UiStyles.PRIMARY_GREEN);
        return label;
    }

    private static JPanel createStatCard(String heading, JLabel valueLabel, String caption) {
        JPanel card = UiStyles.createCardPanel();
        card.setLayout(new BorderLayout(0, 8));

        JLabel title = new JLabel(heading);
        title.setFont(UiStyles.LABEL_FONT);
        title.setForeground(UiStyles.TEXT_MUTED);

        JLabel sub = new JLabel(caption);
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sub.setForeground(UiStyles.TEXT_MUTED);

        card.add(title, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(sub, BorderLayout.SOUTH);
        return card;
    }

    private static JScrollPane wrapScrollable(JComponent component) {
        JScrollPane scroll = new JScrollPane(component);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    /**
     * Switches the active main content card and updates header & navigation highlight.
     */
    public void navigateTo(String cardName) {
        if (CARD_DASHBOARD.equals(cardName)) {
            refreshDashboardData();
            headerTitleLabel.setText("Dashboard");
            headerSubtitleLabel.setText("Live overview of registered students, departments, and semester distribution");
        } else if (CARD_ADD.equals(cardName)) {
            headerTitleLabel.setText("Add Student");
            headerSubtitleLabel.setText("Register a new student record into memory and CSV storage");
        } else if (CARD_VIEW.equals(cardName)) {
            viewStudentsPanel.refreshData();
            headerTitleLabel.setText("View Students");
            headerSubtitleLabel.setText("Browse all student records managed by StudentService");
        } else if (CARD_SEARCH.equals(cardName)) {
            searchStudentPanel.refreshIfActive();
            headerTitleLabel.setText("Search Student");
            headerSubtitleLabel.setText("Find records by USN, Student Name, or both (case-insensitive)");
        } else if (CARD_UPDATE.equals(cardName)) {
            headerTitleLabel.setText("Update Student");
            headerSubtitleLabel.setText("Look up a student by USN and edit details while keeping USN locked");
        } else if (CARD_DELETE.equals(cardName)) {
            headerTitleLabel.setText("Delete Student");
            headerSubtitleLabel.setText("Locate a student by USN and confirm before permanent deletion");
        } else {
            return;
        }

        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(cardName);
            entry.getValue().setBackground(active ? UiStyles.SIDEBAR_ACTIVE_BG : UiStyles.SIDEBAR_BUTTON_BG);
            entry.getValue().setForeground(active ? new Color(18, 43, 32) : UiStyles.SIDEBAR_TEXT);
        }

        cardLayout.show(contentPanel, cardName);
    }

    /**
     * Refreshes Dashboard statistics, ViewStudents table, and any active SearchStudent results.
     */
    public void refreshAllViews() {
        refreshDashboardData();
        viewStudentsPanel.refreshData();
        searchStudentPanel.refreshIfActive();
    }

    private void refreshDashboardData() {
        List<Student> students = studentService.getAllStudents();
        int totalStudents = students.size();

        Set<String> departments = new HashSet<>();
        int[] semesterCounts = new int[Student.MAX_SEMESTER + 1];

        for (Student student : students) {
            departments.add(student.getDepartment().toLowerCase(Locale.ROOT));
            int sem = student.getSemester();
            if (sem >= Student.MIN_SEMESTER && sem <= Student.MAX_SEMESTER) {
                semesterCounts[sem]++;
            }
        }

        int activeSemesters = 0;
        semesterTableModel.setRowCount(0);
        for (int sem = Student.MIN_SEMESTER; sem <= Student.MAX_SEMESTER; sem++) {
            if (semesterCounts[sem] > 0) {
                activeSemesters++;
            }
            semesterTableModel.addRow(new Object[] {
                "Semester " + sem,
                semesterCounts[sem]
            });
        }

        recentStudentsTableModel.setRowCount(0);
        int startIndex = Math.max(0, students.size() - MAX_RECENT_RECORDS);
        for (int i = students.size() - 1; i >= startIndex; i--) {
            Student s = students.get(i);
            recentStudentsTableModel.addRow(new Object[] {
                s.getUsn(),
                s.getStudentName(),
                s.getDepartment(),
                s.getSemester(),
                s.getEmailAddress()
            });
        }

        if (students.isEmpty()) {
            recentInfoLabel.setText("No student records added yet.");
        } else {
            recentInfoLabel.setText("Showing latest " + (students.size() - startIndex)
                    + " of " + totalStudents + " student record(s).");
        }

        totalStudentsValueLabel.setText(String.valueOf(totalStudents));
        totalDepartmentsValueLabel.setText(String.valueOf(departments.size()));
        activeSemestersValueLabel.setText(String.valueOf(activeSemesters));
        headerCountLabel.setText("Total Records: " + totalStudents);
    }

    public StudentService getStudentService() {
        return studentService;
    }

    public JButton getNavButton(String cardName) {
        return navButtons.get(cardName);
    }

    public JLabel getHeaderTitleLabel() {
        return headerTitleLabel;
    }

    public JLabel getTotalStudentsValueLabel() {
        return totalStudentsValueLabel;
    }

    public JLabel getTotalDepartmentsValueLabel() {
        return totalDepartmentsValueLabel;
    }

    public JLabel getActiveSemestersValueLabel() {
        return activeSemestersValueLabel;
    }

    public DefaultTableModel getSemesterTableModel() {
        return semesterTableModel;
    }

    public DefaultTableModel getRecentStudentsTableModel() {
        return recentStudentsTableModel;
    }

    public AddStudent getAddStudentPanel() {
        return addStudentPanel;
    }

    public ViewStudents getViewStudentsPanel() {
        return viewStudentsPanel;
    }

    public SearchStudent getSearchStudentPanel() {
        return searchStudentPanel;
    }

    public UpdateStudent getUpdateStudentPanel() {
        return updateStudentPanel;
    }

    public DeleteStudent getDeleteStudentPanel() {
        return deleteStudentPanel;
    }
}
