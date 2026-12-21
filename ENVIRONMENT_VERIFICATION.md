# Environment Verification Report — Phase 1

**Project:** Student Management System (Java Desktop Application / Core Java + Java Swing + CSV)  
**Project Directory:** `c:\Users\HP\Downloads\StudentManagementSystem`  
**Verification Date:** 2026-12-21  

---

## 1. Operating System & Terminal Environment

- **Operating System:** Microsoft Windows 11 Home Single Language (Version `10.0.26300`, 64-bit; `Microsoft Windows NT 10.0.26300.0`)
- **Terminal Access:** Verified via Google Antigravity terminal (`Windows PowerShell 5.1` and `cmd.exe` sub-invocations).
- **Project Folder Accessibility & Permissions:**
  - `c:\Users\HP\Downloads\StudentManagementSystem` exists and is accessible.
  - Current user (`LAPTOP-AEG2K30K\HP`) has `FullControl` (`Allow`) NTFS permissions.
  - File creation and terminal execution in the project directory succeeded.

---

## 2. Java Version & JDK Verification Result

- **Active `java` on `PATH` (`java -version`):**
  - `java version "27.0.1.0.2" 2026-10-21`
  - `Java(TM) SE Runtime Environment (build 27.0.1.0.2+1-2)`
  - `Java HotSpot(TM) 64-Bit Server VM (build 27.0.1.0.2+1-2, mixed mode, sharing)`
  - Runtime `java.home`: `C:\Program Files\Java\jdk-27.0.1.0.2` (`Oracle Corporation`)
- **JDK Verification Result:** **PASS** — Oracle JDK `27.0.1.0.2` is installed at `C:\Program Files\Java\jdk-27.0.1.0.2` and resolves cleanly on `PATH` via `C:\Program Files\Common Files\Oracle\Java\javapath\java.exe`.
- **Additional JDK/JBR Detected on `PATH`:** `C:\Program Files\Android\Android Studio\jbr\bin\java.exe` (OpenJDK / JetBrains Runtime `25.0.4`, build `25.0.4+-16339643-b508.27`) appears second on `PATH`.

---

## 3. Compiler Verification Result

- **Active `javac` on `PATH` (`javac -version`):** `javac 27.0.1.0.2`
- **`where javac` Resolution:**
  1. `C:\Program Files\Common Files\Oracle\Java\javapath\javac.exe` (active)
  2. `C:\Program Files\Android\Android Studio\jbr\bin\javac.exe` (secondary)
- **Compiler Verification Result:** **PASS** — `javac 27.0.1.0.2` is available and compiles Java source files without issues.

---

## 4. `JAVA_HOME` & `PATH` Status

- **`JAVA_HOME` (User & Process environment):** `C:\Program Files\Android\Android Studio\jbr` (points to OpenJDK `25.0.4`, Android Studio's JetBrains Runtime)
- **`JAVA_HOME` (System / Machine environment):** Not set (empty)
- **`PATH` Java Entries:** `C:\Program Files\Common Files\Oracle\Java\javapath` (points to Oracle JDK `27.0.1.0.2` executables)
- **`JAVA_HOME` Status:** **MISMATCH / WARNING** — `JAVA_HOME` points to `C:\Program Files\Android\Android Studio\jbr` (OpenJDK `25.0.4`), whereas `PATH` resolves `java` and `javac` to Oracle JDK `27.0.1.0.2` (`C:\Program Files\Java\jdk-27.0.1.0.2`).

---

## 5. Java Swing Availability

Verified availability and runtime class loading of all required `javax.swing` components in Oracle JDK `27.0.1.0.2` (without external GUI libraries):

| Component | Class | Status |
| :--- | :--- | :--- |
| Frame window | `javax.swing.JFrame` | **PASS** |
| Panel container | `javax.swing.JPanel` | **PASS** |
| Button control | `javax.swing.JButton` | **PASS** |
| Label control | `javax.swing.JLabel` | **PASS** |
| Text input | `javax.swing.JTextField` | **PASS** |
| Table view | `javax.swing.JTable` | **PASS** |
| Scroll container | `javax.swing.JScrollPane` | **PASS** |
| Dialog utility | `javax.swing.JOptionPane` | **PASS** |

- **Graphics Environment:** `GraphicsEnvironment.isHeadless()` returned `false` (GUI execution supported).

---

## 6. Verification Test Results

A temporary Java program (`EnvVerifyTest.java`) was created outside the permanent project directory (in `%TEMP%`), compiled with `javac`, executed with `java`, and deleted afterward (`TEMP_CLEANED=True`).

- **Test Compilation Result:** **PASS** — `javac` exited with code `0` (`JAVAC_EXIT=0`).
- **Test Execution Result:** **PASS** — `java` exited with code `0` (`JAVA_EXIT=0`), loaded all eight Swing classes, rendered and packed a live `JFrame` (`JFRAME_VISIBLE=true`, `DISPLAYABLE=true`), instantiated `JOptionPane` (`JOPTIONPANE_OK=true`), disposed the frame cleanly, and printed `VERIFICATION_TEST_SUCCESS`.
- *(Note on initial test attempt: An initial `Set-Content -Encoding UTF8` command in Windows PowerShell 5.1 wrote a UTF-8 BOM `\ufeff` that `javac` rejected; rewriting the file as UTF-8 without BOM resolved the issue immediately.)*

---

## 7. Issues Discovered

1. **`JAVA_HOME` vs. `PATH` Version Mismatch (Non-blocking for direct CLI compilation, potential issue for tooling):**
   - `PATH` resolves `java` and `javac` to Oracle JDK `27.0.1.0.2` (`C:\Program Files\Java\jdk-27.0.1.0.2`).
   - User-level `JAVA_HOME` is set to `C:\Program Files\Android\Android Studio\jbr` (OpenJDK `25.0.4`), and Machine-level `JAVA_HOME` is unset.
   - Direct `javac`/`java` commands work as expected with JDK `27.0.1.0.2`, but tools or scripts that inspect `%JAVA_HOME%` directly would target OpenJDK `25.0.4` instead of JDK `27.0.1.0.2`.
2. **PowerShell 5.1 UTF-8 BOM Behavior (Minor tooling note):**
   - In Windows PowerShell 5.1, `Set-Content -Encoding UTF8` prepends a UTF-8 BOM (`\ufeff`), which causes `javac` compilation errors unless written without BOM.

---

## 8. Recommended Corrective Actions

Per Phase 1 restrictions, system software and environment variables were **not** modified automatically. Recommended actions for the user:

1. **Align `JAVA_HOME` with the active JDK (Recommended):**
   - Update User (or System) `JAVA_HOME` to `C:\Program Files\Java\jdk-27.0.1.0.2` if you want `JAVA_HOME`-aware tools and scripts to match `java` / `javac` on `PATH` (or confirm whether Android Studio requires `JAVA_HOME` to remain on `jbr`).
2. **Keep `.java` source files UTF-8 without BOM:**
   - Ensure future Java source files written via scripts or editors are saved as UTF-8 without BOM (standard for Java).
