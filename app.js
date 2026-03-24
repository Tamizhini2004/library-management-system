// ============================================================
//  BIBLIOTHECA — Library Management System
//  Frontend Logic (connects to Java Servlet backend via AJAX)
// ============================================================

// ── BASE URL for Java Servlet backend ─────────────────────
const API = "/library/api";   // Change to your servlet context path

// ── SAMPLE DATA (used when backend is unavailable / demo) ──
let books = [
  { isbn:"978-0-13-110362-7", title:"The C Programming Language", author:"Kernighan & Ritchie", genre:"Technology", copies:3, available:2, year:1988 },
  { isbn:"978-0-14-028329-7", title:"Of Mice and Men", author:"John Steinbeck", genre:"Fiction", copies:4, available:3, year:1937 },
  { isbn:"978-0-06-112008-4", title:"To Kill a Mockingbird", author:"Harper Lee", genre:"Fiction", copies:5, available:4, year:1960 },
  { isbn:"978-0-7432-7356-5", title:"Sapiens", author:"Yuval Noah Harari", genre:"History", copies:3, available:1, year:2011 },
  { isbn:"978-0-14-303943-3", title:"Meditations", author:"Marcus Aurelius", genre:"Philosophy", copies:2, available:2, year:180 },
  { isbn:"978-0-316-76948-0", title:"The Catcher in the Rye", author:"J.D. Salinger", genre:"Fiction", copies:3, available:0, year:1951 },
  { isbn:"978-1-4920-7591-2", title:"Clean Code", author:"Robert C. Martin", genre:"Technology", copies:4, available:3, year:2008 },
  { isbn:"978-0-06-093546-9", title:"A Brief History of Time", author:"Stephen Hawking", genre:"Science", copies:2, available:2, year:1988 },
];

let members = [
  { id:"MEM001", name:"Arjun Sharma", email:"arjun@email.com", phone:"9876543210", joined:"2024-01-15", status:"Active" },
  { id:"MEM002", name:"Priya Nair", email:"priya@email.com", phone:"9876543211", joined:"2024-02-20", status:"Active" },
  { id:"MEM003", name:"Karthik Raj", email:"karthik@email.com", phone:"9876543212", joined:"2024-03-10", status:"Suspended" },
  { id:"MEM004", name:"Divya Menon", email:"divya@email.com", phone:"9876543213", joined:"2024-04-05", status:"Active" },
  { id:"MEM005", name:"Siddharth Kumar", email:"siddharth@email.com", phone:"9876543214", joined:"2024-05-22", status:"Active" },
];

let borrowals = [
  { txnId:"TXN0001", memberId:"MEM001", memberName:"Arjun Sharma", isbn:"978-0-13-110362-7", bookTitle:"The C Programming Language", issueDate:"2025-03-01", dueDate:"2025-03-15", status:"Overdue" },
  { txnId:"TXN0002", memberId:"MEM002", memberName:"Priya Nair", isbn:"978-0-14-028329-7", bookTitle:"Of Mice and Men", issueDate:"2025-03-10", dueDate:"2025-03-24", status:"Active" },
  { txnId:"TXN0003", memberId:"MEM004", memberName:"Divya Menon", isbn:"978-0-7432-7356-5", bookTitle:"Sapiens", issueDate:"2025-03-12", dueDate:"2025-03-26", status:"Active" },
  { txnId:"TXN0004", memberId:"MEM001", memberName:"Arjun Sharma", isbn:"978-0-316-76948-0", bookTitle:"The Catcher in the Rye", issueDate:"2025-02-20", dueDate:"2025-03-05", status:"Overdue" },
];

const FINE_PER_DAY = 2;  // ₹2 per day overdue

// ── AUTH ────────────────────────────────────────────────────
function handleLogin() {
  const user = document.getElementById("loginUsername").value.trim();
  const pass = document.getElementById("loginPassword").value.trim();

  // Demo login – replace with AJAX call to LoginServlet
  if (user === "admin" && pass === "admin123") {
    document.getElementById("loginPage").classList.remove("active");
    document.getElementById("mainApp").classList.add("active");
    loadDashboard();
  } else {
    document.getElementById("loginError").classList.remove("hidden");
  }
}

function handleLogout() {
  document.getElementById("mainApp").classList.remove("active");
  document.getElementById("loginPage").classList.add("active");
  document.getElementById("loginUsername").value = "";
  document.getElementById("loginPassword").value = "";
  document.getElementById("loginError").classList.add("hidden");
}

document.addEventListener("keydown", e => {
  if (e.key === "Enter" && document.getElementById("loginPage").classList.contains("active")) handleLogin();
});

