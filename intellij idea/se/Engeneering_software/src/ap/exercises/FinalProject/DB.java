package ap.exercises.FinalProject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DB {
    public static final String DB_URL = "jdbc:sqlite:library.db";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    public static void initDatabase() {
        String[] createStatements = {
                "CREATE TABLE IF NOT EXISTS students (" +
                        "studentId TEXT PRIMARY KEY, " +
                        "name TEXT NOT NULL, " +
                        "username TEXT NOT NULL UNIQUE, " +
                        "password TEXT NOT NULL, " +
                        "active INTEGER NOT NULL DEFAULT 1)",
                "CREATE TABLE IF NOT EXISTS books (" +
                        "title TEXT PRIMARY KEY, " +
                        "author TEXT NOT NULL, " +
                        "year INTEGER NOT NULL, " +
                        "isBorrowed INTEGER NOT NULL DEFAULT 0)",
                "CREATE TABLE IF NOT EXISTS borrows (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "studentId TEXT NOT NULL, " +
                        "bookTitle TEXT NOT NULL, " +
                        "startDate TEXT NOT NULL, " +
                        "endDate TEXT NOT NULL, " +
                        "receiveDate TEXT, " +
                        "returnDate TEXT, " +
                        "isReceived INTEGER NOT NULL DEFAULT 0)",
                "CREATE TABLE IF NOT EXISTS pending_borrows (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "studentId TEXT NOT NULL, " +
                        "bookTitle TEXT NOT NULL, " +
                        "startDate TEXT NOT NULL, " +
                        "endDate TEXT NOT NULL)",
                "CREATE TABLE IF NOT EXISTS employees (" +
                        "employeeId TEXT PRIMARY KEY, " +
                        "name TEXT NOT NULL, " +
                        "username TEXT NOT NULL UNIQUE, " +
                        "password TEXT NOT NULL, " +
                        "active INTEGER NOT NULL DEFAULT 1, " +
                        "booksAdded INTEGER NOT NULL DEFAULT 0, " +
                        "booksBorrowed INTEGER NOT NULL DEFAULT 0, " +
                        "booksReceived INTEGER NOT NULL DEFAULT 0)"
        };

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            for (String sql : createStatements) {
                stmt.execute(sql);
            }
        } catch (SQLException e) {
            System.out.println("Error initializing database: " + e.getMessage());
        }
    }

    /**
     * One-time import of the old text files (students.txt, books.txt, ...)
     * into the SQLite database. Runs only when the target table is still empty.
     */
    public static void migrateFromTextFiles() {
        migrateStudents();
        migrateBooks();
        migrateEmployees();
        migrateBorrows();
        migratePendingBorrows();
    }

    private static boolean isTableEmpty(String table) {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rs.next();
            return rs.getInt(1) == 0;
        } catch (SQLException e) {
            return true;
        }
    }

    private static void migrateStudents() {
        if (!isTableEmpty("students")) return;
        File f = new File("students.txt");
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f));
             Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT OR IGNORE INTO students(studentId, name, username, password, active) VALUES (?,?,?,?,?)")) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                try {
                    Student s = Student.fromFileString(line);
                    ps.setString(1, s.getStudentId());
                    ps.setString(2, s.getName());
                    ps.setString(3, s.getUsername());
                    ps.setString(4, s.getPassword());
                    ps.setInt(5, s.isActive() ? 1 : 0);
                    ps.executeUpdate();
                } catch (Exception ignored) {
                    // skip malformed line
                }
            }
        } catch (Exception e) {
            System.out.println("Error migrating students: " + e.getMessage());
        }
    }

    private static void migrateBooks() {
        if (!isTableEmpty("books")) return;
        File f = new File("books.txt");
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f));
             Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT OR IGNORE INTO books(title, author, year, isBorrowed) VALUES (?,?,?,?)")) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                try {
                    String[] parts = line.split(",");
                    ps.setString(1, parts[0]);
                    ps.setString(2, parts[1]);
                    ps.setInt(3, Integer.parseInt(parts[2]));
                    ps.setInt(4, Boolean.parseBoolean(parts[3]) ? 1 : 0);
                    ps.executeUpdate();
                } catch (Exception ignored) {
                    // skip malformed line
                }
            }
        } catch (Exception e) {
            System.out.println("Error migrating books: " + e.getMessage());
        }
    }

    private static void migrateEmployees() {
        if (!isTableEmpty("employees")) return;
        File f = new File("employees.txt");
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f));
             Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT OR IGNORE INTO employees(employeeId, name, username, password, active, booksAdded, booksBorrowed, booksReceived) VALUES (?,?,?,?,?,?,?,?)")) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                try {
                    Employee emp = Employee.fromFileString(line);
                    ps.setString(1, emp.getEmployeeId());
                    ps.setString(2, emp.getName());
                    ps.setString(3, emp.getUsername());
                    ps.setString(4, emp.getPassword());
                    ps.setInt(5, emp.isActive() ? 1 : 0);
                    ps.setInt(6, emp.getBooksAdded());
                    ps.setInt(7, emp.getBooksBorrowed());
                    ps.setInt(8, emp.getBooksReceived());
                    ps.executeUpdate();
                } catch (Exception ignored) {
                    // skip malformed line
                }
            }
        } catch (Exception e) {
            System.out.println("Error migrating employees: " + e.getMessage());
        }
    }

    private static void migrateBorrows() {
        if (!isTableEmpty("borrows")) return;
        File f = new File("borrows.txt");
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f));
             Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO borrows(studentId, bookTitle, startDate, endDate, receiveDate, returnDate, isReceived) VALUES (?,?,?,?,?,?,?)")) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                try {
                    Borrow b = Borrow.fromFileString(line);
                    ps.setString(1, b.getStudentId());
                    ps.setString(2, b.getBookTitle());
                    ps.setString(3, b.getStartDate());
                    ps.setString(4, b.getEndDate());
                    ps.setString(5, b.getReceiveDate());
                    ps.setString(6, b.getReturnDate());
                    ps.setInt(7, b.isReceived() ? 1 : 0);
                    ps.executeUpdate();
                } catch (Exception ignored) {
                    // skip malformed line
                }
            }
        } catch (Exception e) {
            System.out.println("Error migrating borrows: " + e.getMessage());
        }
    }

    private static void migratePendingBorrows() {
        if (!isTableEmpty("pending_borrows")) return;
        File f = new File("pending_borrows.txt");
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f));
             Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO pending_borrows(studentId, bookTitle, startDate, endDate) VALUES (?,?,?,?)")) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                try {
                    Borrow b = Borrow.fromFileString(line);
                    ps.setString(1, b.getStudentId());
                    ps.setString(2, b.getBookTitle());
                    ps.setString(3, b.getStartDate());
                    ps.setString(4, b.getEndDate());
                    ps.executeUpdate();
                } catch (Exception ignored) {
                    // skip malformed line
                }
            }
        } catch (Exception e) {
            System.out.println("Error migrating pending borrows: " + e.getMessage());
        }
    }
}
