package storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import model.Student;

/**
 * Handles persistent CSV storage for student records.
 * Supports RFC 4180 CSV escaping/parsing, safe initialization, malformed record reporting,
 * and recoverable backups before overwriting files with malformed data.
 */
public class StudentFileHandler {

    public static final String DEFAULT_CSV_PATH = "data/students.csv";
    public static final String CSV_HEADER =
            "USN,StudentName,Department,Semester,Gender,PhoneNumber,EmailAddress,Address";
    private static final int EXPECTED_COLUMN_COUNT = 8;

    private final Path csvPath;

    /**
     * Immutable summary of a CSV load operation.
     */
    public static final class LoadResult {
        private final List<Student> students;
        private final List<String> malformedRecords;
        private final boolean createdNewFile;

        public LoadResult(List<Student> students, List<String> malformedRecords, boolean createdNewFile) {
            this.students = Collections.unmodifiableList(new ArrayList<>(students));
            this.malformedRecords = Collections.unmodifiableList(new ArrayList<>(malformedRecords));
            this.createdNewFile = createdNewFile;
        }

        public List<Student> getStudents() {
            return students;
        }

        public List<String> getMalformedRecords() {
            return malformedRecords;
        }

        public boolean hasMalformedRecords() {
            return !malformedRecords.isEmpty();
        }

        public boolean isCreatedNewFile() {
            return createdNewFile;
        }
    }

    private static final class ParsedCsvRecord {
        private final int recordNumber;
        private final List<String> fields;
        private final boolean unterminatedQuote;

        private ParsedCsvRecord(int recordNumber, List<String> fields, boolean unterminatedQuote) {
            this.recordNumber = recordNumber;
            this.fields = fields;
            this.unterminatedQuote = unterminatedQuote;
        }
    }

    public StudentFileHandler() {
        this(Paths.get(DEFAULT_CSV_PATH));
    }

    public StudentFileHandler(String csvFilePath) {
        this(Paths.get(csvFilePath));
    }

    public StudentFileHandler(Path csvPath) {
        if (csvPath == null) {
            throw new IllegalArgumentException("CSV path must not be null.");
        }
        this.csvPath = csvPath;
    }

    public Path getCsvPath() {
        return csvPath;
    }

    /**
     * Ensures the parent directory and CSV file exist with a valid header if missing or empty.
     *
     * @return true if a new file was created or an empty file was initialized with the header.
     */
    public boolean ensureFileInitialized() throws IOException {
        Path parent = csvPath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        if (!Files.exists(csvPath)) {
            Files.writeString(csvPath, CSV_HEADER + System.lineSeparator(), StandardCharsets.UTF_8);
            return true;
        }

        if (Files.isDirectory(csvPath)) {
            throw new IOException("CSV path points to a directory instead of a file: " + csvPath);
        }

        String existingContent = Files.readString(csvPath, StandardCharsets.UTF_8);
        if (stripUtf8Bom(existingContent).trim().isEmpty()) {
            Files.writeString(csvPath, CSV_HEADER + System.lineSeparator(), StandardCharsets.UTF_8);
            return true;
        }

        return false;
    }

    /**
     * Loads student records from the CSV file without modifying or discarding malformed lines.
     */
    public LoadResult loadStudents() throws IOException {
        boolean createdOrInitialized = ensureFileInitialized();
        String content = Files.readString(csvPath, StandardCharsets.UTF_8);

        List<ParsedCsvRecord> records = parseCsvRecords(content);
        List<Student> loadedStudents = new ArrayList<>();
        List<String> malformedRecords = new ArrayList<>();
        Set<String> seenUsns = new HashSet<>();

        for (int i = 0; i < records.size(); i++) {
            ParsedCsvRecord record = records.get(i);

            if (i == 0 && isHeaderRecord(record.fields)) {
                continue;
            }

            if (record.unterminatedQuote) {
                malformedRecords.add("Record #" + record.recordNumber + ": Unterminated quoted field.");
                continue;
            }

            if (record.fields.size() != EXPECTED_COLUMN_COUNT) {
                malformedRecords.add("Record #" + record.recordNumber + ": Expected "
                        + EXPECTED_COLUMN_COUNT + " columns but found " + record.fields.size() + ".");
                continue;
            }

            try {
                Student student = createStudentFromFields(record.fields);
                String normalizedUsn = student.getUsn().toLowerCase(Locale.ROOT);
                if (!seenUsns.add(normalizedUsn)) {
                    malformedRecords.add("Record #" + record.recordNumber
                            + ": Duplicate USN '" + student.getUsn() + "' ignored during load.");
                    continue;
                }
                loadedStudents.add(student);
            } catch (IllegalArgumentException ex) {
                malformedRecords.add("Record #" + record.recordNumber + ": " + ex.getMessage());
            }
        }

        return new LoadResult(loadedStudents, malformedRecords, createdOrInitialized);
    }

