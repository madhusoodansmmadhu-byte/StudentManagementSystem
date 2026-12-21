package service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import model.Student;
import storage.StudentFileHandler;
import storage.StudentFileHandler.LoadResult;

/**
 * Manages student records using an ArrayList and optionally persists changes via StudentFileHandler.
 * Keeps business logic completely independent of Java Swing.
 */
public class StudentService {

    /**
     * Outcome codes for student service operations.
     */
    public enum Status {
        SUCCESS,
        INVALID_INPUT,
        DUPLICATE_USN,
        NOT_FOUND,
        STORAGE_ERROR
    }

    /**
     * Immutable result object describing the outcome of a service operation.
     */
    public static final class OperationResult {
        private final boolean success;
        private final Status status;
        private final String message;
        private final Student student;
        private final List<Student> students;

        private OperationResult(boolean success, Status status, String message,
                                Student student, List<Student> students) {
            this.success = success;
            this.status = status;
            this.message = message;
            this.student = student;
            this.students = students == null
                    ? Collections.emptyList()
                    : Collections.unmodifiableList(new ArrayList<>(students));
        }

        public static OperationResult success(String message) {
            return new OperationResult(true, Status.SUCCESS, message, null, Collections.emptyList());
        }

        public static OperationResult success(String message, Student student) {
            return new OperationResult(true, Status.SUCCESS, message, student, Collections.emptyList());
        }

        public static OperationResult success(String message, List<Student> students) {
            return new OperationResult(true, Status.SUCCESS, message, null, students);
        }

        public static OperationResult failure(Status status, String message) {
            return new OperationResult(false, status, message, null, Collections.emptyList());
        }

        public boolean isSuccess() {
            return success;
        }

        public Status getStatus() {
            return status;
        }

        public String getMessage() {
            return message;
        }

        public Student getStudent() {
            return student;
        }

        public List<Student> getStudents() {
            return students;
        }
    }

    private final ArrayList<Student> students;
    private final StudentFileHandler fileHandler;
    private LoadResult lastLoadResult;

    /**
     * Creates an in-memory StudentService without CSV persistence.
     */
    public StudentService() {
        this.students = new ArrayList<>();
        this.fileHandler = null;
        this.lastLoadResult = null;
    }

    /**
     * Creates a StudentService backed by StudentFileHandler and loads existing CSV records.
     */
    public StudentService(StudentFileHandler fileHandler) throws IOException {
        if (fileHandler == null) {
            throw new IllegalArgumentException("StudentFileHandler must not be null.");
        }
        this.students = new ArrayList<>();
        this.fileHandler = fileHandler;
        reloadFromStorage();
    }

    /**
     * Reloads student records from CSV storage into the in-memory ArrayList.
     */
    public LoadResult reloadFromStorage() throws IOException {
        if (fileHandler == null) {
            return null;
        }
        LoadResult result = fileHandler.loadStudents();
        students.clear();
        for (Student student : result.getStudents()) {
            students.add(new Student(student));
        }
        this.lastLoadResult = result;
        return result;
    }

    public LoadResult getLastLoadResult() {
        return lastLoadResult;
    }

    /**
     * Adds a new student record if valid and unique, persisting to CSV when configured.
     */
    public OperationResult addStudent(Student student) {
        if (student == null) {
            return OperationResult.failure(Status.INVALID_INPUT, "Student record must not be null.");
        }

        Student validatedCopy;
        try {
            validatedCopy = new Student(student);
        } catch (IllegalArgumentException ex) {
            return OperationResult.failure(Status.INVALID_INPUT, ex.getMessage());
        }

        if (findIndexByUsn(validatedCopy.getUsn()) >= 0) {
            return OperationResult.failure(
                    Status.DUPLICATE_USN,
                    "A student with USN '" + validatedCopy.getUsn() + "' already exists."
            );
        }

        students.add(validatedCopy);
        if (fileHandler != null) {
            try {
                fileHandler.saveStudents(students);
            } catch (IOException ex) {
                students.remove(students.size() - 1);
                return OperationResult.failure(
                        Status.STORAGE_ERROR,
                        "Failed to save added student to CSV: " + ex.getMessage()
                );
            }
        }

        return OperationResult.success(
                "Student added successfully: " + validatedCopy.getUsn(),
                new Student(validatedCopy)
        );
    }

    /**
     * Returns all student records currently in memory.
     */
    public List<Student> getAllStudents() {
        List<Student> copies = new ArrayList<>(students.size());
        for (Student student : students) {
            copies.add(new Student(student));
        }
        return Collections.unmodifiableList(copies);
    }

    /**
     * Returns the current number of managed student records.
     */
    public int getStudentCount() {
        return students.size();
    }

    /**
     * Finds a single student by USN (case-insensitive), or returns null if not found.
     */
    public Student findByUsn(String usn) {
        int index = findIndexByUsn(usn);
        return index >= 0 ? new Student(students.get(index)) : null;
    }