// ── TAB NAVIGATION ──────────────────────────────────────────
function switchTab(tabName, el) {
  document.querySelectorAll(".tab-content").forEach(t => t.classList.remove("active"));
  document.querySelectorAll(".nav-item").forEach(n => n.classList.remove("active"));
  document.getElementById("tab-" + tabName).classList.add("active");
  el.classList.add("active");

  if (tabName === "books") renderBooks();
  if (tabName === "members") renderMembers();
  if (tabName === "borrow") renderBorrowals();
  if (tabName === "fines") renderFines();
}

// ── DASHBOARD ───────────────────────────────────────────────
function loadDashboard() {
  // Stats
  document.getElementById("statBooks").textContent = books.length;
  document.getElementById("statMembers").textContent = members.length;
  const active = borrowals.filter(b => b.status !== "Returned").length;
  document.getElementById("statBorrowed").textContent = active;

  // Recent books
  const rb = document.getElementById("recentBooks");
  rb.innerHTML = books.slice(0,5).map(b => `
    <div class="recent-item">
      <div><div class="recent-item-title">${b.title}</div><div class="recent-item-meta">${b.author}</div></div>
      <div class="recent-item-meta">${b.year}</div>
    </div>`).join("");

  // Recent borrowals
  const rbo = document.getElementById("recentBorrow");
  rbo.innerHTML = borrowals.slice(0,5).map(b => `
    <div class="recent-item">
      <div><div class="recent-item-title">${b.bookTitle}</div><div class="recent-item-meta">${b.memberName}</div></div>
      <span class="badge ${b.status==='Overdue'?'badge-red':b.status==='Active'?'badge-yellow':'badge-green'}">${b.status}</span>
    </div>`).join("");
}

// ── BOOKS ───────────────────────────────────────────────────
function renderBooks(data) {
  const list = data || books;
  const tbody = document.getElementById("booksBody");
  tbody.innerHTML = list.map(b => `
    <tr>
      <td><code style="font-size:.8rem;color:var(--text-muted)">${b.isbn}</code></td>
      <td><strong>${b.title}</strong></td>
      <td>${b.author}</td>
      <td><span class="badge badge-gray">${b.genre}</span></td>
      <td>${b.copies}</td>
      <td>
        <span class="badge ${b.available===0?'badge-red':b.available<=1?'badge-yellow':'badge-green'}">${b.available}</span>
      </td>
      <td>
        <button class="btn-edit" onclick="editBook('${b.isbn}')">Edit</button>
        <button class="btn-danger" onclick="deleteBook('${b.isbn}')">Delete</button>
      </td>
    </tr>`).join("");
}

function filterBooks() {
  const q = document.getElementById("bookSearch").value.toLowerCase();
  const filtered = books.filter(b =>
    b.title.toLowerCase().includes(q) ||
    b.author.toLowerCase().includes(q) ||
    b.isbn.includes(q)
  );
  renderBooks(filtered);
}

function addBook() {
  const isbn   = document.getElementById("bookIsbn").value.trim();
  const title  = document.getElementById("bookTitle").value.trim();
  const author = document.getElementById("bookAuthor").value.trim();
  const genre  = document.getElementById("bookGenre").value;
  const copies = parseInt(document.getElementById("bookCopies").value) || 1;
  const year   = parseInt(document.getElementById("bookYear").value) || new Date().getFullYear();

  if (!isbn || !title || !author) { showToast("Please fill all required fields", true); return; }
  if (books.find(b => b.isbn === isbn)) { showToast("ISBN already exists!", true); return; }

  books.push({ isbn, title, author, genre, copies, available: copies, year });
  closeModal("addBookModal");
  renderBooks();
  document.getElementById("statBooks").textContent = books.length;
  showToast(`"${title}" added successfully!`);

  // BACKEND CALL (uncomment when servlet is running):
  // fetch(`${API}/books`, { method: "POST", headers: {"Content-Type":"application/json"},
  //   body: JSON.stringify({ isbn, title, author, genre, copies, year }) })
  //   .then(r => r.json()).then(data => { if(data.success) { books.push({...data.book}); renderBooks(); }});
}

function deleteBook(isbn) {
  if (!confirm("Delete this book?")) return;
  books = books.filter(b => b.isbn !== isbn);
  renderBooks();
  showToast("Book deleted.");
  // fetch(`${API}/books/${isbn}`, { method: "DELETE" });
}

function editBook(isbn) {
  const b = books.find(x => x.isbn === isbn);
  if (!b) return;
  const newTitle = prompt("Edit title:", b.title);
  if (newTitle) { b.title = newTitle; renderBooks(); showToast("Book updated."); }
}

