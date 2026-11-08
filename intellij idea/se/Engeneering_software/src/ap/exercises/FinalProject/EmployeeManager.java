package ap.exercises.FinalProject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class  EmployeeManager {

    public void addEmployee(String name, String employeeId, String username, String password) {
        if (isUsernameTaken(username)) {
            System.out.println("This username already exists");
            return;
        }
        String sql = "INSERT INTO employees(employeeId, name, username, password, active, booksAdded, booksBorrowed, booksReceived) " +
                "VALUES (?,?,?,?,1,0,0,0)";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, employeeId);
            ps.setString(2, name);
            ps.setString(3, username);
            ps.setString(4, password);
            ps.executeUpdate();
            System.out.println("Employee registered successfully.");
        } catch (SQLException e) {
            System.out.println("Error adding employee: " + e.getMessage());
        }
    }

    public void changeEmployeePassword(Employee emp, String newPassword) {
        String sql = "UPDATE employees SET password = ? WHERE employeeId = ?";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPassword);
            ps.setString(2, emp.getEmployeeId());
            ps.executeUpdate();
            System.out.println("Password changed successfully.");
        } catch (SQLException e) {
            System.out.println("Error changing password: " + e.getMessage());
        }
    }

    public void increaseEmployeeBooksAdded(String employeeId) {
        increaseCounter(employeeId, "booksAdded");
    }

    public void increaseEmployeeBooksBorrowed(String employeeId) {
        increaseCounter(employeeId, "booksBorrowed");
    }

    public void increaseEmployeeBooksReceived(String employeeId) {
        increaseCounter(employeeId, "booksReceived");
    }

    private void increaseCounter(String employeeId, String column) {
        String sql = "UPDATE employees SET " + column + " = " + column + " + 1 WHERE employeeId = ?";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, employeeId);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Error updating employee performance: " + e.getMessage());
        }
    }

    public void displayEmployeePerformance() {
        String sql = "SELECT employeeId, name, booksAdded, booksBorrowed, booksReceived FROM employees ORDER BY rowid";
        try (Connection conn = DB.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (!rs.isBeforeFirst()) {
                System.out.println("No employees registered yet.");
                return;
            }
            System.out.println("\n=== Employee Performance Report ===");
            while (rs.next()) {
                System.out.println("Name: " + rs.getString("name") +
                        " | ID: " + rs.getString("employeeId") +
                        " | Books Added: " + rs.getInt("booksAdded") +
                        " | Books Borrowed: " + rs.getInt("booksBorrowed") +
                        " | Books Received: " + rs.getInt("booksReceived"));
            }
        } catch (SQLException e) {
            System.out.println("Error displaying employee performance: " + e.getMessage());
        }
    }

    public void displayEmployees() {
        String sql = "SELECT employeeId, name, username, password, active, booksAdded, booksBorrowed, booksReceived FROM employees ORDER BY rowid";
        try (Connection conn = DB.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (!rs.isBeforeFirst()) {
                System.out.println("No employees registered yet.");
                return;
            }
            while (rs.next()) {
                System.out.println(rsToEmployee(rs));
            }
        } catch (SQLException e) {
            System.out.println("Error displaying employees: " + e.getMessage());
        }
    }

    private boolean isUsernameTaken(String username) {
        String sql = "SELECT COUNT(*) FROM employees WHERE username = ?";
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

    public Employee authenticateEmployee(String username, String password) {
        String sql = "SELECT employeeId, name, username, password, active, booksAdded, booksBorrowed, booksReceived " +
                "FROM employees WHERE username = ? AND password = ?";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rsToEmployee(rs);
                }
            }
        } catch (SQLException e) {
            System.out.println("Error authenticating employee: " + e.getMessage());
        }
        return null;
    }

    private Employee rsToEmployee(ResultSet rs) throws SQLException {
        return Employee.fromDbValues(
                rs.getString("name"),
                rs.getString("employeeId"),
                rs.getString("username"),
                rs.getString("password"),
                rs.getInt("active") == 1,
                rs.getInt("booksAdded"),
                rs.getInt("booksBorrowed"),
                rs.getInt("booksReceived"));
    }
}
