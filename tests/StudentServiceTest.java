import java.util.List;
import model.Student;
import service.StudentService;
import service.StudentService.OperationResult;
import service.StudentService.Status;

/**
 * Phase 4 verification tests for StudentService business logic.
 */
public class StudentServiceTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testViewEmptyList();
        testAddAndDuplicateUsn();
        testSearchScenarios();
        testUpdateScenarios();
        testDeleteScenarios();

        System.out.println("StudentServiceTest Summary: PASSED=" + passed + ", FAILED=" + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testViewEmptyList() {
        StudentService service = new StudentService();
        List<Student> all = service.getAllStudents();
        assertTrue(all != null && all.isEmpty(), "Empty student list returned safely");
    }

    private static void testAddAndDuplicateUsn() {
        StudentService service = new StudentService();
        Student s1 = new Student("4JN23CS001", "Ananya Rao", "CSE", 4, "Female", "9876543210", "ananya@jnnce.ac.in", "Shivamogga");
        OperationResult res1 = service.addStudent(s1);
        assertTrue(res1.isSuccess() && res1.getStatus() == Status.SUCCESS, "Add valid student succeeds");

        Student dup = new Student("4jn23cs001", "Another Name", "ISE", 2, "Male", "9123456789", "other@jnnce.ac.in", "Bhadravathi");
        OperationResult res2 = service.addStudent(dup);
        assertTrue(!res2.isSuccess() && res2.getStatus() == Status.DUPLICATE_USN,
                "Duplicate USN (case-insensitive) rejected");

        OperationResult resNull = service.addStudent(null);
        assertTrue(!resNull.isSuccess() && resNull.getStatus() == Status.INVALID_INPUT,
                "Null student rejected");

        assertEquals(1, service.getAllStudents().size(), "View all returns 1 student");
    }

    private static void testSearchScenarios() {
        StudentService service = new StudentService();
        service.addStudent(new Student("4JN23CS001", "Rahul Sharma", "CSE", 4, "Male", "9876543210", "rahul1@jnnce.ac.in", "Addr 1"));
        service.addStudent(new Student("4JN23IS002", "Rahul Sharma", "ISE", 6, "Male", "9876543211", "rahul2@jnnce.ac.in", "Addr 2"));
        service.addStudent(new Student("4JN23EC003", "Priya Nair", "ECE", 4, "Female", "9876543212", "priya@jnnce.ac.in", "Addr 3"));

        // Search with neither field
        OperationResult emptyQuery = service.searchStudents("  ", null);
        assertTrue(!emptyQuery.isSuccess() && emptyQuery.getStatus() == Status.INVALID_INPUT,
                "Search with no criteria returns INVALID_INPUT");

        // A. Search by USN only (case-insensitive)
        OperationResult byUsn = service.searchStudents("4jn23ec003", "");
        assertTrue(byUsn.isSuccess() && byUsn.getStudents().size() == 1
                && "Priya Nair".equals(byUsn.getStudents().get(0).getStudentName()),
                "Search by USN only succeeds case-insensitively");

        // B. Search by Name only with duplicate names (case-insensitive)
        OperationResult byName = service.searchStudents("", "rahul sharma");
        assertTrue(byName.isSuccess() && byName.getStudents().size() == 2,
                "Search by name returns all students with matching name");

        // C. Search by both USN and Name (matching pair)
        OperationResult byBoth = service.searchStudents("4JN23IS002", "RAHUL SHARMA");
        assertTrue(byBoth.isSuccess() && byBoth.getStudents().size() == 1
                && "4JN23IS002".equals(byBoth.getStudents().get(0).getUsn()),
                "Search by both USN and name returns exact matching student");

        // C. Search by both where one does not match
        OperationResult mismatchBoth = service.searchStudents("4JN23IS002", "Priya Nair");
        assertTrue(!mismatchBoth.isSuccess() && mismatchBoth.getStatus() == Status.NOT_FOUND
                && mismatchBoth.getStudents().isEmpty(),
                "Search by both with mismatched pair returns NOT_FOUND");
    }

    private static void testUpdateScenarios() {
        StudentService service = new StudentService();
        service.addStudent(new Student("4JN23CS010", "Sneha K", "CSE", 3, "Female", "9876543210", "sneha@jnnce.ac.in", "Old Address"));

        Student updated = new Student("4jn23cs010", "Sneha Kulkarni", "CSE", 4, "Female", "9998887776", "sneha.k@jnnce.ac.in", "New Address");
        OperationResult updateOk = service.updateStudent(updated);
        assertTrue(updateOk.isSuccess() && updateOk.getStatus() == Status.SUCCESS,
                "Update existing student succeeds");

        Student stored = service.findByUsn("4JN23CS010");
        assertTrue(stored != null
                && "4JN23CS010".equals(stored.getUsn())
                && "Sneha Kulkarni".equals(stored.getStudentName())
                && stored.getSemester() == 4
                && "New Address".equals(stored.getAddress()),
                "Updated fields stored while preserving original USN");

        Student changeUsnAttempt = new Student("4JN23CS999", "Sneha Kulkarni", "CSE", 4, "Female", "9998887776", "sneha.k@jnnce.ac.in", "New Address");
        OperationResult changeUsnRes = service.updateStudent("4JN23CS010", changeUsnAttempt);
        assertTrue(!changeUsnRes.isSuccess() && changeUsnRes.getStatus() == Status.INVALID_INPUT,
                "Changing USN during normal update is rejected");

        Student missing = new Student("4JN23CS404", "Ghost", "CSE", 1, "Male", "9876543210", "g@jnnce.ac.in", "Nowhere");
        OperationResult updateMissing = service.updateStudent(missing);
        assertTrue(!updateMissing.isSuccess() && updateMissing.getStatus() == Status.NOT_FOUND,
                "Updating nonexistent USN returns NOT_FOUND");
    }

    private static void testDeleteScenarios() {
        StudentService service = new StudentService();
        service.addStudent(new Student("4JN23CS020", "Vikram", "ME", 5, "Male", "9876543210", "vikram@jnnce.ac.in", "Addr"));

        OperationResult delOk = service.deleteStudent("4jn23cs020");
        assertTrue(delOk.isSuccess() && delOk.getStatus() == Status.SUCCESS,
                "Delete existing student succeeds case-insensitively");
        assertEquals(0, service.getAllStudents().size(), "Student list empty after delete");

        OperationResult delMissing = service.deleteStudent("4JN23CS020");
        assertTrue(!delMissing.isSuccess() && delMissing.getStatus() == Status.NOT_FOUND,
                "Deleting nonexistent USN returns NOT_FOUND");
    }

    private static void assertEquals(int expected, int actual, String testName) {
        if (expected == actual) {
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