// ── MEMBERS ─────────────────────────────────────────────────
function renderMembers(data) {
  const list = data || members;
  document.getElementById("membersBody").innerHTML = list.map(m => `
    <tr>
      <td><code style="font-size:.8rem;color:var(--accent)">${m.id}</code></td>
      <td><strong>${m.name}</strong></td>
      <td>${m.email}</td>
      <td>${m.phone}</td>
      <td>${m.joined}</td>
      <td><span class="badge ${m.status==='Active'?'badge-green':'badge-red'}">${m.status}</span></td>
      <td>
        <button class="btn-edit" onclick="toggleMember('${m.id}')">Toggle Status</button>
        <button class="btn-danger" onclick="deleteMember('${m.id}')">Delete</button>
      </td>
    </tr>`).join("");
}

function filterMembers() {
  const q = document.getElementById("memberSearch").value.toLowerCase();
  renderMembers(members.filter(m =>
    m.name.toLowerCase().includes(q) || m.email.toLowerCase().includes(q) || m.id.toLowerCase().includes(q)
  ));
}

function addMember() {
  const name    = document.getElementById("memberName").value.trim();
  const email   = document.getElementById("memberEmail").value.trim();
  const phone   = document.getElementById("memberPhone").value.trim();
  const address = document.getElementById("memberAddress").value.trim();

  if (!name || !email) { showToast("Name and email are required", true); return; }

  const id = "MEM" + String(members.length + 1).padStart(3, "0");
  const joined = new Date().toISOString().split("T")[0];
  members.push({ id, name, email, phone, joined, status: "Active" });
  closeModal("addMemberModal");
  renderMembers();
  document.getElementById("statMembers").textContent = members.length;
  showToast(`Member ${name} added!`);
}

function toggleMember(id) {
  const m = members.find(x => x.id === id);
  if (m) { m.status = m.status === "Active" ? "Suspended" : "Active"; renderMembers(); showToast("Status updated."); }
}

function deleteMember(id) {
  if (!confirm("Remove this member?")) return;
  members = members.filter(m => m.id !== id);
  renderMembers();
  showToast("Member removed.");
}

// ── BORROW / RETURN ─────────────────────────────────────────
function renderBorrowals() {
  document.getElementById("borrowalsBody").innerHTML = borrowals.map(b => `
    <tr>
      <td><code style="font-size:.8rem;color:var(--accent)">${b.txnId}</code></td>
      <td>${b.memberName}</td>
      <td>${b.bookTitle}</td>
      <td>${b.issueDate}</td>
      <td>${b.dueDate}</td>
      <td><span class="badge ${b.status==='Overdue'?'badge-red':b.status==='Active'?'badge-yellow':'badge-green'}">${b.status}</span></td>
    </tr>`).join("");

  // Pre-fill due date (14 days from today)
  const due = new Date(); due.setDate(due.getDate() + 14);
  document.getElementById("borrowDueDate").value = due.toISOString().split("T")[0];
}

function issueBook() {
  const memberId = document.getElementById("borrowMemberId").value.trim();
  const isbn     = document.getElementById("borrowIsbn").value.trim();
  const dueDate  = document.getElementById("borrowDueDate").value;
  const msg      = document.getElementById("borrowMsg");

  if (!memberId || !isbn || !dueDate) { showMsg(msg, "Please fill all fields.", true); return; }

  const member = members.find(m => m.id === memberId);
  if (!member) { showMsg(msg, "Member ID not found.", true); return; }
  if (member.status === "Suspended") { showMsg(msg, "Member is suspended.", true); return; }

  const book = books.find(b => b.isbn === isbn);
  if (!book) { showMsg(msg, "Book ISBN not found.", true); return; }
  if (book.available < 1) { showMsg(msg, "No copies available.", true); return; }

  book.available--;
  const txnId = "TXN" + String(borrowals.length + 1).padStart(4, "0");
  const today = new Date().toISOString().split("T")[0];
  borrowals.unshift({ txnId, memberId, memberName: member.name, isbn, bookTitle: book.title, issueDate: today, dueDate, status: "Active" });

  showMsg(msg, `Book issued! Transaction ID: ${txnId}`, false);
  renderBorrowals();
  document.getElementById("borrowMemberId").value = "";
  document.getElementById("borrowIsbn").value = "";
}

