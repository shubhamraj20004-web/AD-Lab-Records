package com.example.oe;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends AppCompatActivity implements TransactionAdapter.OnTransactionClickListener {

    private RecyclerView recyclerView;
    private TransactionAdapter adapter;
    private DatabaseHelper dbHelper;
    private List<Transaction> allTransactions;
    private List<Transaction> filteredTransactions;

    private TextView tvTotalIncome, tvTotalExpense, tvBalance, tvBudgetWarning;
    private EditText etSearch;
    private MaterialButtonToggleGroup toggleGroupFilter;
    private String currentFilter = "All";
    private BarChart mainBarChart;

    private final String[] categories = {"Food", "Transport", "Shopping", "Bills", "Salary", "Entertainment", "Other"};
    private final String[] types = {"Expense", "Income"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DatabaseHelper(this);
        initViews();
        setupBarChart();
        setupRecyclerView();
        loadData();

        findViewById(R.id.fabAdd).setOnClickListener(v -> showTransactionDialog(null));
        findViewById(R.id.btnCharts).setOnClickListener(v -> startActivity(new Intent(this, ChartsActivity.class)));
        findViewById(R.id.btnDownload).setOnClickListener(v -> exportToCSV());
        
        // Add Set Budget feature on Balance click
        findViewById(R.id.tvBalance).setOnClickListener(v -> showSetBudgetDialog());

        setupFilters();
        setupSearch();
    }

    private void initViews() {
        tvTotalIncome = findViewById(R.id.tvTotalIncome);
        tvTotalExpense = findViewById(R.id.tvTotalExpense);
        tvBalance = findViewById(R.id.tvBalance);
        tvBudgetWarning = findViewById(R.id.tvBudgetWarning);
        etSearch = findViewById(R.id.etSearch);
        toggleGroupFilter = findViewById(R.id.toggleGroupFilter);
        recyclerView = findViewById(R.id.recyclerView);
        mainBarChart = findViewById(R.id.mainBarChart);
    }

    private void setupBarChart() {
        mainBarChart.getDescription().setEnabled(false);
        mainBarChart.setDrawGridBackground(false);
        mainBarChart.setDrawBarShadow(false);
        mainBarChart.setHighlightFullBarEnabled(false);

        XAxis xAxis = mainBarChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(new String[]{"Income", "Expense"}));

        mainBarChart.getAxisRight().setEnabled(false);
        mainBarChart.getAxisLeft().setDrawGridLines(false);
    }

    private void setupRecyclerView() {
        allTransactions = new ArrayList<>();
        filteredTransactions = new ArrayList<>();
        adapter = new TransactionAdapter(filteredTransactions, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void loadData() {
        allTransactions = dbHelper.getAllTransactions();
        applyFilters();
    }

    private void applyFilters() {
        filteredTransactions.clear();
        double totalIncome = 0;
        double totalExpense = 0;

        Calendar cal = Calendar.getInstance();
        long filterStartTime = 0;
        long filterEndTime = Long.MAX_VALUE;

        if (currentFilter.equals("Month")) {
            cal.set(Calendar.DAY_OF_MONTH, 1);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            filterStartTime = cal.getTimeInMillis();
            
            cal.add(Calendar.MONTH, 1);
            filterEndTime = cal.getTimeInMillis();
        } else if (currentFilter.equals("Year")) {
            cal.set(Calendar.DAY_OF_YEAR, 1);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            filterStartTime = cal.getTimeInMillis();
            
            cal.add(Calendar.YEAR, 1);
            filterEndTime = cal.getTimeInMillis();
        }

        String query = etSearch.getText().toString().toLowerCase().trim();

        for (Transaction t : allTransactions) {
            boolean timeMatch = currentFilter.equals("All") || (t.getDate() >= filterStartTime && t.getDate() < filterEndTime);
            boolean searchMatch = query.isEmpty() || 
                                 t.getTitle().toLowerCase().contains(query) || 
                                 t.getCategory().toLowerCase().contains(query);

            if (timeMatch && searchMatch) {
                filteredTransactions.add(t);
                if ("Income".equals(t.getType())) totalIncome += t.getAmount();
                else totalExpense += t.getAmount();
            }
        }

        adapter.updateData(filteredTransactions);
        updateSummary(totalIncome, totalExpense);
        updateBarChart(totalIncome, totalExpense);
    }

    private void updateBarChart(double income, double expense) {
        List<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0f, (float) income));
        entries.add(new BarEntry(1f, (float) expense));

        BarDataSet dataSet = new BarDataSet(entries, "Financial Overview");
        dataSet.setColors(new int[]{Color.parseColor("#2ECC71"), Color.parseColor("#E74C3C")});
        dataSet.setValueTextSize(12f);

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.5f);

        mainBarChart.setData(data);
        mainBarChart.setFitBars(true);
        mainBarChart.invalidate();
    }

    private void updateSummary(double income, double expense) {
        tvTotalIncome.setText(String.format(Locale.getDefault(), "₹%.0f", income));
        tvTotalExpense.setText(String.format(Locale.getDefault(), "₹%.0f", expense));
        tvBalance.setText(String.format(Locale.getDefault(), "₹%.0f", income - expense));

        SharedPreferences prefs = getSharedPreferences("BudgetPrefs", MODE_PRIVATE);
        float budget = prefs.getFloat("monthly_budget", 0);
        if (budget > 0 && expense > budget) {
            tvBudgetWarning.setVisibility(View.VISIBLE);
        } else {
            tvBudgetWarning.setVisibility(View.GONE);
        }
    }

    private void showTransactionDialog(Transaction transaction) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_transaction, null);
        builder.setView(view);

        TextView tvDialogTitle = view.findViewById(R.id.tvDialogTitle);
        TextInputEditText etTitle = view.findViewById(R.id.etDialogTitle);
        TextInputEditText etAmount = view.findViewById(R.id.etDialogAmount);
        TextInputEditText etDate = view.findViewById(R.id.etDialogDate);
        Spinner spType = view.findViewById(R.id.spinnerDialogType);
        Spinner spCategory = view.findViewById(R.id.spinnerDialogCategory);
        Button btnSave = view.findViewById(R.id.btnSave);
        Button btnCancel = view.findViewById(R.id.btnCancel);
        Button btnDelete = view.findViewById(R.id.btnDelete);

        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, types);
        spType.setAdapter(typeAdapter);

        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, categories);
        spCategory.setAdapter(catAdapter);

        final Calendar calendar = Calendar.getInstance();
        if (transaction != null) {
            tvDialogTitle.setText(R.string.edit_transaction);
            etTitle.setText(transaction.getTitle());
            etAmount.setText(String.valueOf(transaction.getAmount()));
            calendar.setTimeInMillis(transaction.getDate());
            spType.setSelection(Arrays.asList(types).indexOf(transaction.getType()));
            spCategory.setSelection(Arrays.asList(categories).indexOf(transaction.getCategory()));
            btnDelete.setVisibility(View.VISIBLE);
        } else {
            btnDelete.setVisibility(View.GONE);
        }

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        etDate.setText(sdf.format(calendar.getTime()));

        etDate.setOnClickListener(v -> new DatePickerDialog(this, (view1, year, month, dayOfMonth) -> {
            calendar.set(year, month, dayOfMonth);
            etDate.setText(sdf.format(calendar.getTime()));
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show());

        AlertDialog dialog = builder.create();

        btnSave.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String amountStr = etAmount.getText().toString().trim();

            if (title.isEmpty()) {
                etTitle.setError("Title is required");
                return;
            }
            if (amountStr.isEmpty() || Double.parseDouble(amountStr) <= 0) {
                etAmount.setError("Enter a valid amount");
                return;
            }

            double amount = Double.parseDouble(amountStr);
            String type = spType.getSelectedItem().toString();
            String category = spCategory.getSelectedItem().toString();
            long date = calendar.getTimeInMillis();

            if (transaction == null) {
                dbHelper.insertTransaction(new Transaction(title, amount, type, category, date));
            } else {
                transaction.setTitle(title);
                transaction.setAmount(amount);
                transaction.setType(type);
                transaction.setCategory(category);
                transaction.setDate(date);
                dbHelper.updateTransaction(transaction);
            }

            loadData();
            dialog.dismiss();
        });

        btnDelete.setOnClickListener(v -> {
            if (transaction != null) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.delete_confirm_title)
                        .setMessage(R.string.delete_confirm_msg)
                        .setPositiveButton(R.string.delete, (d, which) -> {
                            dbHelper.deleteTransaction(transaction.getId());
                            loadData();
                            dialog.dismiss();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            }
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showSetBudgetDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.set_budget);
        
        final EditText input = new EditText(this);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setHint("Enter amount");
        
        SharedPreferences prefs = getSharedPreferences("BudgetPrefs", MODE_PRIVATE);
        float currentBudget = prefs.getFloat("monthly_budget", 0);
        if (currentBudget > 0) input.setText(String.valueOf(currentBudget));
        
        builder.setView(input);
        builder.setPositiveButton(R.string.save, (dialog, which) -> {
            String val = input.getText().toString();
            if (!val.isEmpty()) {
                prefs.edit().putFloat("monthly_budget", Float.parseFloat(val)).apply();
                loadData();
            }
        });
        builder.setNegativeButton(R.string.cancel, null);
        builder.show();
    }

    private void setupFilters() {
        toggleGroupFilter.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.btnAll) currentFilter = "All";
                else if (checkedId == R.id.btnMonth) currentFilter = "Month";
                else if (checkedId == R.id.btnYear) currentFilter = "Year";
                applyFilters();
            }
        });
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { applyFilters(); }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    @Override
    public void onTransactionClick(Transaction transaction) {
        showTransactionDialog(transaction);
    }

    @Override
    public void onTransactionLongClick(Transaction transaction) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(R.string.delete_confirm_msg)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    dbHelper.deleteTransaction(transaction.getId());
                    loadData();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void exportToCSV() {
        if (filteredTransactions.isEmpty()) {
            Toast.makeText(this, R.string.no_data_export, Toast.LENGTH_SHORT).show();
            return;
        }

        StringBuilder csvData = new StringBuilder();
        csvData.append("Date,Title,Category,Type,Amount\n");
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        for (Transaction t : filteredTransactions) {
            csvData.append(sdf.format(new Date(t.getDate()))).append(",")
                    .append("\"").append(t.getTitle()).append("\",")
                    .append(t.getCategory()).append(",")
                    .append(t.getType()).append(",")
                    .append(t.getAmount()).append("\n");
        }

        String fileName = "Expenses_" + System.currentTimeMillis() + ".csv";
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                values.put(MediaStore.MediaColumns.MIME_TYPE, "text/csv");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    OutputStream os = getContentResolver().openOutputStream(uri);
                    if (os != null) {
                        os.write(csvData.toString().getBytes());
                        os.close();
                        Toast.makeText(this, R.string.export_success, Toast.LENGTH_SHORT).show();
                    }
                }
            } else {
                Toast.makeText(this, "Permissions required for legacy storage", Toast.LENGTH_SHORT).show();
            }
        } catch (IOException e) {
            Toast.makeText(this, R.string.export_failed, Toast.LENGTH_SHORT).show();
        }
    }
}
