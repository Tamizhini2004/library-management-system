package com.library.model;

public class Transaction {
    private int    txnId;
    private String memberId;
    private String isbn;
    private String issueDate;
    private String dueDate;
    private String returnDate;
    private String status;    // Active | Returned | Overdue
    private double fine;

    public Transaction() {}

    public int    getTxnId()              { return txnId; }
    public void   setTxnId(int id)        { this.txnId = id; }
    public String getMemberId()           { return memberId; }
    public void   setMemberId(String id)  { this.memberId = id; }
    public String getIsbn()               { return isbn; }
    public void   setIsbn(String isbn)    { this.isbn = isbn; }
    public String getIssueDate()          { return issueDate; }
    public void   setIssueDate(String d)  { this.issueDate = d; }
    public String getDueDate()            { return dueDate; }
    public void   setDueDate(String d)    { this.dueDate = d; }
    public String getReturnDate()         { return returnDate; }
    public void   setReturnDate(String d) { this.returnDate = d; }
    public String getStatus()             { return status; }
    public void   setStatus(String s)     { this.status = s; }
    public double getFine()               { return fine; }
    public void   setFine(double f)       { this.fine = f; }
}