function returnBook() {
  const txnId = document.getElementById("returnTxnId").value.trim();
  const msg   = document.getElementById("returnMsg");

  const txn = borrowals.find(b => b.txnId === txnId);
  if (!txn) { showMsg(msg, "Transaction not found.", true); return; }
  if (txn.status === "Returned") { showMsg(msg, "Already returned.", true); return; }

  txn.status = "Returned";
  const book = books.find(b => b.isbn === txn.isbn);
  if (book) book.available++;

  const overdue = getDaysOverdue(txn.dueDate);
  const fine = overdue > 0 ? overdue * FINE_PER_DAY : 0;
  showMsg(msg, `Returned! ${fine > 0 ? `Fine: ₹${fine} (${overdue} days overdue).` : "No fine."}`, false);
  renderBorrowals();
  document.getElementById("returnTxnId").value = "";
}

// ── FINES ───────────────────────────────────────────────────
function renderFines() {
  const overdue = borrowals.filter(b => b.status === "Overdue");
  document.getElementById("finesBody").innerHTML = overdue.map(b => {
    const days = getDaysOverdue(b.dueDate);
    const fine = days * FINE_PER_DAY;
    return `
    <tr>
      <td>${b.memberName}</td>
      <td>${b.bookTitle}</td>
      <td style="color:var(--danger)">${days} days</td>
      <td><strong style="color:var(--accent)">₹${fine}</strong></td>
      <td><span class="badge badge-red">Unpaid</span></td>
      <td><button class="btn-edit" onclick="collectFine('${b.txnId}')">Collect</button></td>
    </tr>`;
  }).join("") || `<tr><td colspan="6" style="text-align:center;color:var(--text-muted);padding:2rem">No overdue fines</td></tr>`;
}

function calculateFine() {
  const txnId = document.getElementById("fineTxnId").value.trim();
  const result = document.getElementById("fineResult");
  if (!txnId) { return; }

  const txn = borrowals.find(b => b.txnId === txnId);
  if (!txn) { result.classList.remove("hidden"); result.innerHTML = `<span style="color:var(--danger)">Transaction not found.</span>`; return; }

  const days = getDaysOverdue(txn.dueDate);
  const fine = Math.max(0, days * FINE_PER_DAY);
  result.classList.remove("hidden");
  result.innerHTML = `
    <div style="margin-bottom:.4rem;color:var(--text-muted);font-size:.85rem">Transaction: ${txn.txnId} — ${txn.bookTitle}</div>
    <div style="margin-bottom:.4rem;color:var(--text-muted);font-size:.85rem">Due: ${txn.dueDate} | Status: ${txn.status}</div>
    <div class="fine-amount">₹${fine}</div>
    <div style="color:var(--text-muted);font-size:.82rem;margin-top:.3rem">${days > 0 ? `${days} days overdue × ₹${FINE_PER_DAY}/day` : "No fine — returned on time"}</div>`;
}

function collectFine(txnId) {
  const txn = borrowals.find(b => b.txnId === txnId);
  if (txn) { txn.status = "Returned"; const book = books.find(b => b.isbn === txn.isbn); if(book) book.available++; renderFines(); showToast("Fine collected and book returned."); }
}

// ── MODAL ────────────────────────────────────────────────────
function openModal(id) { document.getElementById(id).classList.add("open"); }
function closeModal(id) { document.getElementById(id).classList.remove("open"); }
function closeModalOutside(e, id) { if (e.target === document.getElementById(id)) closeModal(id); }

// ── TOAST ────────────────────────────────────────────────────
function showToast(msg, isError = false) {
  const t = document.getElementById("toast");
  t.textContent = msg;
  t.style.borderColor = isError ? "var(--danger)" : "var(--accent2)";
  t.classList.remove("hidden");
  t.classList.add("show");
  setTimeout(() => { t.classList.remove("show"); t.classList.add("hidden"); }, 3000);
}

function showMsg(el, msg, isError) {
  el.textContent = msg;
  el.className = "msg-box " + (isError ? "msg-error" : "msg-success");
  el.classList.remove("hidden");
  setTimeout(() => el.classList.add("hidden"), 4000);
}

// ── HELPERS ──────────────────────────────────────────────────
function getDaysOverdue(dueDate) {
  const due = new Date(dueDate);
  const today = new Date();
  today.setHours(0,0,0,0);
  const diff = Math.floor((today - due) / (1000 * 60 * 60 * 24));
  return Math.max(0, diff);
}

// ── INIT ─────────────────────────────────────────────────────
document.addEventListener("DOMContentLoaded", () => {
  // Check session (replace with your servlet session check)
  // fetch(`${API}/session`).then(r => r.json()).then(d => { if (d.loggedIn) showApp(); });
});
