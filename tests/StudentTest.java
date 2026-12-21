import model.Student;

/**
 * Phase 3 verification tests for the Student data model.
 */
public class StudentTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testValidStudentCreationAndGetters();
        testSettersAndNormalization();
        testInvalidInputs();
        testEqualsHashCodeAndToString();

        System.out.println("StudentTest Summary: PASSED=" + passed + ", FAILED=" + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testValidStudentCreationAndGetters() {
        Student student = new Student(
                " 4JN23CS001 ",
                " Ananya Rao ",
                " CSE ",
                4,
                "female",
                "9876543210",
                "ananya.rao@jnnce.ac.in",
                "12 Main Road, Shivamogga"
        );

        assertEquals("4JN23CS001", student.getUsn(), "USN stored trimmed");
        assertEquals("Ananya Rao", student.getStudentName(), "StudentName stored trimmed");
        assertEquals("CSE", student.getDepartment(), "Department stored trimmed");
        assertEquals(4, student.getSemester(), "Semester stored");
        assertEquals("Female", student.getGender(), "Gender normalized");
        assertEquals("9876543210", student.getPhoneNumber(), "PhoneNumber stored");
        assertEquals("ananya.rao@jnnce.ac.in", student.getEmailAddress(), "Email stored");
        assertEquals("12 Main Road, Shivamogga", student.getAddress(), "Address stored");
    }

    private static void testSettersAndNormalization() {
        Student student = new Student(
                "4JN23CS002", "Kiran Kumar", "ISE", 2,
                "Male", "9123456789", "kiran@example.com", "Vidyanagar, Shivamogga"
        );

        student.setStudentName("Kiran K");
        student.setDepartment("AI&ML");
        student.setSemester(6);
        student.setGender("OTHER");
        student.setPhoneNumber("9988776655");
        student.setEmailAddress("kiran.k@jnnce.ac.in");
        student.setAddress("Savalanga Road, Shivamogga");

        assertEquals("Kiran K", student.getStudentName(), "Setter updates name");
        assertEquals("AI&ML", student.getDepartment(), "Setter updates department");
        assertEquals(6, student.getSemester(), "Setter updates semester");
        assertEquals("Other", student.getGender(), "Setter normalizes gender");
        assertEquals("9988776655", student.getPhoneNumber(), "Setter updates phone");
        assertEquals("kiran.k@jnnce.ac.in", student.getEmailAddress(), "Setter updates email");
        assertEquals("Savalanga Road, Shivamogga", student.getAddress(), "Setter updates address");
    }

    private static void testInvalidInputs() {
        assertThrows(() -> new Student("", "Name", "CSE", 1, "Male", "9876543210", "a@b.com", "Addr"),
                "Empty USN rejected");
        assertThrows(() -> new Student("4JN23CS001", "   ", "CSE", 1, "Male", "9876543210", "a@b.com", "Addr"),
                "Blank name rejected");
        assertThrows(() -> new Student("4JN23CS001", "Name", null, 1, "Male", "9876543210", "a@b.com", "Addr"),
                "Null department rejected");
        assertThrows(() -> new Student("4JN23CS001", "Name", "CSE", 0, "Male", "9876543210", "a@b.com", "Addr"),
                "Semester 0 rejected");
        assertThrows(() -> new Student("4JN23CS001", "Name", "CSE", 9, "Male", "9876543210", "a@b.com", "Addr"),
                "Semester 9 rejected");
        assertThrows(() -> new Student("4JN23CS001", "Name", "CSE", 3, "Invalid", "9876543210", "a@b.com", "Addr"),
                "Invalid gender rejected");
        assertThrows(() -> new Student("4JN23CS001", "Name", "CSE", 3, "Male", "12345", "a@b.com", "Addr"),
                "Short phone rejected");
        assertThrows(() -> new Student("4JN23CS001", "Name", "CSE", 3, "Male", "98765abcde", "a@b.com", "Addr"),
                "Non-digit phone rejected");
        assertThrows(() -> new Student("4JN23CS001", "Name", "CSE", 3, "Male", "9876543210", "bad-email", "Addr"),
                "Invalid email rejected");
        assertThrows(() -> new Student("4JN23CS001", "Name", "CSE", 3, "Male", "9876543210", "a@b.com", ""),
                "Empty address rejected");
        assertThrows(() -> Student.parseSemester("abc"), "Non-numeric semester string rejected");
    }

    private static void testEqualsHashCodeAndToString() {
        Student s1 = new Student("4JN23CS010", "Meera", "ECE", 5, "Female", "9876543210", "m@jnnce.ac.in", "Addr 1");
        Student s2 = new Student("4jn23cs010", "Meera B", "ECE", 5, "Female", "9876543211", "m2@jnnce.ac.in", "Addr 2");
        assertTrue(s1.equals(s2), "Case-insensitive USN equality");
        assertEquals(s1.hashCode(), s2.hashCode(), "Case-insensitive USN hashCode");
        assertTrue(s1.toString().contains("4JN23CS010") && s1.toString().contains("Meera"),
                "toString contains student details");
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

    private static void assertThrows(Runnable action, String testName) {
        try {
            action.run();
            failed++;
            System.out.println("[FAIL] " + testName + " - expected IllegalArgumentException");
        } catch (IllegalArgumentException ex) {
            passed++;
            System.out.println("[PASS] " + testName + " (" + ex.getMessage() + ")");
        }
    }
}
