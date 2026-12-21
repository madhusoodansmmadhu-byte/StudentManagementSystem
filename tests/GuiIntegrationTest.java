import gui.AddStudent;
import gui.Dashboard;
import gui.DeleteStudent;
import gui.SearchStudent;
import gui.UiStyles;
import gui.UpdateStudent;
import gui.ViewStudents;
import java.awt.Component;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import model.Student;
import service.StudentService;
import storage.StudentFileHandler;

/**
 * Stage 2 automated Swing GUI integration tests exercising Dashboard and all five CRUD/search screens
 * on the Event Dispatch Thread with temporary CSV files.
 */
public class GuiIntegrationTest {

    private static int passed = 0;
    private static int failed = 0;

    private static final class CapturedFeedback implements UiStyles.FeedbackHandler {
        private final List<String> messages = new ArrayList<>();
        private final List<String> titles = new ArrayList<>();
        private final List<Integer> types = new ArrayList<>();
        private final List<String> confirmPrompts = new ArrayList<>();
        private boolean nextConfirmResult = false;

        @Override
        public void showMessage(Component parent, String message, String title, int messageType) {
            titles.add(title);
            messages.add(message);
            types.add(messageType);
        }

        @Override
        public boolean confirmDelete(Component parent, String message, String title) {
            confirmPrompts.add(message);
            return nextConfirmResult;
        }

        void resetMessages() {
            titles.clear();
            messages.clear();
            types.clear();
        }

        String lastTitle() {
            return titles.isEmpty() ? "" : titles.get(titles.size() - 1);
        }

        String lastMessage() {
            return messages.isEmpty() ? "" : messages.get(messages.size() - 1);
        }

        int lastType() {
            return types.isEmpty() ? -1 : types.get(types.size() - 1);
        }
    }

