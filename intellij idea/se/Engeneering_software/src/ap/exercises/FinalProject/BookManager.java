package ap.exercises.FinalProject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class BookManager {

    public boolean  addBook(Book book) {
        String sql = "INSERT INTO books(title, author, year, isBorrowed) VALUES (?,?,?,?)";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, book.getTitle());
            ps.setString(2, book.getAuthor());
            ps.setInt(3, book.getYear());
            ps.setInt(4, book.isBorrowed() ? 1 : 0);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("This book already exists in the library.");
            return false;
        }
    }

    public List<Book> getBooks() {
        List<Book> books = new ArrayList<>();
        String sql = "SELECT title, author, year, isBorrowed FROM books ORDER BY rowid";
        try (Connection conn = DB.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                books.add(rsToBook(rs));
            }
        } catch (SQLException e) {
            System.out.println("Error loading books: " + e.getMessage());
        }
        return books;
    }

    public boolean bookExists(String title) {
        String sql = "SELECT COUNT(*) FROM books WHERE title = ? COLLATE NOCASE";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            System.out.println("Error searching for book: " + e.getMessage());
            return false;
        }
    }

    public void searchBooks(String title, String author, Integer year) {
        StringBuilder sql = new StringBuilder(
                "SELECT title, author, year, isBorrowed FROM books WHERE 1=1");
        List<String> params = new ArrayList<>();

        if (title != null && !title.isEmpty()) {
            sql.append(" AND title = ? COLLATE NOCASE");
            params.add(title);
        }
        if (author != null && !author.isEmpty()) {
            sql.append(" AND author = ? COLLATE NOCASE");
            params.add(author);
        }
        if (year != null) {
            sql.append(" AND year = ?");
            params.add(String.valueOf(year));
        }

        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                boolean found = false;
                while (rs.next()) {
                    System.out.println(rsToBook(rs));
                    found = true;
                }
                if (!found) {
                    System.out.println("No matching books found.");
                }
            }
        } catch (SQLException e) {
            System.out.println("Error searching books: " + e.getMessage());
        }
    }

    public void editBook(String oldTitle, String newTitle, String newAuthor, Integer newYear) {
        String selectSql = "SELECT title, author, year FROM books WHERE title = ? COLLATE NOCASE";
        try (Connection conn = DB.getConnection();
             PreparedStatement selectPs = conn.prepareStatement(selectSql)) {
            selectPs.setString(1, oldTitle);
            String currentTitle;
            String currentAuthor;
            int currentYear;
            try (ResultSet rs = selectPs.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("Book not found.");
                    return;
                }
                currentTitle = rs.getString("title");
                currentAuthor = rs.getString("author");
                currentYear = rs.getInt("year");
            }

            String finalTitle = (newTitle != null && !newTitle.isEmpty()) ? newTitle : currentTitle;
            String finalAuthor = (newAuthor != null && !newAuthor.isEmpty()) ? newAuthor : currentAuthor;
            int finalYear = (newYear != null) ? newYear : currentYear;

            String updateSql = "UPDATE books SET title = ?, author = ?, year = ? WHERE title = ? COLLATE NOCASE";
            try (PreparedStatement updatePs = conn.prepareStatement(updateSql)) {
                updatePs.setString(1, finalTitle);
                updatePs.setString(2, finalAuthor);
                updatePs.setInt(3, finalYear);
                updatePs.setString(4, currentTitle);
                updatePs.executeUpdate();
            }
            System.out.println("Book information changed successfully.");
        } catch (SQLException e) {
            System.out.println("Error editing book: " + e.getMessage());
        }
    }

    public void markAsBorrowed(String title) {
        String sql = "UPDATE books SET isBorrowed = 1 WHERE title = ? COLLATE NOCASE AND isBorrowed = 0";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Error updating book status: " + e.getMessage());
        }
    }

    public void markAsReturned(String title) {
        String sql = "UPDATE books SET isBorrowed = 0 WHERE title = ? COLLATE NOCASE AND isBorrowed = 1";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Error updating book status: " + e.getMessage());
        }
    }

    public void displayAvailableBooks() {
        String sql = "SELECT title, author, year, isBorrowed FROM books WHERE isBorrowed = 0 ORDER BY rowid";
        try (Connection conn = DB.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            boolean found = false;
            while (rs.next()) {
                System.out.println(rsToBook(rs));
                found = true;
            }
            if (!found) {
                System.out.println("Not available book.");
            }
        } catch (SQLException e) {
            System.out.println("Error displaying books: " + e.getMessage());
        }
    }

    public void searchBooksForGuest(String title) {
        String sql = "SELECT title, author, year FROM books WHERE title = ? COLLATE NOCASE";
        try (Connection conn = DB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title);
            try (ResultSet rs = ps.executeQuery()) {
                boolean found = false;
                while (rs.next()) {
                    System.out.println("Title: " + rs.getString("title") +
                            ", Author: " + rs.getString("author") +
                            ", Year: " + rs.getInt("year"));
                    found = true;
                }
                if (!found) {
                    System.out.println("No matching books found.");
                }
            }
        } catch (SQLException e) {
            System.out.println("Error searching books: " + e.getMessage());
        }
    }

    private Book rsToBook(ResultSet rs) throws SQLException {
        Book b = new Book(rs.getString("title"), rs.getString("author"), rs.getInt("year"));
        b.setBorrowed(rs.getInt("isBorrowed") == 1);
        return b;
    }
}
