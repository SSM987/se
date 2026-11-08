package ap.exercises.FinalProject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class  BorrowManager {
    private BookManager bookManager;

    public BorrowManager(BookManager bookManager) {
        this.bookManager = bookManager;
    }

    public boolean addBorrow(Borrow borrow) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        LocalDate startDate;
        try {
            startDate = LocalDate.parse(borrow.getStartDate(), formatter);
            LocalDate.parse(borrow.getEndDate(), formatter);
        } catch (Exception e) {
            System.out.println("Invalid date format. Please use YYYY-MM-DD.");
            return false;
        }

        // dates are stored as yyyy-MM-dd so text comparison works for overlap checking
        String overlapSql = "SELECT COUNT(*) FROM borrows WHERE bookTitle = ? COLLATE NOCASE " +
                "AND NOT (? < startDate OR ? > endDate)";
        if (countMatches(overlapSql, borrow.getBookTitle(), borrow.getEndDate(), borrow.getStartDate()) > 0) {
            System.out.println("This book is already borrowed in the selected time range.");
            return false;
        }
        String pendingOverlapSql = "SELECT COUNT(*) FROM pending_borrows WHERE bookTitle = ? COLLATE NOCASE " +
                "AND NOT (? < startDate OR ? > endDate)";
        if (countMatches(pendingOverlapSql, borrow.getBookTitle(), borrow.getEndDate(), borrow.getStartDate()) > 0) {
            System.out.println("There is already a pending request for this book in the selected time range.");
            return false;
        }

        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);

        boolean pending = startDate.isEqual(today) || startDate.isEqual(yesterday);
        String sql = pending
                ? "INSERT INTO pending_borrows(studentId, bookTitle, startDate, endDate) VALUES (?,?,?,?)"
                : "INSERT INTO borrows(studentId, bookTitle, startDate, endDate) VALUES (?,?,?,?)";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, borrow.getStudentId());
            ps.setString(2, borrow.getBookTitle());
            ps.setString(3, borrow.getStartDate());
            ps.setString(4, borrow.getEndDate());
            ps.executeUpdate();

            if (pending) {
                System.out.println("Borrow request submitted and pending approval. Please visit the library to collect your book.");
            } else {
                System.out.println("Borrow request saved successfully.");
            }
            return true;
        } catch (SQLException e) {
            System.out.println("Error saving borrow request: " + e.getMessage());
            return false;
        }
    }

    private int countMatches(String sql, String... params) {
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return 0;
        }
    }

    public void approveBorrowRequest(String studentId, String bookTitle) {
        String selectSql = "SELECT id, studentId, bookTitle, startDate, endDate FROM pending_borrows " +
                "WHERE studentId = ? AND bookTitle = ? COLLATE NOCASE LIMIT 1";
        try (Connection conn = DB.getConnection();
             PreparedStatement selectPs = conn.prepareStatement(selectSql)) {
            selectPs.setString(1, studentId);
            selectPs.setString(2, bookTitle);
            int pendingId;
            String pStudentId, pBookTitle, pStartDate, pEndDate;
            try (ResultSet rs = selectPs.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("No matching pending borrow request found.");
                    return;
                }
                pendingId = rs.getInt("id");
                pStudentId = rs.getString("studentId");
                pBookTitle = rs.getString("bookTitle");
                pStartDate = rs.getString("startDate");
                pEndDate = rs.getString("endDate");
            }

            String insertSql = "INSERT INTO borrows(studentId, bookTitle, startDate, endDate) VALUES (?,?,?,?)";
            try (PreparedStatement insertPs = conn.prepareStatement(insertSql)) {
                insertPs.setString(1, pStudentId);
                insertPs.setString(2, pBookTitle);
                insertPs.setString(3, pStartDate);
                insertPs.setString(4, pEndDate);
                insertPs.executeUpdate();
            }
            String deleteSql = "DELETE FROM pending_borrows WHERE id = ?";
            try (PreparedStatement deletePs = conn.prepareStatement(deleteSql)) {
                deletePs.setInt(1, pendingId);
                deletePs.executeUpdate();
            }
            System.out.println("Borrow request approved successfully.");
        } catch (SQLException e) {
            System.out.println("Error approving borrow request: " + e.getMessage());
        }
    }

    public void displayPendingBorrows() {
        String sql = "SELECT studentId, bookTitle, startDate, endDate FROM pending_borrows ORDER BY rowid";
        try (Connection conn = DB.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (!rs.isBeforeFirst()) {
                System.out.println("No pending borrow requests.");
                return;
            }
            System.out.println("\n--- Pending Borrow Requests ---");
            while (rs.next()) {
                Borrow borrow = new Borrow(rs.getString("studentId"), rs.getString("bookTitle"),
                        rs.getString("startDate"), rs.getString("endDate"));
                System.out.println(borrow);
            }
        } catch (SQLException e) {
            System.out.println("Error displaying pending borrows: " + e.getMessage());
        }
    }

    public List<Borrow> getBorrowHistoryByStudent(String studentId) {
        List<Borrow> studentBorrows = new ArrayList<>();
        String sql = "SELECT studentId, bookTitle, startDate, endDate, receiveDate, returnDate, isReceived " +
                "FROM borrows WHERE studentId = ? ORDER BY rowid";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    studentBorrows.add(rsToBorrow(rs));
                }
            }
        } catch (SQLException e) {
            System.out.println("Error loading borrow history: " + e.getMessage());
        }
        return studentBorrows;
    }

    private List<Borrow> getAllBorrows() {
        List<Borrow> allBorrows = new ArrayList<>();
        String sql = "SELECT studentId, bookTitle, startDate, endDate, receiveDate, returnDate, isReceived " +
                "FROM borrows ORDER BY rowid";
        try (Connection conn = DB.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                allBorrows.add(rsToBorrow(rs));
            }
        } catch (SQLException e) {
            System.out.println("Error loading borrows: " + e.getMessage());
        }
        return allBorrows;
    }

    public Map<String, Integer> getStudentBorrowStatistics(String studentId) {
        Map<String, Integer> stats = new HashMap<>();
        List<Borrow> studentBorrows = getBorrowHistoryByStudent(studentId);

        int totalBorrows = studentBorrows.size();
        int notReturnedCount = 0;
        int delayedReturnCount = 0;
        int notReceivedCount = 0;

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (Borrow borrow : studentBorrows) {
            if (borrow.getReturnDate() == null) {
                notReturnedCount++;
            }

            if (!borrow.isReceived()) {
                notReceivedCount++;
            }
            if (borrow.getReturnDate() != null && borrow.getReceiveDate() != null) {
                try {
                    LocalDate endDate = LocalDate.parse(borrow.getEndDate(), formatter);
                    LocalDate returnDate = LocalDate.parse(borrow.getReturnDate(), formatter);

                    if (returnDate.isAfter(endDate)) {
                        delayedReturnCount++;
                    }
                } catch (Exception e) {
                    System.out.println("Error calculating delay for: " + borrow.getBookTitle());
                }
            }
        }

        stats.put("totalBorrows", totalBorrows);
        stats.put("notReturned", notReturnedCount);
        stats.put("delayedReturns", delayedReturnCount);
        stats.put("notReceived", notReceivedCount);

        return stats;
    }

    public boolean hasUnreceivedBorrows() {
        return countMatches("SELECT COUNT(*) FROM borrows WHERE isReceived = 0") > 0;
    }

    public void returnBook(String studentId, String bookTitle, String returnDate) {
        String findSql = "SELECT id FROM borrows WHERE studentId = ? AND bookTitle = ? COLLATE NOCASE LIMIT 1";
        try (Connection conn = DB.getConnection();
             PreparedStatement findPs = conn.prepareStatement(findSql)) {
            findPs.setString(1, studentId);
            findPs.setString(2, bookTitle);
            int borrowId;
            try (ResultSet rs = findPs.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("No matching borrow found.");
                    return;
                }
                borrowId = rs.getInt("id");
            }
            String updateSql = "UPDATE borrows SET returnDate = ? WHERE id = ?";
            try (PreparedStatement updatePs = conn.prepareStatement(updateSql)) {
                updatePs.setString(1, returnDate);
                updatePs.setInt(2, borrowId);
                updatePs.executeUpdate();
            }
            bookManager.markAsReturned(bookTitle);
            System.out.println("Book returned successfully on " + returnDate);
        } catch (SQLException e) {
            System.out.println("Error returning book: " + e.getMessage());
        }
    }

    public void markBookAsReceived(String studentId, String bookTitle, String receiveDate) {
        String findSql = "SELECT id FROM borrows WHERE studentId = ? AND bookTitle = ? COLLATE NOCASE " +
                "AND isReceived = 0 LIMIT 1";
        try (Connection conn = DB.getConnection();
             PreparedStatement findPs = conn.prepareStatement(findSql)) {
            findPs.setString(1, studentId);
            findPs.setString(2, bookTitle);
            int borrowId;
            try (ResultSet rs = findPs.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("No matching borrow request found or book already received.");
                    return;
                }
                borrowId = rs.getInt("id");
            }
            String updateSql = "UPDATE borrows SET receiveDate = ?, isReceived = 1 WHERE id = ?";
            try (PreparedStatement updatePs = conn.prepareStatement(updateSql)) {
                updatePs.setString(1, receiveDate);
                updatePs.setInt(2, borrowId);
                updatePs.executeUpdate();
            }
            System.out.println("Book received successfully on " + receiveDate);
        } catch (SQLException e) {
            System.out.println("Error marking book as received: " + e.getMessage());
        }
    }

    public void displayUnreceivedBorrows() {
        System.out.println("\n--- Unreceived Borrows ---");
        String sql = "SELECT studentId, bookTitle, startDate, endDate, receiveDate, returnDate, isReceived " +
                "FROM borrows WHERE isReceived = 0 ORDER BY rowid";
        try (Connection conn = DB.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            boolean found = false;
            while (rs.next()) {
                System.out.println(rsToBorrow(rs));
                found = true;
            }
            if (!found) {
                System.out.println("No unreceived borrows.");
            }
        } catch (SQLException e) {
            System.out.println("Error displaying unreceived borrows: " + e.getMessage());
        }
    }

    public int getBorrowCount() {
        return countMatches("SELECT COUNT(*) FROM borrows");
    }

    public void displayRecentBorrows(int limit) {
        List<Borrow> borrows = getAllBorrows();
        if (borrows.isEmpty()) {
            System.out.println("No active borrows.");
            return;
        }
        System.out.println("\n--- Recent Borrows ---");
        int start = Math.max(0, borrows.size() - limit);
        for (int i = borrows.size() - 1; i >= start; i--) {
            System.out.println(borrows.get(i));
        }
    }

    public List<Map.Entry<String, Integer>> getTopStudentsWithMostDelays(int limit) {
        Map<String, Integer> studentDelays = new HashMap<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (Borrow borrow : getAllBorrows()) {
            if (borrow.getReturnDate() != null) {
                try {
                    LocalDate endDate = LocalDate.parse(borrow.getEndDate(), formatter);
                    LocalDate returnDate = LocalDate.parse(borrow.getReturnDate(), formatter);

                    if (returnDate.isAfter(endDate)) {
                        String studentId = borrow.getStudentId();
                        studentDelays.put(studentId, studentDelays.getOrDefault(studentId, 0) + 1);
                    }
                } catch (Exception e) {
                    System.out.println("Error calculating delay for student: " + borrow.getStudentId());
                }
            }
        }

        List<Map.Entry<String, Integer>> sortedDelays = new ArrayList<>(studentDelays.entrySet());
        sortedDelays.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        return sortedDelays.subList(0, Math.min(limit, sortedDelays.size()));
    }

    public Map<String, Object> getBorrowStatistics() {
        Map<String, Object> stats = new HashMap<>();

        List<Borrow> borrows = getAllBorrows();
        int pendingCount = countMatches("SELECT COUNT(*) FROM pending_borrows");

        int totalBorrowRequests = borrows.size() + pendingCount;
        int totalBorrowed = borrows.size();
        int totalReturned = 0;
        long totalBorrowDays = 0;
        int calculatedReturns = 0;

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (Borrow borrow : borrows) {
            if (borrow.getReturnDate() != null && borrow.getReceiveDate() != null) {
                try {
                    LocalDate receiveDate = LocalDate.parse(borrow.getReceiveDate(), formatter);
                    LocalDate returnDate = LocalDate.parse(borrow.getReturnDate(), formatter);

                    long borrowDays = ChronoUnit.DAYS.between(receiveDate, returnDate);
                    totalBorrowDays += borrowDays;
                    totalReturned++;
                    calculatedReturns++;
                } catch (Exception e) {
                    System.out.println("Error calculating borrow days for: " + borrow.getBookTitle());
                }
            } else if (borrow.getReceiveDate() != null && borrow.getReturnDate() == null) {
                try {
                    LocalDate receiveDate = LocalDate.parse(borrow.getReceiveDate(), formatter);
                    LocalDate today = LocalDate.now();

                    long borrowDays = ChronoUnit.DAYS.between(receiveDate, today);
                    totalBorrowDays += borrowDays;
                    calculatedReturns++;
                } catch (Exception e) {
                    System.out.println("Error calculating current borrow days for: " + borrow.getBookTitle());
                }
            }
        }

        double averageBorrowDays = calculatedReturns > 0 ? (double) totalBorrowDays / calculatedReturns : 0;

        stats.put("totalBorrowRequests", totalBorrowRequests);
        stats.put("totalBorrowed", totalBorrowed);
        stats.put("totalReturned", totalReturned);
        stats.put("averageBorrowDays", averageBorrowDays);
        stats.put("pendingRequests", pendingCount);

        return stats;
    }

    public boolean hasPendingBorrows() {
        return countMatches("SELECT COUNT(*) FROM pending_borrows") > 0;
    }

    private Borrow rsToBorrow(ResultSet rs) throws SQLException {
        Borrow borrow = new Borrow(rs.getString("studentId"), rs.getString("bookTitle"),
                rs.getString("startDate"), rs.getString("endDate"));
        String receiveDate = rs.getString("receiveDate");
        if (receiveDate != null) {
            borrow.setReceiveDate(receiveDate);
        }
        String returnDate = rs.getString("returnDate");
        if (returnDate != null) {
            borrow.setReturnDate(returnDate);
        }
        return borrow;
    }
}
