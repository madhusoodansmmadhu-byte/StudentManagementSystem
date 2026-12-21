package model;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Represents a single student record in the Student Management System.
 * USN serves as the unique identifier for a student.
 */
public class Student {

    public static final int MIN_SEMESTER = 1;
    public static final int MAX_SEMESTER = 8;

    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\d{10}$");
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private String usn;
    private String studentName;
    private String department;
    private int semester;
    private String gender;
    private String phoneNumber;
    private String emailAddress;
    private String address;

    /**
     * Constructs a validated Student object with all eight required fields.
     */
    public Student(String usn, String studentName, String department, int semester,
                   String gender, String phoneNumber, String emailAddress, String address) {
        setUsn(usn);
        setStudentName(studentName);
        setDepartment(department);
        setSemester(semester);
        setGender(gender);
        setPhoneNumber(phoneNumber);
        setEmailAddress(emailAddress);
        setAddress(address);
    }

    /**
     * Copy constructor for creating a safe duplicate of an existing Student.
     */
    public Student(Student other) {
        if (other == null) {
            throw new IllegalArgumentException("Student to copy must not be null.");
        }
        this.usn = other.usn;
        this.studentName = other.studentName;
        this.department = other.department;
        this.semester = other.semester;
        this.gender = other.gender;
        this.phoneNumber = other.phoneNumber;
        this.emailAddress = other.emailAddress;
        this.address = other.address;
    }

    public String getUsn() {
        return usn;
    }

    public void setUsn(String usn) {
        this.usn = validateRequiredText(usn, "USN");
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = validateRequiredText(studentName, "Student name");
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = validateRequiredText(department, "Department");
    }

    public int getSemester() {
        return semester;
    }

    public void setSemester(int semester) {
        this.semester = validateSemester(semester);
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = normalizeAndValidateGender(gender);
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = validatePhoneNumber(phoneNumber);
    }

    public String getEmailAddress() {
        return emailAddress;
    }

    public void setEmailAddress(String emailAddress) {
        this.emailAddress = validateEmailAddress(emailAddress);
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = validateRequiredText(address, "Address");
    }

    /**
     * Parses a semester string (such as from CSV or text input) into a valid semester number.
     */
    public static int parseSemester(String semesterText) {
        String trimmed = validateRequiredText(semesterText, "Semester");
        try {
            int parsed = Integer.parseInt(trimmed);
            return validateSemester(parsed);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "Semester must be an integer between " + MIN_SEMESTER + " and " + MAX_SEMESTER + ".");
        }
    }

    private static String validateRequiredText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be empty.");
        }
        return value.trim();
    }

    private static int validateSemester(int semester) {
        if (semester < MIN_SEMESTER || semester > MAX_SEMESTER) {
            throw new IllegalArgumentException(
                    "Semester must be between " + MIN_SEMESTER + " and " + MAX_SEMESTER + ".");
        }
        return semester;
    }

    private static String normalizeAndValidateGender(String gender) {
        String trimmed = validateRequiredText(gender, "Gender");
        String normalized = trimmed.toLowerCase(Locale.ROOT);
        switch (normalized) {
            case "male":
                return "Male";
            case "female":
                return "Female";
            case "other":
                return "Other";
            default:
                throw new IllegalArgumentException("Gender must be Male, Female, or Other.");
        }
    }

    private static String validatePhoneNumber(String phoneNumber) {
        String trimmed = validateRequiredText(phoneNumber, "Phone number");
        if (!PHONE_PATTERN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Phone number must be a valid 10-digit number.");
        }
        return trimmed;
    }

    private static String validateEmailAddress(String emailAddress) {
        String trimmed = validateRequiredText(emailAddress, "Email address");
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Email address format is invalid.");
        }
        return trimmed;
    }

    @Override
    public String toString() {
        return "Student{"
                + "usn='" + usn + '\''
                + ", studentName='" + studentName + '\''
                + ", department='" + department + '\''
                + ", semester=" + semester
                + ", gender='" + gender + '\''
                + ", phoneNumber='" + phoneNumber + '\''
                + ", emailAddress='" + emailAddress + '\''
                + ", address='" + address + '\''
                + '}';
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Student)) {
            return false;
        }
        Student other = (Student) obj;
        return usn.equalsIgnoreCase(other.usn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(usn.toLowerCase(Locale.ROOT));
    }
}
