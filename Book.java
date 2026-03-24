package com.library.model;

public class Book {
    private String isbn;
    private String title;
    private String author;
    private String genre;
    private int totalCopies;
    private int availableCopies;
    private int publishedYear;

    public Book() {}

    public Book(String isbn, String title, String author, String genre,
                int totalCopies, int availableCopies, int publishedYear) {
        this.isbn           = isbn;
        this.title          = title;
        this.author         = author;
        this.genre          = genre;
        this.totalCopies    = totalCopies;
        this.availableCopies = availableCopies;
        this.publishedYear  = publishedYear;
    }

    // Getters & Setters
    public String getIsbn()                  { return isbn; }
    public void   setIsbn(String isbn)       { this.isbn = isbn; }
    public String getTitle()                 { return title; }
    public void   setTitle(String title)     { this.title = title; }
    public String getAuthor()                { return author; }
    public void   setAuthor(String author)   { this.author = author; }
    public String getGenre()                 { return genre; }
    public void   setGenre(String genre)     { this.genre = genre; }
    public int    getTotalCopies()           { return totalCopies; }
    public void   setTotalCopies(int t)      { this.totalCopies = t; }
    public int    getAvailableCopies()       { return availableCopies; }
    public void   setAvailableCopies(int a)  { this.availableCopies = a; }
    public int    getPublishedYear()         { return publishedYear; }
    public void   setPublishedYear(int y)    { this.publishedYear = y; }

    public String toJson() {
        return String.format(
            "{\"isbn\":\"%s\",\"title\":\"%s\",\"author\":\"%s\",\"genre\":\"%s\"," +
            "\"copies\":%d,\"available\":%d,\"year\":%d}",
            isbn, title, author, genre, totalCopies, availableCopies, publishedYear
        );
    }
}
