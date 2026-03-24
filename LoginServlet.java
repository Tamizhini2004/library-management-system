package com.library.servlet;

import com.library.util.DBConnection;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.*;
import java.sql.*;

/**
 * LoginServlet — handles user authentication
 * POST /api/login  → { username, password }
 * POST /api/logout
 * GET  /api/session
 */
@WebServlet("/api/login")
public class LoginServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        res.setContentType("application/json");
        PrintWriter out = res.getWriter();

        String username = req.getParameter("username");
        String password = req.getParameter("password");

        if (username == null || password == null) {
            // Try JSON body
            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = req.getReader()) {
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
            }
            username = extractJson(body.toString(), "username");
            password = extractJson(body.toString(), "password");
        }

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                 "SELECT * FROM users WHERE username=? AND password=SHA2(?,256)")) {
            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    HttpSession session = req.getSession(true);
                    session.setAttribute("loggedIn", true);
                    session.setAttribute("username", username);
                    out.print("{\"success\":true,\"username\":\"" + username + "\"}");
                } else {
                    res.setStatus(401);
                    out.print("{\"success\":false,\"message\":\"Invalid credentials\"}");
                }
            }
        } catch (Exception e) {
            res.setStatus(500);
            out.print("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    private String extractJson(String json, String key) {
        String search = "\"" + key + "\":\"";
        int start = json.indexOf(search);
        if (start < 0) return "";
        start += search.length();
        int end = json.indexOf("\"", start);
        return end > start ? json.substring(start, end) : "";
    }
}


// ── BorrowServlet ────────────────────────────────────────────────────────────
@WebServlet("/api/borrow")
class BorrowServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        res.setContentType("application/json");
        PrintWriter out = res.getWriter();

        try {
            String memberId = req.getParameter("memberId");
            String isbn     = req.getParameter("isbn");
            String dueDate  = req.getParameter("dueDate");

            // Validate member status
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                     "SELECT status FROM members WHERE member_id=?")) {
                ps.setString(1, memberId);
                ResultSet rs = ps.executeQuery();
                if (!rs.next()) { res.setStatus(404); out.print("{\"error\":\"Member not found\"}"); return; }
                if ("Suspended".equals(rs.getString("status"))) {
                    res.setStatus(403); out.print("{\"error\":\"Member is suspended\"}"); return;
                }
            }

            // Issue book via DAO (handles atomic decrement + insert)
            com.library.dao.MemberDAO memberDAO = new com.library.dao.MemberDAO();
            // TransactionDAO is package-private; adjust access as needed
            String sql =
                "INSERT INTO transactions (member_id, isbn, issue_date, due_date, status) " +
                "SELECT ?, ?, CURDATE(), ?, 'Active' FROM books " +
                "WHERE isbn=? AND available_copies > 0";

            try (Connection con = DBConnection.getConnection()) {
                con.setAutoCommit(false);
                try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, memberId); ps.setString(2, isbn);
                    ps.setString(3, dueDate);  ps.setString(4, isbn);
                    int rows = ps.executeUpdate();
                    if (rows == 0) { con.rollback(); res.setStatus(400); out.print("{\"error\":\"No copies available\"}"); return; }

                    // Decrement available copies
                    try (PreparedStatement upd = con.prepareStatement(
                         "UPDATE books SET available_copies=available_copies-1 WHERE isbn=?")) {
                        upd.setString(1, isbn); upd.executeUpdate();
                    }

                    ResultSet keys = ps.getGeneratedKeys();
                    int txnId = keys.next() ? keys.getInt(1) : -1;
                    con.commit();
                    out.print("{\"success\":true,\"txnId\":\"TXN" + String.format("%04d", txnId) + "\"}");
                } catch (Exception e) { con.rollback(); throw e; }
            }
        } catch (Exception e) {
            res.setStatus(500);
            out.print("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
}


// ── ReturnServlet ────────────────────────────────────────────────────────────
@WebServlet("/api/return")
class ReturnServlet extends HttpServlet {

    private static final double FINE_PER_DAY = 2.0;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        res.setContentType("application/json");
        PrintWriter out = res.getWriter();

        String txnIdStr = req.getParameter("txnId");
        if (txnIdStr == null) { res.setStatus(400); out.print("{\"error\":\"txnId required\"}"); return; }

        // Remove "TXN" prefix if present
        int txnId = Integer.parseInt(txnIdStr.replaceAll("[^0-9]", ""));

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);

            // Fetch transaction
            String isbn; String dueDate; String status;
            try (PreparedStatement ps = con.prepareStatement(
                 "SELECT isbn, due_date, status FROM transactions WHERE txn_id=?")) {
                ps.setInt(1, txnId);
                ResultSet rs = ps.executeQuery();
                if (!rs.next()) { con.rollback(); res.setStatus(404); out.print("{\"error\":\"Transaction not found\"}"); return; }
                isbn = rs.getString("isbn"); dueDate = rs.getString("due_date"); status = rs.getString("status");
            }

            if ("Returned".equals(status)) { out.print("{\"error\":\"Already returned\"}"); return; }

            // Calculate fine
            long daysOverdue = java.time.temporal.ChronoUnit.DAYS.between(
                java.time.LocalDate.parse(dueDate), java.time.LocalDate.now());
            double fine = Math.max(0, daysOverdue * FINE_PER_DAY);

            // Update transaction
            try (PreparedStatement ps = con.prepareStatement(
                 "UPDATE transactions SET return_date=CURDATE(), status='Returned', fine=? WHERE txn_id=?")) {
                ps.setDouble(1, fine); ps.setInt(2, txnId); ps.executeUpdate();
            }

            // Return book copy
            try (PreparedStatement ps = con.prepareStatement(
                 "UPDATE books SET available_copies=available_copies+1 WHERE isbn=?")) {
                ps.setString(1, isbn); ps.executeUpdate();
            }

            con.commit();
            out.print("{\"success\":true,\"fine\":" + fine + ",\"daysOverdue\":" + Math.max(0, daysOverdue) + "}");
        } catch (Exception e) {
            res.setStatus(500);
            out.print("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
}
