package com.example.expensetracker;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.content.Intent;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.ItemTouchHelper;

import java.util.ArrayList;

public class HistoryActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    DatabaseHelper dbHelper;
    ArrayList<TransactionModel> list;
    Spinner spFilter;
    TransactionAdapter adapter;
    EditText etSearch;
    ArrayList<TransactionModel> fullList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        // Initialize views
        recyclerView = findViewById(R.id.recyclerView);
        spFilter = findViewById(R.id.spFilter);
        etSearch = findViewById(R.id.etSearch);

        // IMPORTANT: Set Layout Manager
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        dbHelper = new DatabaseHelper(this);

        // Spinner options
        String[] options = {"All", "Income", "Expense"};

        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                options
        );

        spFilter.setAdapter(spinnerAdapter);

        // Load initial data
        fullList = dbHelper.getAllTransactions();
        list = new ArrayList<>(fullList);
        adapter = new TransactionAdapter(list, model -> {

            Intent intent = new Intent(HistoryActivity.this, AddTransactionActivity.class);

            intent.putExtra("id", model.getId());
            intent.putExtra("amount", model.getAmount());
            intent.putExtra("type", model.getType());
            intent.putExtra("category", model.getCategory());

            startActivity(intent);
        });
        recyclerView.setAdapter(adapter);

        // Spinner change listener
        spFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {

            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {

                String selected = options[position];

                fullList.clear();

                if (selected.equalsIgnoreCase("All")) {
                    fullList.addAll(dbHelper.getAllTransactions());
                } else {
                    fullList.addAll(dbHelper.getTransactionsByType(selected));
                }

                // Apply search again
                String query = etSearch.getText().toString().toLowerCase();

                list.clear();

                for (TransactionModel model : fullList) {
                    if (model.getCategory().toLowerCase().contains(query)) {
                        list.add(model);
                    }
                }

                adapter.notifyDataSetChanged();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
        etSearch.addTextChangedListener(new android.text.TextWatcher() {

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

                String query = s.toString().toLowerCase();

                list.clear();

                for (TransactionModel model : fullList) {
                    if (model.getCategory().toLowerCase().contains(query)) {
                        list.add(model);
                    }
                }

                adapter.notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        // Swipe to delete
        ItemTouchHelper.SimpleCallback simpleCallback =
                new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {

                    @Override
                    public boolean onMove(RecyclerView recyclerView,
                                          RecyclerView.ViewHolder viewHolder,
                                          RecyclerView.ViewHolder target) {
                        return false;
                    }

                    @Override
                    public void onSwiped(RecyclerView.ViewHolder viewHolder, int direction) {

                        int position = viewHolder.getAdapterPosition();

                        TransactionModel model = list.get(position);

                        // Delete from DB
                        dbHelper.deleteTransaction(model.getId());

                        // Remove from list
                        list.remove(position);
                        adapter.notifyItemRemoved(position);

                        Toast.makeText(HistoryActivity.this, "Deleted", Toast.LENGTH_SHORT).show();
                    }
                };

        new ItemTouchHelper(simpleCallback).attachToRecyclerView(recyclerView);
    }
}