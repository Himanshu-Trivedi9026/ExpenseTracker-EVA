package com.example.expensetracker;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.Toast;
import android.widget.ProgressBar;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import java.util.Locale;
import java.util.ArrayList;



import androidx.appcompat.app.AppCompatActivity;

import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.utils.ColorTemplate;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    TextView tvBalance, tvIncome, tvExpense;
    Button btnAdd, btnHistory;
    DatabaseHelper dbHelper;
    PieChart pieChart;
    Button btnAnalytics;
    Button btnSetBudget;
    TextView tvBudgetStatus;
    ProgressBar progressBudget;
    TextView tvInsights;
    Button btnVoice;
    TextToSpeech tts;
    Button btnTalkEVA;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);



        // Initialize views
        pieChart = findViewById(R.id.pieChart);
        tvBalance = findViewById(R.id.tvBalance);
        tvIncome = findViewById(R.id.tvIncome);
        tvExpense = findViewById(R.id.tvExpense);
        btnAdd = findViewById(R.id.btnAdd);
        btnHistory = findViewById(R.id.btnHistory);
        btnAnalytics = findViewById(R.id.btnAnalytics);
        btnSetBudget = findViewById(R.id.btnSetBudget);
        tvBudgetStatus = findViewById(R.id.tvBudgetStatus);
        progressBudget = findViewById(R.id.progressBudget);
        tvInsights = findViewById(R.id.tvInsights);
        btnVoice = findViewById(R.id.btnVoice);

        btnTalkEVA = findViewById(R.id.btnTalkEVA);

        btnTalkEVA.setOnClickListener(v -> startVoiceInput());

        if (!android.provider.Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
            startActivity(intent);
        } else {
            startEVASafely();
        }

        // Text-to-Speech setup

        btnVoice = findViewById(R.id.btnVoice);
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.ENGLISH);
                speak("Hello, I am EVA, your expense assistant");
            }
        });

        btnVoice.setOnClickListener(v -> startVoiceInput());



        // Initialize database
        dbHelper = new DatabaseHelper(this);

        // Open Add Transaction screen
        btnAdd.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, AddTransactionActivity.class));
        });

        // Open History screen
        btnHistory.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, HistoryActivity.class));
        });

        btnAnalytics.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, AnalyticsActivity.class));
        });
        btnSetBudget.setOnClickListener(v -> showBudgetDialog());

        btnVoice.setOnClickListener(v -> startVoiceInput());

        // Load data
        loadData();
        loadChart();   // ✅ ADD THIS LINE
    }

    private void startEVASafely() {
        new android.os.Handler().postDelayed(() -> {
            startService(new Intent(MainActivity.this, EVAFloatingService.class));
        }, 1000); // 1 second delay
    }

    private void loadData() {
        int income = dbHelper.getTotal("Income");
        int expense = dbHelper.getTotal("Expense");

        int balance = income - expense;

        tvIncome.setText("₹" + income);
        tvExpense.setText("₹" + expense);
        tvBalance.setText("₹" + balance);


    }

    private void loadChart() {

        ArrayList<PieEntry> entries = dbHelper.getCategoryData();

        if (entries.isEmpty()) {
            pieChart.clear();
            pieChart.setNoDataText("No expense data available");
            return;
        }

        PieDataSet dataSet = new PieDataSet(entries, "Expenses by Category");

        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextSize(14f);

        PieData data = new PieData(dataSet);

        pieChart.setData(data);
        pieChart.setUsePercentValues(true);
        pieChart.getDescription().setEnabled(false);
        pieChart.animateY(1000);
        pieChart.invalidate();
        pieChart.setHoleRadius(60f);
        pieChart.setTransparentCircleRadius(65f);
        pieChart.setEntryLabelTextSize(12f);
        pieChart.setCenterText("Expenses");
        pieChart.setCenterTextSize(18f);
        pieChart.setDrawEntryLabels(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
        loadChart();
        checkBudget();
        updateBudgetUI();
        generateInsights();
    }
    private void showBudgetDialog() {

        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Set Monthly Budget");

        final EditText input = new EditText(this);
        input.setHint("Enter amount");

        builder.setView(input);

        builder.setPositiveButton("Save", (dialog, which) -> {

            String value = input.getText().toString().trim();

            if (value.isEmpty()) {
                Toast.makeText(this, "Enter amount", Toast.LENGTH_SHORT).show();
                return;
            }

            int amount = Integer.parseInt(value);

            dbHelper.setBudget(amount);

            Toast.makeText(this, "Budget Saved", Toast.LENGTH_SHORT).show();

            checkBudget();
        });

        builder.setNegativeButton("Cancel", null);

        builder.show();
    }
    private void checkBudget() {

        int budget = dbHelper.getBudget();
        int expense = dbHelper.getTotalExpense();

        if (budget > 0 && expense > budget) {
            Toast.makeText(this, "⚠ Budget Exceeded!", Toast.LENGTH_LONG).show();
        }
    }
    private void updateBudgetUI() {

        int budget = dbHelper.getBudget();
        int expense = dbHelper.getTotalExpense();

        if (budget == 0) {
            tvBudgetStatus.setText("No budget set");
            progressBudget.setProgress(0);
            return;
        }

        int percent = (int) ((expense * 100.0f) / budget);

        tvBudgetStatus.setText("₹" + expense + " / ₹" + budget);

        progressBudget.setProgress(percent);

        // 🎨 Color Logic
        if (percent < 70) {
            progressBudget.setProgressTintList(
                    android.content.res.ColorStateList.valueOf(
                            android.graphics.Color.parseColor("#4CAF50"))); // Green
        } else if (percent < 100) {
            progressBudget.setProgressTintList(
                    android.content.res.ColorStateList.valueOf(
                            android.graphics.Color.parseColor("#FFC107"))); // Yellow
        } else {
            progressBudget.setProgressTintList(
                    android.content.res.ColorStateList.valueOf(
                            android.graphics.Color.parseColor("#F44336"))); // Red

            Toast.makeText(this, "⚠ Budget exceeded!", Toast.LENGTH_LONG).show();
        }
    }
    private void generateInsights() {

        int totalExpense = dbHelper.getTotalExpense();
        int budget = dbHelper.getBudget();

        ArrayList<PieEntry> categoryData = dbHelper.getCategoryData();

        String insight = "";

        // 🧠 1. Budget insight
        if (budget > 0) {
            int percent = (int) ((totalExpense * 100.0f) / budget);

            if (percent > 100) {
                insight += "⚠ You exceeded your budget!\n";
            } else if (percent > 80) {
                insight += "⚠ You are close to your budget limit.\n";
            } else {
                insight += "✅ You are within your budget.\n";
            }
        }

        // 📊 2. Highest category
        if (!categoryData.isEmpty()) {

            PieEntry maxEntry = categoryData.get(0);

            for (PieEntry entry : categoryData) {
                if (entry.getValue() > maxEntry.getValue()) {
                    maxEntry = entry;
                }
            }

            insight += "📊 Highest spending: " + maxEntry.getLabel() + "\n";
        }

        // 💡 3. Suggestion
        if (totalExpense > 5000) {
            insight += "💡 Try reducing unnecessary expenses.";
        } else {
            insight += "👍 Your spending looks healthy.";
        }

        tvInsights.setText(insight);
    }

    private void startVoiceInput() {

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak command...");

        try {
            startActivityForResult(intent, 100);
        } catch (Exception e) {
            Toast.makeText(this, "Voice not supported", Toast.LENGTH_SHORT).show();
        }
    }
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 100 && resultCode == RESULT_OK && data != null) {

            ArrayList<String> result = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            String command = result.get(0).toLowerCase();

            processCommand(command);
        }
    }
    private void processCommand(String command) {

        speak("Processing your request");

        DeepSeekHelper.processText(command, new DeepSeekHelper.AIResponseCallback() {

            @Override
            public void onSuccess(int amount, String type, String category) {

                runOnUiThread(() -> {

                    String date = new java.text.SimpleDateFormat(
                            "dd MMM yyyy, hh:mm a",
                            java.util.Locale.getDefault()
                    ).format(new java.util.Date());

                    dbHelper.insertTransaction(amount, type, category, date);

                    speak("EVA: Transaction added");

                    loadData();
                    loadChart();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {

                    // 🔥 LOCAL FALLBACK LOGIC
                    int amount = 0;
                    String number = command.replaceAll("[^0-9]", "");

                    if (!number.isEmpty()) {
                        amount = Integer.parseInt(number);
                    }

                    String category = "Other";

                    if (command.contains("food") || command.contains("pizza") || command.contains("burger")) {
                        category = "Food";
                    } else if (command.contains("travel") || command.contains("uber") || command.contains("bus")) {
                        category = "Travel";
                    } else if (command.contains("movie") || command.contains("cinema") || command.contains("entertainment")) {
                        category = "Entertainment";
                    } else if (command.contains("shopping") || command.contains("clothes")) {
                        category = "Shopping";
                    }

                    if (amount > 0) {

                        String date = new java.text.SimpleDateFormat(
                                "dd MMM yyyy, hh:mm a",
                                java.util.Locale.getDefault()
                        ).format(new java.util.Date());

                        dbHelper.insertTransaction(amount, "Expense", category, date);

                        speak("EVA: Added " + amount + " rupees for " + category);

                        loadData();
                        loadChart();

                    } else {
                        speak("EVA: Sorry, I didn't understand");
                    }
                });
            }
        });
    }
    private void speak(String text) {
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopService(new Intent(this, EVAFloatingService.class));
    }

}