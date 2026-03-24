package com.example.oe;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.ImageButton;

import androidx.appcompat.app.AppCompatActivity;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.*;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;

import java.text.SimpleDateFormat;
import java.util.*;

public class ChartsActivity extends AppCompatActivity {

    private PieChart pieChart;
    private BarChart barChart;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_charts);

        pieChart = findViewById(R.id.pieChart);
        barChart = findViewById(R.id.barChart);
        dbHelper = new DatabaseHelper(this);

        setupPieChart();
        setupBarChart();
        loadChartData();
    }

    private void setupPieChart() {
        pieChart.setUsePercentValues(true);
        pieChart.getDescription().setEnabled(false);
        pieChart.setExtraOffsets(5, 10, 5, 5);
        pieChart.setDragDecelerationFrictionCoef(0.95f);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(Color.WHITE);
        pieChart.setTransparentCircleRadius(61f);
    }

    private void setupBarChart() {
        barChart.getDescription().setEnabled(false);
        barChart.setDrawGridBackground(false);
        XAxis xAxis = barChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        barChart.getAxisRight().setEnabled(false);
    }

    private void loadChartData() {
        List<Transaction> transactions = dbHelper.getAllTransactions();
        
        // Category Pie Chart (Expenses Only)
        Map<String, Double> categoryMap = new HashMap<>();
        for (Transaction t : transactions) {
            if ("Expense".equals(t.getType())) {
                categoryMap.put(t.getCategory(), categoryMap.getOrDefault(t.getCategory(), 0.0) + t.getAmount());
            }
        }

        List<PieEntry> pieEntries = new ArrayList<>();
        for (Map.Entry<String, Double> entry : categoryMap.entrySet()) {
            pieEntries.add(new PieEntry(entry.getValue().floatValue(), entry.getKey()));
        }

        PieDataSet pieDataSet = new PieDataSet(pieEntries, "Categories");
        pieDataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        pieDataSet.setValueTextColor(Color.BLACK);
        pieDataSet.setValueTextSize(12f);
        pieChart.setData(new PieData(pieDataSet));
        pieChart.invalidate();

        // Monthly Bar Chart (Expenses Only)
        Map<String, Double> monthlyMap = new TreeMap<>(); // TreeMap to keep months sorted if we use a sortable key
        SimpleDateFormat sdf = new SimpleDateFormat("MMM yyyy", Locale.getDefault());
        
        for (Transaction t : transactions) {
            if ("Expense".equals(t.getType())) {
                String month = sdf.format(new Date(t.getDate()));
                monthlyMap.put(month, monthlyMap.getOrDefault(month, 0.0) + t.getAmount());
            }
        }

        List<BarEntry> barEntries = new ArrayList<>();
        List<String> months = new ArrayList<>(monthlyMap.keySet());
        for (int i = 0; i < months.size(); i++) {
            barEntries.add(new BarEntry(i, monthlyMap.get(months.get(i)).floatValue()));
        }

        BarDataSet barDataSet = new BarDataSet(barEntries, "Monthly Expenses");
        barDataSet.setColor(Color.parseColor("#E74C3C"));
        barChart.setData(new BarData(barDataSet));
        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(months));
        barChart.invalidate();
    }
}
