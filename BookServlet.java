package com.library.servlet;

import com.library.dao.BookDAO;
import com.library.model.Book;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.*;
import java.util.List;

/**
 * BookServlet — REST-style endpoint for book operations
 * Mapped to /api/books
 *
 * GET    /api/books          → list all books
 * GET    /api/books?q=term   → search books
 * POST   /api/books          → add new book (JSON body)
 * PUT    /api/books/{isbn}   → update book
 * DELETE /api/books/{isbn}   → delete book
 */
@WebServlet("/api/books/*")
public class BookServlet extends HttpServlet {

    private final BookDAO bookDAO = new BookDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        PrintWriter out = res.getWriter();

        try {
            String q = req.getParameter("q");
            List<Book> books = (q != null && !q.isEmpty())
                ? bookDAO.searchBooks(q)
                : bookDAO.getAllBooks();

            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < books.size(); i++) {
                json.append(books.get(i).toJson());
                if (i < books.size() - 1) json.append(",");
            }
            json.append("]");
            out.print(json);
        } catch (Exception e) {
            res.setStatus(500);
            out.print("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        PrintWriter out = res.getWriter();

        try {
            // Parse JSON body manually (or use Gson/Jackson library)
            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = req.getReader()) {
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
            }

            Book book = parseBookJson(body.toString());
            boolean success = bookDAO.addBook(book);
            if (success) {
                res.setStatus(201);
                out.print("{\"success\":true,\"book\":" + book.toJson() + "}");
            } else {
                res.setStatus(400);
                out.print("{\"success\":false,\"message\":\"Failed to add book\"}");
            }
        } catch (Exception e) {
            res.setStatus(500);
            out.print("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        res.setContentType("application/json");
        PrintWriter out = res.getWriter();

        String pathInfo = req.getPathInfo();
        if (pathInfo == null || pathInfo.length() < 2) {
            res.setStatus(400);
            out.print("{\"error\":\"ISBN required\"}");
            return;
        }

        String isbn = pathInfo.substring(1);
        try {
            boolean deleted = bookDAO.deleteBook(isbn);
            out.print("{\"success\":" + deleted + "}");
        } catch (Exception e) {
            res.setStatus(500);
            out.print("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    // Simple JSON parser — replace with Gson for production
    private Book parseBookJson(String json) {
        Book b = new Book();
        b.setIsbn(extract(json, "isbn"));
        b.setTitle(extract(json, "title"));
        b.setAuthor(extract(json, "author"));
        b.setGenre(extract(json, "genre"));
        b.setTotalCopies(Integer.parseInt(extractNum(json, "copies", "1")));
        b.setAvailableCopies(b.getTotalCopies());
        b.setPublishedYear(Integer.parseInt(extractNum(json, "year", "2024")));
        return b;
    }

    private String extract(String json, String key) {
        String search = "\"" + key + "\":\"";
        int start = json.indexOf(search);
        if (start < 0) return "";
        start += search.length();
        int end = json.indexOf("\"", start);
        return end > start ? json.substring(start, end) : "";
    }

    private String extractNum(String json, String key, String def) {
        String search = "\"" + key + "\":";
        int start = json.indexOf(search);
        if (start < 0) return def;
        start += search.length();
        int end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) end++;
        String val = json.substring(start, end).trim();
        return val.isEmpty() ? def : val;
    }
}