    public static void main(String[] args) throws Exception {
        Path tempRoot = Files.createTempDirectory("sms_stage2_gui_test_");
        CapturedFeedback feedback = new CapturedFeedback();
        UiStyles.setFeedbackHandler(feedback);

        try {
            runAllGuiWorkflowTests(tempRoot, feedback);
            runCsvWarningStartupTest(tempRoot, feedback);
        } finally {
            UiStyles.resetFeedbackHandler();
            deleteRecursively(tempRoot);
        }

        System.out.println("GuiIntegrationTest Summary: PASSED=" + passed + ", FAILED=" + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void runAllGuiWorkflowTests(Path tempRoot, CapturedFeedback feedback) throws Exception {
        Path csvPath = tempRoot.resolve("gui_students.csv");
        StudentService sharedService = Main.initializeStudentService(new StudentFileHandler(csvPath));

        final Dashboard[] holder = new Dashboard[1];
        SwingUtilities.invokeAndWait(() -> {
            Dashboard dashboard = Main.launchGui(sharedService);
            holder[0] = dashboard;

            // 1. Application startup
            assertTrue(dashboard.isVisible() && dashboard.isDisplayable(),
                    "Dashboard window opens and is visible");
            assertTrue(dashboard.getStudentService() == sharedService,
                    "Dashboard uses shared StudentService instance");
            assertEquals("0", dashboard.getTotalStudentsValueLabel().getText(),
                    "Initial dashboard total students is 0");

            // 2. Sidebar navigation across all 6 screens
            dashboard.getNavButton(Dashboard.CARD_ADD).doClick();
            assertEquals("Add Student", dashboard.getHeaderTitleLabel().getText(), "Navigate to Add Student");
            dashboard.getNavButton(Dashboard.CARD_VIEW).doClick();
            assertEquals("View Students", dashboard.getHeaderTitleLabel().getText(), "Navigate to View Students");
            dashboard.getNavButton(Dashboard.CARD_SEARCH).doClick();
            assertEquals("Search Student", dashboard.getHeaderTitleLabel().getText(), "Navigate to Search Student");
            dashboard.getNavButton(Dashboard.CARD_UPDATE).doClick();
            assertEquals("Update Student", dashboard.getHeaderTitleLabel().getText(), "Navigate to Update Student");
            dashboard.getNavButton(Dashboard.CARD_DELETE).doClick();
            assertEquals("Delete Student", dashboard.getHeaderTitleLabel().getText(), "Navigate to Delete Student");
            dashboard.getNavButton(Dashboard.CARD_DASHBOARD).doClick();
            assertEquals("Dashboard", dashboard.getHeaderTitleLabel().getText(), "Navigate back to Dashboard");

            // 3. Add valid students via AddStudent UI
            AddStudent addPanel = dashboard.getAddStudentPanel();
            dashboard.getNavButton(Dashboard.CARD_ADD).doClick();

            fillAddForm(addPanel, "4JN23CS001", "Ananya Rao", "CSE", "4", "Female",
                    "9876543210", "ananya@jnnce.ac.in", "12 Main Road, Shivamogga");
            feedback.resetMessages();
            addPanel.getSaveButton().doClick();
            assertTrue(feedback.lastType() == JOptionPane.INFORMATION_MESSAGE,
                    "Add valid student shows success feedback");
            assertEquals("", addPanel.getUsnField().getText(),
                    "Add form cleared after successful save");

            fillAddForm(addPanel, "4JN23IS002", "Rahul Sharma", "ISE", "6", "Male",
                    "9123456789", "rahul1@jnnce.ac.in", "Vidyanagar, Shivamogga");
            addPanel.getSaveButton().doClick();

            fillAddForm(addPanel, "4JN23EC003", "Rahul Sharma", "ECE", "6", "Male",
                    "9988776655", "rahul2@jnnce.ac.in", "Sagara");
            addPanel.getSaveButton().doClick();

            // 4. Add duplicate USN
            fillAddForm(addPanel, "4jn23cs001", "Duplicate Student", "CSE", "2", "Male",
                    "9000000000", "dup@jnnce.ac.in", "Addr");
            feedback.resetMessages();
            addPanel.getSaveButton().doClick();
            assertTrue(feedback.lastType() == JOptionPane.ERROR_MESSAGE
                    && feedback.lastMessage().contains("already exists"),
                    "Duplicate USN rejected in AddStudent");

            // 5. Invalid phone number
            fillAddForm(addPanel, "4JN23CS099", "Test User", "CSE", "2", "Male",
                    "12345", "test@jnnce.ac.in", "Addr");
            feedback.resetMessages();
            addPanel.getSaveButton().doClick();
            assertTrue(feedback.lastType() == JOptionPane.ERROR_MESSAGE
                    && feedback.lastMessage().toLowerCase().contains("phone"),
                    "Invalid phone number shows validation error");

            // 6. Invalid email
            fillAddForm(addPanel, "4JN23CS099", "Test User", "CSE", "2", "Male",
                    "9876543210", "invalid-email", "Addr");
            feedback.resetMessages();
            addPanel.getSaveButton().doClick();
            assertTrue(feedback.lastType() == JOptionPane.ERROR_MESSAGE
                    && feedback.lastMessage().toLowerCase().contains("email"),
                    "Invalid email shows validation error");

            // 7. Empty required field
            fillAddForm(addPanel, "", "Test User", "CSE", "2", "Male",
                    "9876543210", "test@jnnce.ac.in", "Addr");
            feedback.resetMessages();
            addPanel.getSaveButton().doClick();
            assertTrue(feedback.lastType() == JOptionPane.ERROR_MESSAGE
                    && feedback.lastMessage().toLowerCase().contains("usn"),
                    "Empty required field shows validation error");

            // 8. ViewStudents displays all 3 records
            dashboard.getNavButton(Dashboard.CARD_VIEW).doClick();
            ViewStudents viewPanel = dashboard.getViewStudentsPanel();
            assertEquals(3, viewPanel.getStudentsTable().getRowCount(),
                    "ViewStudents table displays all 3 saved records");
            assertEquals(8, viewPanel.getStudentsTable().getColumnCount(),
                    "ViewStudents table has 8 columns");

            // 9-12. SearchStudent: by USN, by Name (multiple matches), by Both, and Clear
            dashboard.getNavButton(Dashboard.CARD_SEARCH).doClick();
            SearchStudent searchPanel = dashboard.getSearchStudentPanel();

            searchPanel.getUsnField().setText("4jn23cs001");
            searchPanel.getNameField().setText("");
            searchPanel.getSearchButton().doClick();
            assertEquals(1, searchPanel.getResultsTable().getRowCount(),
                    "Search by USN finds matching student");

            searchPanel.getUsnField().setText("");
            searchPanel.getNameField().setText("rahul sharma");
            searchPanel.getSearchButton().doClick();
            assertEquals(2, searchPanel.getResultsTable().getRowCount(),
                    "Search by name returns all matching students");

            searchPanel.getUsnField().setText("4JN23EC003");
            searchPanel.getNameField().setText("Rahul Sharma");
            searchPanel.getSearchButton().doClick();
            assertEquals(1, searchPanel.getResultsTable().getRowCount(),
                    "Search by both returns exact matching record");
            assertEquals("4JN23EC003", searchPanel.getResultsTable().getValueAt(0, 0),
                    "Search by both displays expected USN");

            searchPanel.getClearButton().doClick();
            assertEquals("", searchPanel.getUsnField().getText(), "Clear search clears USN field");
            assertEquals("", searchPanel.getNameField().getText(), "Clear search clears name field");
            assertEquals(0, searchPanel.getResultsTable().getRowCount(), "Clear search clears results table");

            // 13-14. UpdateStudent: find, USN locked, update details
            dashboard.getNavButton(Dashboard.CARD_UPDATE).doClick();
            UpdateStudent updatePanel = dashboard.getUpdateStudentPanel();
            updatePanel.getSearchUsnField().setText("4JN23CS001");
            updatePanel.getSearchButton().doClick();

            assertEquals("4JN23CS001", updatePanel.getUsnField().getText(), "Update loads USN");
            assertTrue(!updatePanel.getUsnField().isEditable(), "USN field is non-editable in UpdateStudent");

            updatePanel.getNameField().setText("Ananya R");
            updatePanel.getDepartmentCombo().setSelectedItem("Mechanical");
            updatePanel.getSemesterCombo().setSelectedItem("5");
            updatePanel.getAddressArea().setText("New Address, Shivamogga");
            feedback.resetMessages();
            updatePanel.getUpdateButton().doClick();
            assertTrue(feedback.lastType() == JOptionPane.INFORMATION_MESSAGE,
                    "Update student shows success feedback");

            Student updatedRecord = sharedService.findByUsn("4JN23CS001");
            assertTrue(updatedRecord != null
                    && "Ananya R".equals(updatedRecord.getStudentName())
                    && "Mechanical".equals(updatedRecord.getDepartment())
                    && updatedRecord.getSemester() == 5,
                    "Updated record stored in shared StudentService");

            // 15-17. DeleteStudent: search, cancel confirmation, then confirm deletion
            dashboard.getNavButton(Dashboard.CARD_DELETE).doClick();
            DeleteStudent deletePanel = dashboard.getDeleteStudentPanel();
            deletePanel.getSearchUsnField().setText("4JN23EC003");
            deletePanel.getSearchButton().doClick();

            assertEquals("4JN23EC003", deletePanel.getUsnField().getText(), "Delete screen displays USN");
            assertEquals("Rahul Sharma", deletePanel.getNameField().getText(), "Delete screen displays name");
            assertTrue(deletePanel.getDeleteButton().isEnabled(), "Delete button enabled after finding student");

            feedback.nextConfirmResult = false;
            feedback.confirmPrompts.clear();
            deletePanel.getDeleteButton().doClick();
            assertTrue(!feedback.confirmPrompts.isEmpty(), "Delete confirmation dialog shown");
            assertTrue(sharedService.findByUsn("4JN23EC003") != null,
                    "Canceling deletion preserves student record");

            feedback.nextConfirmResult = true;
            feedback.resetMessages();
            deletePanel.getDeleteButton().doClick();
            assertTrue(feedback.lastType() == JOptionPane.INFORMATION_MESSAGE,
                    "Confirming deletion shows success feedback");
            assertTrue(sharedService.findByUsn("4JN23EC003") == null,
                    "Confirming deletion removes student record");
            assertEquals("", deletePanel.getUsnField().getText(),
                    "Delete details cleared after deletion");
            assertTrue(!deletePanel.getDeleteButton().isEnabled(),
                    "Delete button disabled after deletion");

            // 18. Dashboard statistics reflect live data (2 students: Mechanical sem 5, ISE sem 6)
            dashboard.getNavButton(Dashboard.CARD_DASHBOARD).doClick();
            assertEquals("2", dashboard.getTotalStudentsValueLabel().getText(),
                    "Dashboard total students reflects live count (2)");
            assertEquals("2", dashboard.getTotalDepartmentsValueLabel().getText(),
                    "Dashboard departments count reflects live count (2)");
            assertEquals("2", dashboard.getActiveSemestersValueLabel().getText(),
                    "Dashboard active semesters count reflects live count (2)");
            DefaultTableModel semModel = dashboard.getSemesterTableModel();
            assertEquals(1, semModel.getValueAt(4, 1), "Semester 5 count is 1");
            assertEquals(1, semModel.getValueAt(5, 1), "Semester 6 count is 1");

            dashboard.dispose();
        });

        // 19. CSV persistence across simulated restart
        StudentService restartedService = Main.initializeStudentService(new StudentFileHandler(csvPath));
        SwingUtilities.invokeAndWait(() -> {
            Dashboard restartedDashboard = Main.launchGui(restartedService);
            assertEquals(2, restartedDashboard.getViewStudentsPanel().getStudentsTable().getRowCount(),
                    "Reloaded CSV records displayed in ViewStudents after restart");
            assertEquals("Ananya R", restartedService.findByUsn("4JN23CS001").getStudentName(),
                    "Updated record persisted across restart");
            restartedDashboard.dispose();
        });
    }

    private static void runCsvWarningStartupTest(Path tempRoot, CapturedFeedback feedback) throws Exception {
        Path malformedCsv = tempRoot.resolve("malformed_startup.csv");
        String content = String.join(System.lineSeparator(),
                StudentFileHandler.CSV_HEADER,
                "4JN23CS777,Valid Student,CSE,4,Male,9876543210,valid@jnnce.ac.in,Shivamogga",
                "INVALID_ROW"
        ) + System.lineSeparator();
        Files.writeString(malformedCsv, content, StandardCharsets.UTF_8);

        StudentService service = Main.initializeStudentService(new StudentFileHandler(malformedCsv));
        SwingUtilities.invokeAndWait(() -> {
            feedback.resetMessages();
            Dashboard dashboard = Main.launchGui(service);
            assertEquals("CSV Load Warning", feedback.lastTitle(),
                    "Malformed CSV triggers CSV Load Warning dialog on startup");
            assertEquals(1, dashboard.getViewStudentsPanel().getStudentsTable().getRowCount(),
                    "Valid student still loaded when CSV has a malformed line");
            dashboard.dispose();
        });
    }

    private static void fillAddForm(AddStudent addPanel, String usn, String name, String dept,
                                    String sem, String gender, String phone, String email, String address) {
        addPanel.getUsnField().setText(usn);
        addPanel.getNameField().setText(name);
        addPanel.getDepartmentCombo().setSelectedItem(dept);
        addPanel.getSemesterCombo().setSelectedItem(sem);
        addPanel.getGenderCombo().setSelectedItem(gender);
        addPanel.getPhoneField().setText(phone);
        addPanel.getEmailField().setText(email);
        addPanel.getAddressArea().setText(address);
    }

    private static void deleteRecursively(Path root) throws Exception {
        if (!Files.exists(root)) {
            return;
        }
        try (var stream = Files.walk(root)) {
            stream.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (Exception ignored) {
                }
            });
        }
    }

    private static void assertEquals(Object expected, Object actual, String testName) {
        if ((expected == null && actual == null) || (expected != null && expected.equals(actual))) {
            passed++;
            System.out.println("[PASS] " + testName);
        } else {
            failed++;
            System.out.println("[FAIL] " + testName + " - expected=" + expected + ", actual=" + actual);
        }
    }

    private static void assertTrue(boolean condition, String testName) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + testName);
        } else {
            failed++;
            System.out.println("[FAIL] " + testName);
        }
    }
}
