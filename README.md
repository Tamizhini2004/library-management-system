# 📚 Librex— Library Management System

A full-stack Library Management System built with **Java Servlet + JDBC + MySQL** backend and **HTML5/CSS3/JavaScript** frontend.

---

## 🗂 Project Structure

```
library/
├── index.html              ← Main frontend (Login + App UI)
├── style.css               ← All styles
├── app.js                  ← Frontend logic (AJAX calls)
│
├── database/
│   └── schema.sql          ← MySQL schema + sample data
│
└── backend/
    ├── WebContent/
    │   └── WEB-INF/
    │       └── web.xml     ← Deployment descriptor
    └── src/com/library/
        ├── util/
        │   └── DBConnection.java
        ├── model/
        │   ├── Book.java
        │   ├── Member.java
        │   └── Transaction.java
        ├── dao/
        │   ├── BookDAO.java
        │   └── MemberDAO.java   (+ TransactionDAO inside)
        ├── servlet/
        │   ├── BookServlet.java
        │   └── LoginServlet.java  (+ BorrowServlet, ReturnServlet inside)
        └── filter/
            └── AuthFilter.java    (+ CORSFilter inside)
```

---

## ⚙️ Setup Instructions

### 1. MySQL Setup
```sql
-- Run the schema file
mysql -u root -p < database/schema.sql
```

### 2. Update DB Credentials
Edit `backend/src/com/library/util/DBConnection.java`:
```java
private static final String URL      = "jdbc:mysql://localhost:3306/library_db";
private static final String USER     = "root";
private static final String PASSWORD = "your_password";  // ← change this
```

### 3. Required JARs (add to WEB-INF/lib)
- `mysql-connector-j-8.x.x.jar`  (MySQL JDBC Driver)
- Jakarta Servlet API (provided by Tomcat)

### 4. Deploy on Apache Tomcat
1. Open your IDE (Eclipse / IntelliJ)
2. Create a **Dynamic Web Project** named `library`
3. Copy `src/` files to project `src/`
4. Copy `WebContent/` to project `WebContent/`
5. Copy `index.html`, `style.css`, `app.js` to `WebContent/`
6. Add `mysql-connector-j.jar` to `WebContent/WEB-INF/lib/`
7. Run on Tomcat → access at `http://localhost:8080/library/`

---

## 🔐 Default Login
| Username | Password  |
|----------|-----------|
| admin    | admin123  |

---

## 🌐 API Endpoints

| Method | Endpoint          | Description           |
|--------|-------------------|-----------------------|
| POST   | /api/login        | Authenticate user     |
| GET    | /api/books        | List all books        |
| GET    | /api/books?q=term | Search books          |
| POST   | /api/books        | Add new book          |
| DELETE | /api/books/{isbn} | Delete book           |
| POST   | /api/borrow       | Issue book to member  |
| POST   | /api/return       | Return a book         |

---

## 💡 Fine Calculation
- **Rate:** ₹2 per day overdue
- MySQL EVENT auto-marks overdue transactions daily
- Fine = max(0, (today − due_date) × ₹2)

---

## 🛠 Tech Stack
| Layer     | Technology                    |
|-----------|-------------------------------|
| Frontend  | HTML5, CSS3, JavaScript (ES6) |
| Backend   | Java 11+, Jakarta Servlet 5   |
| Database  | MySQL 8.x                     |
| Connector | JDBC (mysql-connector-j)      |
| Server    | Apache Tomcat 10.x            |
