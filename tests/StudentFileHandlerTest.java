import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import model.Student;
import service.StudentService;
import service.StudentService.OperationResult;
import service.StudentService.Status;
import storage.StudentFileHandler;
import storage.StudentFileHandler.LoadResult;

/**
 * Phase 5 verification tests for CSV file storage and StudentService integration.
 */
public class StudentFileHandlerTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        Path tempRoot = Files.createTempDirectory("sms_phase5_test_");
        try {
            testCreateMissingCsvAndDirectory(tempRoot);
            testEmptyCsvFileHandling(tempRoot);
            testSaveReloadAndAllEightFields(tempRoot);
            testCommasAndQuotesEscaping(tempRoot);
            testServiceUpdateAndDeletePersistence(tempRoot);
            testMalformedRecordsAndBackupPreservation(tempRoot);
            testFailedWriteRollback(tempRoot);
        } finally {
            deleteRecursively(tempRoot);
        }

        System.out.println("StudentFileHandlerTest Summary: PASSED=" + passed + ", FAILED=" + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testCreateMissingCsvAndDirectory(Path tempRoot) throws IOException {
        Path csvPath = tempRoot.resolve("nested_data").resolve("students.csv");
        StudentFileHandler handler = new StudentFileHandler(csvPath);
        LoadResult result = handler.loadStudents();

        assertTrue(Files.exists(csvPath), "Missing directory and CSV file created");
        assertTrue(result.isCreatedNewFile(), "LoadResult indicates new file created");
        assertTrue(result.getStudents().isEmpty(), "New CSV yields empty student list");

        String content = Files.readString(csvPath, StandardCharsets.UTF_8).trim();
        assertEquals(StudentFileHandler.CSV_HEADER, content, "CSV header written on new file");
    }

    private static void testEmptyCsvFileHandling(Path tempRoot) throws IOException {
        Path csvPath = tempRoot.resolve("empty.csv");
        Files.writeString(csvPath, "", StandardCharsets.UTF_8);

        StudentFileHandler handler = new StudentFileHandler(csvPath);
        LoadResult result = handler.loadStudents();
        assertTrue(result.getStudents().isEmpty() && !result.hasMalformedRecords(),
                "Empty CSV file handled safely without errors");
        String content = Files.readString(csvPath, StandardCharsets.UTF_8).trim();
        assertEquals(StudentFileHandler.CSV_HEADER, content, "Header initialized for empty CSV file");
    }

    private static void testSaveReloadAndAllEightFields(Path tempRoot) throws IOException {
        Path csvPath = tempRoot.resolve("persist.csv");
        StudentService writerService = new StudentService(new StudentFileHandler(csvPath));

        Student s1 = new Student("4JN23CS001", "Ananya Rao", "CSE", 4, "Female", "9876543210", "ananya@jnnce.ac.in", "Shivamogga");
        Student s2 = new Student("4JN23IS002", "Kiran Kumar", "ISE", 6, "Male", "9123456789", "kiran@jnnce.ac.in", "Bhadravathi");
        Student s3 = new Student("4JN23EC003", "Meera Nair", "ECE", 2, "Female", "9988776655", "meera@jnnce.ac.in", "Sagara");

        assertTrue(writerService.addStudent(s1).isSuccess(), "Save single student succeeds");
        assertTrue(writerService.addStudent(s2).isSuccess(), "Save second student succeeds");
        assertTrue(writerService.addStudent(s3).isSuccess(), "Save third student succeeds");

        // Simulate restarting application with a fresh StudentService & StudentFileHandler
        StudentService reloadedService = new StudentService(new StudentFileHandler(csvPath));
        List<Student> loaded = reloadedService.getAllStudents();
        assertEquals(3, loaded.size(), "Reloaded all 3 students after restart");

        Student r1 = reloadedService.findByUsn("4JN23CS001");
        assertTrue(r1 != null
                && "4JN23CS001".equals(r1.getUsn())
                && "Ananya Rao".equals(r1.getStudentName())
                && "CSE".equals(r1.getDepartment())
                && r1.getSemester() == 4
                && "Female".equals(r1.getGender())
                && "9876543210".equals(r1.getPhoneNumber())
                && "ananya@jnnce.ac.in".equals(r1.getEmailAddress())
                && "Shivamogga".equals(r1.getAddress()),
                "All 8 fields preserved accurately across restart");
    }

    private static void testCommasAndQuotesEscaping(Path tempRoot) throws IOException {
        Path csvPath = tempRoot.resolve("escaping.csv");
        StudentService service = new StudentService(new StudentFileHandler(csvPath));

        Student special = new Student(
                "4JN23CS050",
                "Rao, \"Ananya\" Jr.",
                "Computer Science, AI",
                5,
                "Female",
                "9876543210",
                "ananya.jr@jnnce.ac.in",
                "#12, 1st Cross, \"B\" Block, Shivamogga"
        );
        assertTrue(service.addStudent(special).isSuccess(), "Student with commas and quotes saved");

        StudentService reloaded = new StudentService(new StudentFileHandler(csvPath));
        Student loaded = reloaded.findByUsn("4JN23CS050");
        assertTrue(loaded != null
                && "Rao, \"Ananya\" Jr.".equals(loaded.getStudentName())
                && "Computer Science, AI".equals(loaded.getDepartment())
                && "#12, 1st Cross, \"B\" Block, Shivamogga".equals(loaded.getAddress()),
                "Commas and quotation marks preserved exactly on reload");
    }

    private static void testServiceUpdateAndDeletePersistence(Path tempRoot) throws IOException {
        Path csvPath = tempRoot.resolve("crud.csv");
        StudentService service = new StudentService(new StudentFileHandler(csvPath));

        service.addStudent(new Student("4JN23CS011", "Vikram", "CSE", 3, "Male", "9876543210", "vikram@jnnce.ac.in", "Old Addr"));
        service.addStudent(new Student("4JN23CS012", "Divya", "ISE", 3, "Female", "9876543211", "divya@jnnce.ac.in", "Addr 2"));

        Student updated = new Student("4JN23CS011", "Vikram S", "AI&ML", 4, "Male", "9998887776", "vikram.s@jnnce.ac.in", "New, Addr");
        assertTrue(service.updateStudent(updated).isSuccess(), "Update student persists to CSV");

        StudentService afterUpdate = new StudentService(new StudentFileHandler(csvPath));
        Student reloadedUpdated = afterUpdate.findByUsn("4JN23CS011");
        assertTrue(reloadedUpdated != null
                && "Vikram S".equals(reloadedUpdated.getStudentName())
                && "AI&ML".equals(reloadedUpdated.getDepartment())
                && reloadedUpdated.getSemester() == 4
                && "New, Addr".equals(reloadedUpdated.getAddress()),
                "Updated fields verified in CSV after reload");

        assertTrue(afterUpdate.deleteStudent("4JN23CS012").isSuccess(), "Delete student persists to CSV");

        StudentService afterDelete = new StudentService(new StudentFileHandler(csvPath));
        assertEquals(1, afterDelete.getStudentCount(), "Deleted student removed from CSV");
        assertTrue(afterDelete.findByUsn("4JN23CS012") == null, "Deleted USN absent after reload");
    }

    private static void testMalformedRecordsAndBackupPreservation(Path tempRoot) throws IOException {
        Path csvPath = tempRoot.resolve("malformed.csv");
        String rawCsv = String.join(System.lineSeparator(),
                StudentFileHandler.CSV_HEADER,
                "4JN23CS101,Valid Student,CSE,4,Male,9876543210,valid@jnnce.ac.in,Shivamogga",
                "BROKEN_ROW_ONLY_TWO_COLS,Bad",
                "4JN23CS102,Bad Sem,CSE,99,Male,9876543210,bad@jnnce.ac.in,Addr",
                "4JN23CS101,Duplicate Usn,ISE,2,Female,9123456789,dup@jnnce.ac.in,Addr",
                "4JN23CS103,Second Valid,ECE,6,Female,9123456789,second@jnnce.ac.in,Sagara"
        ) + System.lineSeparator();
        Files.writeString(csvPath, rawCsv, StandardCharsets.UTF_8);

        StudentFileHandler handler = new StudentFileHandler(csvPath);
        LoadResult loadResult = handler.loadStudents();

        assertEquals(2, loadResult.getStudents().size(), "Valid unique students loaded despite malformed rows");
        assertEquals(3, loadResult.getMalformedRecords().size(), "All 3 malformed/duplicate rows reported");
        assertEquals(rawCsv, Files.readString(csvPath, StandardCharsets.UTF_8),
                "Original CSV untouched during load");

        // Now save via StudentService; a recoverable .bak copy must be created before rewriting
        StudentService service = new StudentService(handler);
        OperationResult addRes = service.addStudent(new Student(
                "4JN23CS104", "Third Valid", "ME", 8, "Other", "9988776655", "third@jnnce.ac.in", "Bhadravathi"
        ));
        assertTrue(addRes.isSuccess(), "Adding new student after malformed load succeeds");

        Path backupPath = csvPath.resolveSibling("malformed.csv.bak");
        assertTrue(Files.exists(backupPath), "Recoverable backup (.bak) created before overwriting malformed CSV");
        assertEquals(rawCsv, Files.readString(backupPath, StandardCharsets.UTF_8),
                "Backup preserves original malformed CSV contents");
        assertEquals(3, new StudentService(new StudentFileHandler(csvPath)).getStudentCount(),
                "Saved CSV contains valid loaded records plus newly added student");
    }

    private static void testFailedWriteRollback(Path tempRoot) throws IOException {
        Path csvPath = tempRoot.resolve("rollback.csv");
        final boolean[] failWrites = {false};
        StudentFileHandler controlledHandler = new StudentFileHandler(csvPath) {
            @Override
            public void saveStudents(List<Student> students) throws IOException {
                if (failWrites[0]) {
                    throw new IOException("Simulated disk write failure");
                }
                super.saveStudents(students);
            }
        };

        StudentService service = new StudentService(controlledHandler);
        Student s1 = new Student("4JN23CS201", "Initial", "CSE", 4, "Male", "9876543210", "init@jnnce.ac.in", "Addr");
        assertTrue(service.addStudent(s1).isSuccess(), "Initial add succeeds before simulated failure");

        failWrites[0] = true;
        OperationResult failedAdd = service.addStudent(
                new Student("4JN23CS202", "Unsaved", "CSE", 4, "Female", "9876543211", "u@jnnce.ac.in", "Addr"));
        assertTrue(!failedAdd.isSuccess() && failedAdd.getStatus() == Status.STORAGE_ERROR,
                "Failed CSV write on add returns STORAGE_ERROR");
        assertEquals(1, service.getStudentCount(), "In-memory list rolled back after failed add write");

        OperationResult failedUpdate = service.updateStudent(
                new Student("4JN23CS201", "Changed", "ISE", 5, "Male", "9876543210", "init@jnnce.ac.in", "New Addr"));
        assertTrue(!failedUpdate.isSuccess() && failedUpdate.getStatus() == Status.STORAGE_ERROR,
                "Failed CSV write on update returns STORAGE_ERROR");
        assertEquals("Initial", service.findByUsn("4JN23CS201").getStudentName(),
                "In-memory record rolled back after failed update write");

        OperationResult failedDelete = service.deleteStudent("4JN23CS201");
        assertTrue(!failedDelete.isSuccess() && failedDelete.getStatus() == Status.STORAGE_ERROR,
                "Failed CSV write on delete returns STORAGE_ERROR");
        assertEquals(1, service.getStudentCount(), "In-memory record restored after failed delete write");
    }

    private static void deleteRecursively(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (var stream = Files.walk(root)) {
            stream.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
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
