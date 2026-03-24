package com.library.model;

public class Member {
    private String memberId;
    private String name;
    private String email;
    private String phone;
    private String address;
    private String joinedDate;
    private String status;    // Active | Suspended

    public Member() {}

    public Member(String memberId, String name, String email,
                  String phone, String address, String joinedDate, String status) {
        this.memberId   = memberId;
        this.name       = name;
        this.email      = email;
        this.phone      = phone;
        this.address    = address;
        this.joinedDate = joinedDate;
        this.status     = status;
    }

    public String getMemberId()            { return memberId; }
    public void   setMemberId(String id)   { this.memberId = id; }
    public String getName()                { return name; }
    public void   setName(String name)     { this.name = name; }
    public String getEmail()               { return email; }
    public void   setEmail(String email)   { this.email = email; }
    public String getPhone()               { return phone; }
    public void   setPhone(String phone)   { this.phone = phone; }
    public String getAddress()             { return address; }
    public void   setAddress(String addr)  { this.address = addr; }
    public String getJoinedDate()          { return joinedDate; }
    public void   setJoinedDate(String d)  { this.joinedDate = d; }
    public String getStatus()              { return status; }
    public void   setStatus(String status) { this.status = status; }

    public String toJson() {
        return String.format(
            "{\"id\":\"%s\",\"name\":\"%s\",\"email\":\"%s\",\"phone\":\"%s\"," +
            "\"joined\":\"%s\",\"status\":\"%s\"}",
            memberId, name, email, phone, joinedDate, status
        );
    }
}
