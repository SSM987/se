package ap.exercises.FinalProject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class StudentManager  {

    public void registerStudent(String name, String studentId, String username, String password) {
        if (studentIdExists(studentId)) {
            System.out.println("Student ID already exists. Please use a different ID.");
            return;
        }
        if (isUsernameTaken(username)) {
            System.out.println("This username already exists. Please choose a different username.");
            return;
        }
        String sql = "INSERT INTO students(studentId, name, username, password, active) VALUES (?,?,?,?,1)";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ps.setString(2, name);
            ps.setString(3, username);
            ps.setString(4, password);
            ps.executeUpdate();
            System.out.println("Student registration completed successfully.");
        } catch (SQLException e) {
            System.out.println("Error registering student: " + e.getMessage());
        }
    }

    public Student authenticateStudent(String username, String password) {
        String sql = "SELECT studentId, name, username, password, active FROM students " +
                "WHERE username = ? AND password = ? AND active = 1";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rsToStudent(rs);
                }
            }
        } catch (SQLException e) {
            System.out.println("Error authenticating student: " + e.getMessage());
        }
        return null;
    }

    public void displayStudents() {
        System.out.println("\n--- List of Registered Students ---");
        try (Connection conn = DB.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT studentId, name, username, password, active FROM students")) {
            boolean found = false;
            while (rs.next()) {
                System.out.println(rsToStudent(rs));
                found = true;
            }
            if (!found) {
                System.out.println("No students have registered yet.");
            }
        } catch (SQLException e) {
            System.out.println("Error displaying students: " + e.getMessage());
        }
    }

    private boolean studentIdExists(String studentId) {
        return getStudentById(studentId) != null;
    }

    private boolean isUsernameTaken(String username) {
        String sql = "SELECT COUNT(*) FROM students WHERE username = ?";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            System.out.println("Error checking username: " + e.getMessage());
            return true;
        }
    }

    public int getStudentCount() {
        try (Connection conn = DB.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM students")) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            System.out.println("Error counting students: " + e.getMessage());
            return 0;
        }
    }

    public void updateStudentInformation(Student student, String newUsername, String newPassword) {
        String sql = "UPDATE students SET username = ?, password = ? WHERE studentId = ?";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newUsername);
            ps.setString(2, newPassword);
            ps.setString(3, student.getStudentId());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                System.out.println("Credentials updated successfully.");
            } else {
                System.out.println("Student not found for update.");
            }
        } catch (SQLException e) {
            System.out.println("Error updating student information: " + e.getMessage());
        }
    }

    public void setStudentActiveStatus(String studentId, boolean active) {
        String sql = "UPDATE students SET active = ? WHERE studentId = ?";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setString(2, studentId);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                System.out.println("Student " + studentId + " is now " + (active ? "active" : "inactive"));
            } else {
                System.out.println("Student with ID " + studentId + " not found.");
            }
        } catch (SQLException e) {
            System.out.println("Error changing student status: " + e.getMessage());
        }
    }

    public Student getStudentById(String studentId) {
        String sql = "SELECT studentId, name, username, password, active FROM students WHERE studentId = ?";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rsToStudent(rs);
                }
            }
        } catch (SQLException e) {
            System.out.println("Error loading student: " + e.getMessage());
        }
        return null;
    }

    public void displayAllStudentsWithStatus() {
        String sql = "SELECT name, studentId, active FROM students ORDER BY rowid";
        try (Connection conn = DB.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            boolean found = false;
            while (rs.next()) {
                System.out.println(rs.getString("name") + " | ID: " + rs.getString("studentId") +
                        " | Status: " + (rs.getInt("active") == 1 ? "Active" : "Inactive"));
                found = true;
            }
            if (!found) {
                System.out.println("No students have registered yet.");
            }
        } catch (SQLException e) {
            System.out.println("Error displaying students: " + e.getMessage());
        }
    }

    private Student rsToStudent(ResultSet rs) throws SQLException {
        Student s = new Student(rs.getString("name"), rs.getString("studentId"),
                rs.getString("username"), rs.getString("password"));
        s.setActive(rs.getInt("active") == 1);
        return s;
    }
}
