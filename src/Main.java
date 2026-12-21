import gui.Dashboard;
import gui.UiStyles;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import javax.swing.SwingUtilities;
import service.StudentService;
import storage.StudentFileHandler;
import storage.StudentFileHandler.LoadResult;

/**
 * Application entry point for the Student Management System.
 * Initializes CSV storage and a single shared StudentService, then launches the Java Swing Dashboard.
 */
public class Main {

    public static void main(String[] args) {
        StudentFileHandler fileHandler = new StudentFileHandler();
        StudentService studentService;
        try {
            studentService = initializeStudentService(fileHandler);
        } catch (IOException ex) {
            String errorMessage = "Unable to initialize CSV storage (" + ex.getMessage() + ").";
            System.err.println("Startup error: " + errorMessage);
            if (!GraphicsEnvironment.isHeadless()) {
                SwingUtilities.invokeLater(() ->
                        UiStyles.showError(null, "Startup Error", errorMessage));
            }
            return;
        }

        if (args != null && args.length > 0 && "--verify".equalsIgnoreCase(args[0])) {
            System.out.println("=== Student Management System (Stage 2 Startup Check) ===");
            System.out.println("CSV Storage Path : " + fileHandler.getCsvPath().toAbsolutePath());
            System.out.println("Loaded Students  : " + studentService.getStudentCount());
            return;
        }

        SwingUtilities.invokeLater(() -> launchGui(studentService));
    }

    /**
     * Initializes StudentService using the provided StudentFileHandler and loads saved CSV records.
     */
    public static StudentService initializeStudentService(StudentFileHandler fileHandler) throws IOException {
        return new StudentService(fileHandler);
    }

    /**
     * Creates and displays the shared Dashboard window on the Swing Event Dispatch Thread,
     * surfacing any CSV load warnings detected at startup.
     */
    public static Dashboard launchGui(StudentService studentService) {
        Dashboard dashboard = new Dashboard(studentService);
        dashboard.setVisible(true);

        LoadResult loadResult = studentService.getLastLoadResult();
        if (loadResult != null && loadResult.hasMalformedRecords()) {
            StringBuilder warningBuilder = new StringBuilder();
            warningBuilder.append("Some CSV rows could not be loaded and were skipped:\n\n");
            for (String warning : loadResult.getMalformedRecords()) {
                warningBuilder.append("- ").append(warning).append('\n');
            }
            UiStyles.showWarning(dashboard, "CSV Load Warning", warningBuilder.toString());
        }

        return dashboard;
    }
}
