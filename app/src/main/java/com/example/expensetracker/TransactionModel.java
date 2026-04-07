package com.example.expensetracker;

public class TransactionModel {

    int id, amount;
    String type, category, date;

    public TransactionModel(int id, int amount, String type, String category, String date) {
        this.id = id;
        this.amount = amount;
        this.type = type;
        this.category = category;
        this.date = date;
    }

    public int getId() { return id; }
    public int getAmount() { return amount; }
    public String getType() { return type; }
    public String getCategory() { return category; }
    public String getDate() { return date; }
}