    /**
     * Searches in-memory students by USN only, student name only, or both (case-insensitive).
     */
    public OperationResult searchStudents(String usn, String studentName) {
        String trimmedUsn = normalizeQuery(usn);
        String trimmedName = normalizeQuery(studentName);

        if (trimmedUsn.isEmpty() && trimmedName.isEmpty()) {
            return OperationResult.failure(
                    Status.INVALID_INPUT,
                    "Please provide a USN, a student name, or both to search."
            );
        }

        List<Student> matches = new ArrayList<>();
        for (Student student : students) {
            boolean usnMatches = trimmedUsn.isEmpty() || student.getUsn().equalsIgnoreCase(trimmedUsn);
            boolean nameMatches = trimmedName.isEmpty() || student.getStudentName().equalsIgnoreCase(trimmedName);
            if (usnMatches && nameMatches) {
                matches.add(new Student(student));
            }
        }

        if (matches.isEmpty()) {
            return OperationResult.failure(Status.NOT_FOUND, "No matching student records found.");
        }

        return OperationResult.success(
                "Found " + matches.size() + " matching student record(s).",
                matches
        );
    }

    /**
     * Updates an existing student identified by updatedStudent.getUsn().
     */
    public OperationResult updateStudent(Student updatedStudent) {
        if (updatedStudent == null) {
            return OperationResult.failure(Status.INVALID_INPUT, "Updated student record must not be null.");
        }
        return updateStudent(updatedStudent.getUsn(), updatedStudent);
    }

    /**
     * Updates an existing student identified by targetUsn without changing the USN,
     * persisting changes to CSV when configured.
     */
    public OperationResult updateStudent(String targetUsn, Student updatedStudent) {
        String trimmedUsn = normalizeQuery(targetUsn);
        if (trimmedUsn.isEmpty()) {
            return OperationResult.failure(Status.INVALID_INPUT, "USN must not be empty.");
        }
        if (updatedStudent == null) {
            return OperationResult.failure(Status.INVALID_INPUT, "Updated student record must not be null.");
        }
        if (!trimmedUsn.equalsIgnoreCase(normalizeQuery(updatedStudent.getUsn()))) {
            return OperationResult.failure(
                    Status.INVALID_INPUT,
                    "USN cannot be changed during a student update."
            );
        }

        int index = findIndexByUsn(trimmedUsn);
        if (index < 0) {
            return OperationResult.failure(
                    Status.NOT_FOUND,
                    "Student with USN '" + trimmedUsn + "' was not found."
            );
        }

        Student existing = students.get(index);
        Student replacement;
        try {
            replacement = new Student(
                    existing.getUsn(),
                    updatedStudent.getStudentName(),
                    updatedStudent.getDepartment(),
                    updatedStudent.getSemester(),
                    updatedStudent.getGender(),
                    updatedStudent.getPhoneNumber(),
                    updatedStudent.getEmailAddress(),
                    updatedStudent.getAddress()
            );
        } catch (IllegalArgumentException ex) {
            return OperationResult.failure(Status.INVALID_INPUT, ex.getMessage());
        }

        students.set(index, replacement);
        if (fileHandler != null) {
            try {
                fileHandler.saveStudents(students);
            } catch (IOException ex) {
                students.set(index, existing);
                return OperationResult.failure(
                        Status.STORAGE_ERROR,
                        "Failed to save updated student to CSV: " + ex.getMessage()
                );
            }
        }

        return OperationResult.success(
                "Student updated successfully: " + existing.getUsn(),
                new Student(replacement)
        );
    }

    /**
     * Deletes the student matching the given USN (case-insensitive), persisting changes to CSV.
     */
    public OperationResult deleteStudent(String usn) {
        String trimmedUsn = normalizeQuery(usn);
        if (trimmedUsn.isEmpty()) {
            return OperationResult.failure(Status.INVALID_INPUT, "USN must not be empty.");
        }

        int index = findIndexByUsn(trimmedUsn);
        if (index < 0) {
            return OperationResult.failure(
                    Status.NOT_FOUND,
                    "Student with USN '" + trimmedUsn + "' was not found."
            );
        }

        Student removed = students.remove(index);
        if (fileHandler != null) {
            try {
                fileHandler.saveStudents(students);
            } catch (IOException ex) {
                students.add(index, removed);
                return OperationResult.failure(
                        Status.STORAGE_ERROR,
                        "Failed to save student deletion to CSV: " + ex.getMessage()
                );
            }
        }

        return OperationResult.success(
                "Student deleted successfully: " + removed.getUsn(),
                new Student(removed)
        );
    }

    private int findIndexByUsn(String usn) {
        String trimmed = normalizeQuery(usn);
        if (trimmed.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < students.size(); i++) {
            if (students.get(i).getUsn().equalsIgnoreCase(trimmed)) {
                return i;
            }
        }
        return -1;
    }

    private static String normalizeQuery(String value) {
        return value == null ? "" : value.trim();
    }
}
