package com.example.oe;

public class Expense {

    String title;
    double amount;
    String type;
    String date;

    public Expense(String title, double amount, String type, String date) {
        this.title = title;
        this.amount = amount;
        this.type = type;
        this.date = date;
    }

}