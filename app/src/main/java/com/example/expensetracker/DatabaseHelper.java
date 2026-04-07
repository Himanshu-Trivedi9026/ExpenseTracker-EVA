package com.example.expensetracker;

import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import com.example.expensetracker.TransactionModel;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.data.BarEntry;

import java.util.ArrayList;

public class DatabaseHelper extends SQLiteOpenHelper {

    // Database Info
    private static final String DATABASE_NAME = "ExpenseDB";
    private static final int DATABASE_VERSION = 3;

    // Table & Columns
    private static final String TABLE_NAME = "transactions";
    private static final String COL_ID = "id";
    private static final String COL_AMOUNT = "amount";
    private static final String COL_TYPE = "type";
    private static final String COL_CATEGORY = "category";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Create Table
    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE transactions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "amount INTEGER, " +
                "type TEXT, " +
                "category TEXT, " +
                "date TEXT)";
        db.execSQL(createTable);
        db.execSQL("CREATE TABLE budget (id INTEGER PRIMARY KEY, amount INTEGER)");
    }

    // Upgrade DB
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        db.execSQL("DROP TABLE IF EXISTS transactions");
        db.execSQL("DROP TABLE IF EXISTS budget");

        onCreate(db);
    }

    // ✅ Insert Transaction
    public void insertTransaction(int amount, String type, String category, String date) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("amount", amount);
        values.put("type", type);
        values.put("category", category);
        values.put("date", date);

        db.insert("transactions", null, values);
    }

    // ✅ Get Total Income / Expense
    public int getTotal(String type) {
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT SUM(" + COL_AMOUNT + ") FROM " + TABLE_NAME + " WHERE LOWER(" + COL_TYPE + ") = LOWER(?)",
                new String[]{type}
        );

        int total = 0;

        if (cursor != null && cursor.moveToFirst()) {
            total = cursor.getInt(0);
        }

        if (cursor != null) cursor.close();

        return total;
    }

    // ✅ Get All Transactions
    public ArrayList<TransactionModel> getAllTransactions() {
        ArrayList<TransactionModel> list = new ArrayList<>();

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_NAME + " ORDER BY " + COL_ID + " DESC",
                null
        );

        if (cursor != null && cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(0);
                int amount = cursor.getInt(1);
                String type = cursor.getString(2);
                String category = cursor.getString(3);
                String date = cursor.getString(4); // ✅ ADD THIS

                list.add(new TransactionModel(id, amount, type, category, date)); // ✅ FIXED

            } while (cursor.moveToNext());
        }

        if (cursor != null) cursor.close();

        return list;
    }

    // ✅ Delete Transaction
    public void deleteTransaction(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_NAME, COL_ID + "=?", new String[]{String.valueOf(id)});
    }

    // ✅ Filter Transactions (FIXED + CLEAN)
    public ArrayList<TransactionModel> getTransactionsByType(String type) {
        ArrayList<TransactionModel> list = new ArrayList<>();

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor;

        if (type.equalsIgnoreCase("All")) {
            cursor = db.rawQuery(
                    "SELECT * FROM " + TABLE_NAME + " ORDER BY " + COL_ID + " DESC",
                    null
            );
        } else {
            cursor = db.rawQuery(
                    "SELECT * FROM " + TABLE_NAME +
                            " WHERE LOWER(" + COL_TYPE + ") = LOWER(?) ORDER BY " + COL_ID + " DESC",
                    new String[]{type}
            );
        }

        if (cursor != null && cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(0);
                int amount = cursor.getInt(1);
                String t = cursor.getString(2);
                String category = cursor.getString(3);
                String date = cursor.getString(4);

                list.add(new TransactionModel(id, amount, t, category, date));
            } while (cursor.moveToNext());
        }

        if (cursor != null) cursor.close();

        return list;
    }
    public void updateTransaction(int id, int amount, String type, String category, String date) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("amount", amount);
        values.put("type", type);
        values.put("category", category);
        values.put("date", date);

        db.update("transactions", values, "id=?", new String[]{String.valueOf(id)});
    }
    public ArrayList<PieEntry> getCategoryData() {

        ArrayList<PieEntry> list = new ArrayList<>();

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT category, SUM(amount) FROM transactions WHERE LOWER(type)='expense' GROUP BY category",
                null
        );

        if (cursor != null && cursor.moveToFirst()) {
            do {
                String category = cursor.getString(0);
                int total = cursor.getInt(1);

                list.add(new PieEntry(total, category));

            } while (cursor.moveToNext());
        }

        if (cursor != null) cursor.close();

        return list;
    }

    public ArrayList<BarEntry> getMonthlyExpenseData() {

        ArrayList<BarEntry> list = new ArrayList<>();

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT substr(date,4,3), SUM(amount) FROM transactions WHERE LOWER(type)='expense' GROUP BY substr(date,4,3)",
                null
        );

        if (cursor != null && cursor.moveToFirst()) {
            do {
                int month = cursor.getInt(0); // 1–12
                float total = cursor.getFloat(1);

                list.add(new BarEntry(month, total));

            } while (cursor.moveToNext());
        }

        if (cursor != null) cursor.close();

        return list;
    }

    // ✅ Save Budget
    public void setBudget(int amount) {
        SQLiteDatabase db = this.getWritableDatabase();

        db.execSQL("DELETE FROM budget"); // only one budget

        ContentValues values = new ContentValues();
        values.put("id", 1);
        values.put("amount", amount);

        db.insert("budget", null, values);
    }

    // ✅ Get Budget
    public int getBudget() {
        SQLiteDatabase db = this.getReadableDatabase();

        int budget = 0;

        try {
            Cursor cursor = db.rawQuery("SELECT amount FROM budget WHERE id=1", null);

            if (cursor != null && cursor.moveToFirst()) {
                budget = cursor.getInt(0);
            }

            if (cursor != null) cursor.close();

        } catch (Exception e) {
            e.printStackTrace(); // prevents crash
        }

        return budget;
    }

    // ✅ Get Total Expense
    public int getTotalExpense() {
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT SUM(amount) FROM transactions WHERE LOWER(type)='expense'",
                null
        );

        int total = 0;

        if (cursor.moveToFirst()) {
            total = cursor.getInt(0);
        }

        cursor.close();
        return total;
    }
}