    /**
     * Saves the provided list of students to the CSV file atomically.
     * Creates a recoverable .bak copy first if the existing file contains malformed or duplicate entries.
     */
    public void saveStudents(List<Student> students) throws IOException {
        if (students == null) {
            throw new IllegalArgumentException("Student list must not be null.");
        }

        Path parent = csvPath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        if (Files.isDirectory(csvPath)) {
            throw new IOException("Cannot write CSV because target is a directory: " + csvPath);
        }

        if (Files.exists(csvPath)) {
            String existingContent = Files.readString(csvPath, StandardCharsets.UTF_8);
            if (!stripUtf8Bom(existingContent).trim().isEmpty() && containsMalformedOrDuplicateRecords(existingContent)) {
                createBackup();
            }
        }

        StringBuilder builder = new StringBuilder();
        builder.append(CSV_HEADER).append(System.lineSeparator());
        for (Student student : students) {
            if (student == null) {
                continue;
            }
            builder.append(formatStudentAsCsvRow(student)).append(System.lineSeparator());
        }

        Path tempParent = parent != null ? parent : Paths.get(".");
        Path tempFile = Files.createTempFile(tempParent, "students_", ".tmp");
        try {
            Files.writeString(tempFile, builder.toString(), StandardCharsets.UTF_8);
            Files.move(tempFile, csvPath, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    /**
     * Creates a recoverable backup copy (<filename>.bak) of the current CSV file if it exists.
     */
    public Path createBackup() throws IOException {
        if (!Files.exists(csvPath) || Files.isDirectory(csvPath)) {
            return null;
        }
        Path backupPath = csvPath.resolveSibling(csvPath.getFileName().toString() + ".bak");
        Files.copy(csvPath, backupPath, StandardCopyOption.REPLACE_EXISTING);
        return backupPath;
    }

    public static String formatStudentAsCsvRow(Student student) {
        return String.join(",",
                escapeCsvField(student.getUsn()),
                escapeCsvField(student.getStudentName()),
                escapeCsvField(student.getDepartment()),
                escapeCsvField(String.valueOf(student.getSemester())),
                escapeCsvField(student.getGender()),
                escapeCsvField(student.getPhoneNumber()),
                escapeCsvField(student.getEmailAddress()),
                escapeCsvField(student.getAddress())
        );
    }

    public static String escapeCsvField(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.indexOf(',') >= 0
                || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private boolean containsMalformedOrDuplicateRecords(String content) {
        List<ParsedCsvRecord> records = parseCsvRecords(content);
        Set<String> seenUsns = new HashSet<>();
        for (int i = 0; i < records.size(); i++) {
            ParsedCsvRecord record = records.get(i);
            if (i == 0 && isHeaderRecord(record.fields)) {
                continue;
            }
            if (record.unterminatedQuote || record.fields.size() != EXPECTED_COLUMN_COUNT) {
                return true;
            }
            try {
                Student student = createStudentFromFields(record.fields);
                if (!seenUsns.add(student.getUsn().toLowerCase(Locale.ROOT))) {
                    return true;
                }
            } catch (IllegalArgumentException ex) {
                return true;
            }
        }
        return false;
    }

    private static Student createStudentFromFields(List<String> fields) {
        return new Student(
                fields.get(0),
                fields.get(1),
                fields.get(2),
                Student.parseSemester(fields.get(3)),
                fields.get(4),
                fields.get(5),
                fields.get(6),
                fields.get(7)
        );
    }

    private static boolean isHeaderRecord(List<String> fields) {
        if (fields.size() != EXPECTED_COLUMN_COUNT) {
            return false;
        }
        String[] expected = CSV_HEADER.split(",");
        for (int i = 0; i < expected.length; i++) {
            if (!expected[i].equalsIgnoreCase(fields.get(i).trim())) {
                return false;
            }
        }
        return true;
    }

    private static List<ParsedCsvRecord> parseCsvRecords(String rawContent) {
        String content = stripUtf8Bom(rawContent);
        List<ParsedCsvRecord> records = new ArrayList<>();
        List<String> currentFields = new ArrayList<>();
        StringBuilder currentField = new StringBuilder();
        boolean inQuotes = false;
        boolean fieldHasContent = false;
        int recordNumber = 1;

        for (int i = 0; i < content.length(); i++) {
            char ch = content.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < content.length() && content.charAt(i + 1) == '"') {
                        currentField.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    currentField.append(ch);
                }
            } else {
                if (ch == '"' && currentField.length() == 0) {
                    inQuotes = true;
                    fieldHasContent = true;
                } else if (ch == ',') {
                    currentFields.add(currentField.toString());
                    currentField.setLength(0);
                    fieldHasContent = true;
                } else if (ch == '\r' || ch == '\n') {
                    if (ch == '\r' && i + 1 < content.length() && content.charAt(i + 1) == '\n') {
                        i++;
                    }
                    if (fieldHasContent || !currentFields.isEmpty() || currentField.length() > 0) {
                        currentFields.add(currentField.toString());
                        records.add(new ParsedCsvRecord(recordNumber, currentFields, false));
                        recordNumber++;
                    }
                    currentFields = new ArrayList<>();
                    currentField.setLength(0);
                    fieldHasContent = false;
                } else {
                    currentField.append(ch);
                    fieldHasContent = true;
                }
            }
        }

        if (inQuotes || fieldHasContent || !currentFields.isEmpty() || currentField.length() > 0) {
            currentFields.add(currentField.toString());
            records.add(new ParsedCsvRecord(recordNumber, currentFields, inQuotes));
        }

        return records;
    }

    private static String stripUtf8Bom(String text) {
        if (text != null && !text.isEmpty() && text.charAt(0) == '\uFEFF') {
            return text.substring(1);
        }
        return text == null ? "" : text;
    }
}
