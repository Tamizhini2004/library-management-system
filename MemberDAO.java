package com.library.dao;

import com.library.model.Member;
import com.library.model.Transaction;
import com.library.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class MemberDAO {

    public List<Member> getAllMembers() throws SQLException {
        List<Member> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
                Statement st = con.createStatement();
                ResultSet rs = st.executeQuery("SELECT * FROM members ORDER BY name")) {
            while (rs.next())
                list.add(mapMember(rs));
        }
        return list;
    }

    public Member getMemberById(String id) throws SQLException {
        try (Connection con = DBConnection.getConnection();
                PreparedStatement ps = con.prepareStatement("SELECT * FROM members WHERE member_id=?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next())
                    return mapMember(rs);
            }
        }
        return null;
    }

    public boolean addMember(Member m) throws SQLException {
        // Auto-generate member_id as MEM + zero-padded count
        String newId = generateMemberId();
        m.setMemberId(newId);
        String sql = "INSERT INTO members (member_id,name,email,phone,address,joined_date,status) VALUES (?,?,?,?,?,CURDATE(),'Active')";
        try (Connection con = DBConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, m.getMemberId());
            ps.setString(2, m.getName());
            ps.setString(3, m.getEmail());
            ps.setString(4, m.getPhone());
            ps.setString(5, m.getAddress());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateStatus(String memberId, String status) throws SQLException {
        try (Connection con = DBConnection.getConnection();
                PreparedStatement ps = con.prepareStatement("UPDATE members SET status=? WHERE member_id=?")) {
            ps.setString(1, status);
            ps.setString(2, memberId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteMember(String id) throws SQLException {
        try (Connection con = DBConnection.getConnection();
                PreparedStatement ps = con.prepareStatement("DELETE FROM members WHERE member_id=?")) {
            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private String generateMemberId() throws SQLException {
        try (Connection con = DBConnection.getConnection();
                Statement st = con.createStatement();
                ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM members")) {
            if (rs.next())
                return String.format("MEM%03d", rs.getInt(1) + 1);
        }
        return "MEM001";
    }

    private Member mapMember(ResultSet rs) throws SQLException {
        return new Member(
                rs.getString("member_id"), rs.getString("name"), rs.getString("email"),
                rs.getString("phone"), rs.getString("address"),
                rs.getString("joined_date"), rs.getString("status"));
    }
}

// ── Transaction DAO ──────────────────────────────────────────────────────────
class TransactionDAO {

    private static final double FINE_PER_DAY = 2.0; // ₹2 per day

    public boolean issueBook(String memberId, String isbn, String dueDate) throws SQLException {
        Connection con = null;
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);

            // Decrement available copies atomically
            BookDAO bookDAO = new BookDAO();
            boolean decremented = bookDAO.decrementAvailable(isbn, con);
            if (!decremented) {
                con.rollback();
                return false;
            }

            // Insert transaction record
            String sql = "INSERT INTO transactions (member_id, isbn, issue_date, due_date, status) VALUES (?,?,CURDATE(),?,'Active')";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, memberId);
                ps.setString(2, isbn);
                ps.setString(3, dueDate);
                ps.executeUpdate();
            }

            con.commit();
            return true;
        } catch (SQLException e) {
            if (con != null)
                con.rollback();
            throw e;
        } finally {
            if (con != null) {
                con.setAutoCommit(true);
                con.close();
            }
        }
    }

    public double returnBook(int txnId) throws SQLException {
        Connection con = null;
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);

            // Fetch transaction
            Transaction txn = getTransactionById(txnId, con);
            if (txn == null || "Returned".equals(txn.getStatus())) {
                con.rollback();
                return -1;
            }

            // Calculate fine
            double fine = calculateFine(txn.getDueDate());
            txn.setFine(fine);

            // Update transaction
            String sql = "UPDATE transactions SET return_date=CURDATE(), status='Returned', fine=? WHERE txn_id=?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setDouble(1, fine);
                ps.setInt(2, txnId);
                ps.executeUpdate();
            }

            // Increment book copies
            new BookDAO().incrementAvailable(txn.getIsbn(), con);

            con.commit();
            return fine;
        } catch (SQLException e) {
            if (con != null)
                con.rollback();
            throw e;
        } finally {
            if (con != null) {
                con.setAutoCommit(true);
                con.close();
            }
        }
    }

    public List<Transaction> getAllActive() throws SQLException {
        List<Transaction> list = new ArrayList<>();
        String sql = "SELECT t.*, m.name, b.title FROM transactions t " +
                "JOIN members m ON t.member_id=m.member_id " +
                "JOIN books b ON t.isbn=b.isbn " +
                "WHERE t.status != 'Returned' ORDER BY t.due_date";
        try (Connection con = DBConnection.getConnection();
                Statement st = con.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Transaction txn = new Transaction();
                txn.setTxnId(rs.getInt("txn_id"));
                txn.setMemberId(rs.getString("member_id"));
                txn.setIsbn(rs.getString("isbn"));
                txn.setIssueDate(rs.getString("issue_date"));
                txn.setDueDate(rs.getString("due_date"));
                txn.setStatus(rs.getString("status"));
                list.add(txn);
            }
        }
        return list;
    }

    public double calculateFine(String dueDate) {
        LocalDate due = LocalDate.parse(dueDate);
        LocalDate today = LocalDate.now();
        long days = ChronoUnit.DAYS.between(due, today);
        return days > 0 ? days * FINE_PER_DAY : 0;
    }

    private Transaction getTransactionById(int id, Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM transactions WHERE txn_id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Transaction t = new Transaction();
                    t.setTxnId(rs.getInt("txn_id"));
                    t.setMemberId(rs.getString("member_id"));
                    t.setIsbn(rs.getString("isbn"));
                    t.setIssueDate(rs.getString("issue_date"));
                    t.setDueDate(rs.getString("due_date"));
                    t.setStatus(rs.getString("status"));
                    return t;
                }
            }
        }
        return null;
    }
}
