package com.example.expensetracker;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import androidx.appcompat.app.AppCompatActivity;

public class AddTransactionActivity extends AppCompatActivity {

    EditText etAmount, etCategory;
    Spinner spType;
    Button btnSave;
    DatabaseHelper dbHelper;
    int transactionId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        etAmount = findViewById(R.id.etAmount);
        etCategory = findViewById(R.id.etCategory);
        spType = findViewById(R.id.spType);
        btnSave = findViewById(R.id.btnSave);
        // Check if edit mode
        if (getIntent().hasExtra("id")) {
            transactionId = getIntent().getIntExtra("id", -1);

            etAmount.setText(String.valueOf(getIntent().getIntExtra("amount", 0)));
            etCategory.setText(getIntent().getStringExtra("category"));

            String type = getIntent().getStringExtra("type");

            if (type.equals("Income")) {
                spType.setSelection(0);
            } else {
                spType.setSelection(1);
            }
        }

        dbHelper = new DatabaseHelper(this);

        // ✅ Spinner setup
        String[] types = {"Income", "Expense"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                types
        );
        spType.setAdapter(adapter);

        // ✅ Save Button Click
        btnSave.setOnClickListener(v -> {

            int amount = Integer.parseInt(etAmount.getText().toString());
            String type = spType.getSelectedItem().toString().trim();
            String category = etCategory.getText().toString();
            String date = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                    .format(new Date());

            if (transactionId == -1) {
                // INSERT
                dbHelper.insertTransaction(amount, type, category, date);
                Toast.makeText(this, "Added!", Toast.LENGTH_SHORT).show();
            } else {
                // UPDATE
                dbHelper.updateTransaction(transactionId, amount, type, category, date);
                Toast.makeText(this, "Updated!", Toast.LENGTH_SHORT).show();
            }

            finish();
        });
    }
}