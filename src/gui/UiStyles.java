package gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import model.Student;

/**
 * Shared visual styling, constants, table helpers, and dialog feedback abstraction
 * for Stage 2 Java Swing screens.
 */
public final class UiStyles {

    public static final Color SIDEBAR_BG = new Color(27, 67, 50);
    public static final Color SIDEBAR_BUTTON_BG = new Color(45, 106, 79);
    public static final Color SIDEBAR_ACTIVE_BG = new Color(82, 183, 136);
    public static final Color SIDEBAR_TEXT = Color.WHITE;

    public static final Color PRIMARY_GREEN = new Color(45, 106, 79);
    public static final Color DANGER_RED = new Color(180, 45, 45);
    public static final Color NEUTRAL_BUTTON_BG = new Color(233, 236, 239);
    public static final Color PAGE_BG = new Color(246, 248, 247);
    public static final Color CARD_BG = Color.WHITE;
    public static final Color BORDER_COLOR = new Color(216, 226, 220);
    public static final Color TEXT_PRIMARY = new Color(33, 37, 41);
    public static final Color TEXT_MUTED = new Color(92, 107, 100);
    public static final Color TABLE_HEADER_BG = new Color(232, 242, 237);
    public static final Color READONLY_BG = new Color(241, 243, 245);

    public static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font SUBTITLE_FONT = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font SECTION_FONT = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font LABEL_FONT = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font INPUT_FONT = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font BUTTON_FONT = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font STAT_NUMBER_FONT = new Font("Segoe UI", Font.BOLD, 28);

    public static final String[] STUDENT_COLUMNS = {
        "USN", "Student Name", "Department", "Semester",
        "Gender", "Phone Number", "Email Address", "Address"
    };

    public static final String[] DEPARTMENTS = {
        "CSE", "ISE", "ECE", "EEE", "Mechanical", "Civil", "Other"
    };

    public static final String[] SEMESTERS = {
        "1", "2", "3", "4", "5", "6", "7", "8"
    };

    public static final String[] GENDERS = {
        "Male", "Female", "Other"
    };

    /**
     * Abstraction over JOptionPane so production code shows native Swing dialogs
     * while automated Swing tests can observe messages and supply confirmation choices.
     */
    public interface FeedbackHandler {
        void showMessage(Component parent, String message, String title, int messageType);
        boolean confirmDelete(Component parent, String message, String title);
    }

    private static final FeedbackHandler DEFAULT_FEEDBACK_HANDLER = new FeedbackHandler() {
        @Override
        public void showMessage(Component parent, String message, String title, int messageType) {
            JOptionPane.showMessageDialog(parent, message, title, messageType);
        }

        @Override
        public boolean confirmDelete(Component parent, String message, String title) {
            Object[] options = {"Yes, Delete", "Cancel"};
            int choice = JOptionPane.showOptionDialog(
                    parent,
                    message,
                    title,
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE,
                    null,
                    options,
                    options[1]
            );
            return choice == JOptionPane.YES_OPTION;
        }
    };

    private static FeedbackHandler feedbackHandler = DEFAULT_FEEDBACK_HANDLER;

    private UiStyles() {
    }

    public static void setFeedbackHandler(FeedbackHandler handler) {
        feedbackHandler = handler == null ? DEFAULT_FEEDBACK_HANDLER : handler;
    }

    public static void resetFeedbackHandler() {
        feedbackHandler = DEFAULT_FEEDBACK_HANDLER;
    }

    public static void showInfo(Component parent, String title, String message) {
        feedbackHandler.showMessage(parent, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showWarning(Component parent, String title, String message) {
        feedbackHandler.showMessage(parent, message, title, JOptionPane.WARNING_MESSAGE);
    }

    public static void showError(Component parent, String title, String message) {
        feedbackHandler.showMessage(parent, message, title, JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirmDelete(Component parent, String title, String message) {
        return feedbackHandler.confirmDelete(parent, message, title);
    }

    public static JPanel createCardPanel() {
        JPanel card = new JPanel();
        card.setBackground(CARD_BG);
        card.setBorder(createCardBorder());
        return card;
    }

    public static Border createCardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(18, 20, 18, 20)
        );
    }

    public static JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(LABEL_FONT);
        label.setForeground(TEXT_PRIMARY);
        return label;
    }

    public static JTextField createTextField() {
        JTextField field = new JTextField(22);
        field.setFont(INPUT_FONT);
        field.setForeground(TEXT_PRIMARY);
        field.setPreferredSize(new Dimension(260, 34));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(5, 9, 5, 9)
        ));
        return field;
    }

    public static JTextArea createTextArea() {
        JTextArea area = new JTextArea(3, 22);
        area.setFont(INPUT_FONT);
        area.setForeground(TEXT_PRIMARY);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(BorderFactory.createEmptyBorder(6, 9, 6, 9));
        return area;
    }

    public static JScrollPane wrapTextArea(JTextArea area) {
        JScrollPane scrollPane = new JScrollPane(area);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));
        scrollPane.setPreferredSize(new Dimension(260, 78));
        return scrollPane;
    }

    public static JComboBox<String> createComboBox(String[] items) {
        JComboBox<String> comboBox = new JComboBox<>(items);
        comboBox.setFont(INPUT_FONT);
        comboBox.setBackground(Color.WHITE);
        comboBox.setForeground(TEXT_PRIMARY);
        comboBox.setPreferredSize(new Dimension(260, 34));
        return comboBox;
    }

    public static JButton createPrimaryButton(String text) {
        return createStyledButton(text, PRIMARY_GREEN, Color.WHITE);
    }

    public static JButton createSecondaryButton(String text) {
        return createStyledButton(text, NEUTRAL_BUTTON_BG, TEXT_PRIMARY);
    }

    public static JButton createDangerButton(String text) {
        return createStyledButton(text, DANGER_RED, Color.WHITE);
    }

    private static JButton createStyledButton(String text, Color bg, Color fg) {
        JButton button = new JButton(text);
        button.setFont(BUTTON_FONT);
        button.setBackground(bg);
        button.setForeground(fg);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        return button;
    }

    public static DefaultTableModel createReadOnlyTableModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setFont(INPUT_FONT);
        table.setForeground(TEXT_PRIMARY);
        table.setRowHeight(28);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setGridColor(BORDER_COLOR);
        table.setShowGrid(true);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(LABEL_FONT);
        header.setBackground(TABLE_HEADER_BG);
        header.setForeground(TEXT_PRIMARY);
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 34));
        return table;
    }

    public static void populateStudentTable(DefaultTableModel model, List<Student> students) {
        model.setRowCount(0);
        for (Student student : students) {
            model.addRow(new Object[] {
                student.getUsn(),
                student.getStudentName(),
                student.getDepartment(),
                student.getSemester(),
                student.getGender(),
                student.getPhoneNumber(),
                student.getEmailAddress(),
                student.getAddress()
            });
        }
    }

    public static void selectOrAddComboItem(JComboBox<String> comboBox, String value) {
        if (value == null) {
            return;
        }
        for (int i = 0; i < comboBox.getItemCount(); i++) {
            if (value.equalsIgnoreCase(comboBox.getItemAt(i))) {
                comboBox.setSelectedIndex(i);
                return;
            }
        }
        comboBox.addItem(value);
        comboBox.setSelectedItem(value);
    }
}
