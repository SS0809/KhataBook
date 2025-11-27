package com.saurabh.khatabook;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.saurabh.khatabook.data.Transaction;
import com.saurabh.khatabook.sms.SmsSyncManager;
import com.saurabh.khatabook.ui.BalanceMarkerView;
import com.saurabh.khatabook.ui.TransactionAdapter;
import com.saurabh.khatabook.utils.Prefs;
import com.saurabh.khatabook.utils.SecurityUtils;
import com.saurabh.khatabook.viewmodel.DashboardViewModel;

import java.text.DateFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_SMS_PERMISSIONS = 1001;

    private TextView tvMonthName;
    private TextView tvTotalExpense;
    private TextView tvTotalIncome;
    private TextView tvMonthlySalary;
    private TextView tvCurrentBalance;
    private RecyclerView rvTransactions;
    private FloatingActionButton fabAdd;
    private ImageButton btnPrevMonth;
    private ImageButton btnNextMonth;

    private DashboardViewModel viewModel;
    private TransactionAdapter adapter;
    private Calendar currentMonthCal;

    private LineChart chartWealth;
    private BarChart chartDailyTransactions;
    private LineChart chartDailyBalance;

    private void lockWithBiometric() {
        if (!SecurityUtils.isBiometricAvailable(this)) {
            Toast.makeText(this, "Set up screen lock or fingerprint for better security", Toast.LENGTH_LONG).show();
            return;
        }

        SecurityUtils.showBiometricPrompt(this, new SecurityUtils.BiometricCallback() {
            @Override
            public void onAuthenticated() {
                // User is authenticated
            }

            @Override
            public void onError(String message) {
                Toast.makeText(MainActivity.this, "Authentication failed: " + message, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        lockWithBiometric();

        tvMonthName = findViewById(R.id.tvMonthName);
        tvTotalExpense = findViewById(R.id.tvTotalExpense);
        tvTotalIncome = findViewById(R.id.tvTotalIncome);
        tvMonthlySalary = findViewById(R.id.tvMonthlySalary);
        tvCurrentBalance = findViewById(R.id.tvCurrentBalance);
        rvTransactions = findViewById(R.id.rvTransactions);
        fabAdd = findViewById(R.id.fabAdd);
        btnPrevMonth = findViewById(R.id.btnPrevMonth);
        btnNextMonth = findViewById(R.id.btnNextMonth);
        chartWealth = findViewById(R.id.chartWealth);
        chartDailyTransactions = findViewById(R.id.chartDailyTransactions);
        chartDailyBalance = findViewById(R.id.chartDailyBalance);

        currentMonthCal = Calendar.getInstance();
        setupMonthName();
        setupRecyclerView();
        setupViewModel();
        setupFab();
        setupMonthButtons();
        setupWealthChart();
        setupDailyTransactionsChart();
        setupDailyBalanceChart();
        updateSalaryText();

        checkAndRequestSmsPermissions();
    }

    // ---------------- Month UI ---------------- //
    private void setupMonthName() {
        int m = currentMonthCal.get(Calendar.MONTH);
        int y = currentMonthCal.get(Calendar.YEAR);
        String monthName = new DateFormatSymbols().getMonths()[m];
        tvMonthName.setText(monthName + " " + y);
    }

    private void setupMonthButtons() {
        btnPrevMonth.setOnClickListener(v -> {
            currentMonthCal.add(Calendar.MONTH, -1);
            setupMonthName();
            viewModel.setMonth(currentMonthCal.getTimeInMillis());
            updateSalaryText();
        });

        btnNextMonth.setOnClickListener(v -> {
            currentMonthCal.add(Calendar.MONTH, 1);
            setupMonthName();
            viewModel.setMonth(currentMonthCal.getTimeInMillis());
            updateSalaryText();
        });
    }

    private void updateSalaryText() {
        int year = currentMonthCal.get(Calendar.YEAR);
        int month = currentMonthCal.get(Calendar.MONTH);
        double salary = Prefs.getMonthlySalary(this, year, month);
        tvMonthlySalary.setText("Salary: ₹ " + String.format("%.2f", salary));
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateSalaryText();
    }

    // ---------------- RecyclerView ---------------- //
    private void setupRecyclerView() {
        adapter = new TransactionAdapter();
        rvTransactions.setLayoutManager(new LinearLayoutManager(this));
        rvTransactions.setAdapter(adapter);
    }

    // ---------------- ViewModel ---------------- //
    private void setupViewModel() {
        viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);

        viewModel.getAllTransactions().observe(this, new Observer<List<Transaction>>() {
            @Override
            public void onChanged(List<Transaction> transactions) {
                adapter.submitList(transactions);
                updateWealthChart(transactions);
                updateDailyTransactionsChart(transactions);
                updateDailyBalanceChart(transactions);
                updateCurrentBalance(transactions);
            }
        });

        viewModel.getTotalExpense().observe(this, value -> {
            if (value == null) value = 0.0;
            tvTotalExpense.setText("₹ " + String.format("%.2f", value));
        });

        viewModel.getTotalIncome().observe(this, value -> {
            if (value == null) value = 0.0;
            tvTotalIncome.setText("₹ " + String.format("%.2f", value));
        });
    }

    // ---------------- FAB ---------------- //
    private void setupFab() {
        fabAdd.setOnClickListener(v -> {
            Intent i = new Intent(MainActivity.this, AddTransactionActivity.class);
            startActivity(i);
        });
    }

    // ---------------- SMS Permissions ---------------- //
    private void checkAndRequestSmsPermissions() {
        boolean readGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED;
        boolean receiveGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED;

        if (readGranted && receiveGranted) {
            startInitialSmsImportIfNeeded();
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS},
                    REQ_SMS_PERMISSIONS);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_SMS_PERMISSIONS) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (allGranted) {
                startInitialSmsImportIfNeeded();
            } else {
                Toast.makeText(this,
                        "SMS permission denied – automatic transaction import disabled",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private void startInitialSmsImportIfNeeded() {
        long ninetyDaysMillis = 90L * 24 * 60 * 60 * 1000;
        long sinceMillis = System.currentTimeMillis() - ninetyDaysMillis;

        Executors.newSingleThreadExecutor().execute(() ->
                SmsSyncManager.importPastMessages(getApplicationContext(), sinceMillis));
    }

    // ---------------- Chart: Cumulative Wealth ---------------- //
    private void setupWealthChart() {
        chartWealth.getDescription().setEnabled(false);
        chartWealth.setTouchEnabled(true);
        chartWealth.setDragEnabled(true);
        chartWealth.setScaleEnabled(true);
        chartWealth.setPinchZoom(true);

        XAxis xAxis = chartWealth.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);

        YAxis leftAxis = chartWealth.getAxisLeft();
        leftAxis.setDrawGridLines(true);

        YAxis rightAxis = chartWealth.getAxisRight();
        rightAxis.setEnabled(false);

        BalanceMarkerView markerView = new BalanceMarkerView(this);
        markerView.setChartView(chartWealth);
        chartWealth.setMarker(markerView);
    }

    private void updateWealthChart(List<Transaction> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            chartWealth.setData(null);
            chartWealth.invalidate();
            return;
        }

        Collections.sort(transactions, Comparator.comparingLong(t -> t.dateTimeMillis));

        float cumulative = 0f;
        int index = 0;
        List<Entry> entries = new ArrayList<>();

        for (Transaction t : transactions) {
            if ("INCOME".equalsIgnoreCase(t.type)) cumulative += (float) t.amount;
            else if ("EXPENSE".equalsIgnoreCase(t.type)) cumulative -= (float) t.amount;
            entries.add(new Entry(index++, cumulative));
        }

        LineDataSet dataSet = new LineDataSet(entries, "Cumulative Wealth");
        dataSet.setLineWidth(2f);
        dataSet.setColor(Color.parseColor("#4CAF50"));
        dataSet.setDrawCircles(false);
        dataSet.setDrawValues(false);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(Color.parseColor("#4CAF50"));
        dataSet.setFillAlpha(50);

        LineData lineData = new LineData(dataSet);
        chartWealth.setData(lineData);
        chartWealth.invalidate();
    }

    // ---------------- Chart: Daily Credit/Debit Bar Chart ---------------- //
    private void setupDailyTransactionsChart() {
        chartDailyTransactions.getDescription().setEnabled(false);
        chartDailyTransactions.setTouchEnabled(true);
        chartDailyTransactions.setDragEnabled(true);
        chartDailyTransactions.setScaleEnabled(true);
        chartDailyTransactions.setPinchZoom(false);

        XAxis xAxis = chartDailyTransactions.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setLabelRotationAngle(-45);

        YAxis leftAxis = chartDailyTransactions.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        leftAxis.setAxisMinimum(0f);

        YAxis rightAxis = chartDailyTransactions.getAxisRight();
        rightAxis.setEnabled(false);

        Legend legend = chartDailyTransactions.getLegend();
        legend.setEnabled(true);
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.TOP);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.RIGHT);
    }

    private void updateDailyTransactionsChart(List<Transaction> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            chartDailyTransactions.setData(null);
            chartDailyTransactions.invalidate();
            return;
        }

        Map<String, Float> dailyIncome = new HashMap<>();
        Map<String, Float> dailyExpense = new HashMap<>();
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM", Locale.getDefault());

        for (Transaction t : transactions) {
            String dateKey = dateFormat.format(t.dateTimeMillis);

            if ("INCOME".equalsIgnoreCase(t.type)) {
                dailyIncome.put(dateKey, dailyIncome.getOrDefault(dateKey, 0f) + (float) t.amount);
            } else if ("EXPENSE".equalsIgnoreCase(t.type)) {
                dailyExpense.put(dateKey, dailyExpense.getOrDefault(dateKey, 0f) + (float) t.amount);
            }
        }

        List<String> dateLabels = new ArrayList<>(dailyIncome.keySet());
        dateLabels.addAll(dailyExpense.keySet());
        dateLabels = new ArrayList<>(new java.util.LinkedHashSet<>(dateLabels));
        Collections.sort(dateLabels);

        List<BarEntry> incomeEntries = new ArrayList<>();
        List<BarEntry> expenseEntries = new ArrayList<>();

        for (int i = 0; i < dateLabels.size(); i++) {
            String date = dateLabels.get(i);
            incomeEntries.add(new BarEntry(i, dailyIncome.getOrDefault(date, 0f)));
            expenseEntries.add(new BarEntry(i, dailyExpense.getOrDefault(date, 0f)));
        }

        BarDataSet incomeDataSet = new BarDataSet(incomeEntries, "Credit");
        incomeDataSet.setColor(Color.parseColor("#4CAF50"));
        incomeDataSet.setValueTextSize(10f);

        BarDataSet expenseDataSet = new BarDataSet(expenseEntries, "Debit");
        expenseDataSet.setColor(Color.parseColor("#F44336"));
        expenseDataSet.setValueTextSize(10f);

        BarData barData = new BarData(incomeDataSet, expenseDataSet);
        barData.setBarWidth(0.4f);

        chartDailyTransactions.setData(barData);
        chartDailyTransactions.groupBars(0f, 0.08f, 0.06f);

        XAxis xAxis = chartDailyTransactions.getXAxis();
        List<String> finalDateLabels = dateLabels;
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int index = (int) value;
                if (index >= 0 && index < finalDateLabels.size()) {
                    return finalDateLabels.get(index);
                }
                return "";
            }
        });
        xAxis.setLabelCount(dateLabels.size());

        chartDailyTransactions.invalidate();
    }

    // ---------------- Chart: Daily Balance Line Chart ---------------- //
    private void setupDailyBalanceChart() {
        chartDailyBalance.getDescription().setEnabled(false);
        chartDailyBalance.setTouchEnabled(true);
        chartDailyBalance.setDragEnabled(true);
        chartDailyBalance.setScaleEnabled(true);
        chartDailyBalance.setPinchZoom(true);

        XAxis xAxis = chartDailyBalance.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setLabelRotationAngle(-45);

        YAxis leftAxis = chartDailyBalance.getAxisLeft();
        leftAxis.setDrawGridLines(true);

        YAxis rightAxis = chartDailyBalance.getAxisRight();
        rightAxis.setEnabled(false);
    }

    private void updateDailyBalanceChart(List<Transaction> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            chartDailyBalance.setData(null);
            chartDailyBalance.invalidate();
            return;
        }

        Collections.sort(transactions, Comparator.comparingLong(t -> t.dateTimeMillis));

        Map<String, Float> dailyBalance = new HashMap<>();
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM", Locale.getDefault());
        float runningBalance = 0f;

        for (Transaction t : transactions) {
            if ("INCOME".equalsIgnoreCase(t.type)) {
                runningBalance += (float) t.amount;
            } else if ("EXPENSE".equalsIgnoreCase(t.type)) {
                runningBalance -= (float) t.amount;
            }
            String dateKey = dateFormat.format(t.dateTimeMillis);
            dailyBalance.put(dateKey, runningBalance);
        }

        List<String> dateLabels = new ArrayList<>(dailyBalance.keySet());
        Collections.sort(dateLabels);

        List<Entry> balanceEntries = new ArrayList<>();
        for (int i = 0; i < dateLabels.size(); i++) {
            balanceEntries.add(new Entry(i, dailyBalance.get(dateLabels.get(i))));
        }

        LineDataSet dataSet = new LineDataSet(balanceEntries, "Daily Balance");
        dataSet.setLineWidth(2.5f);
        dataSet.setColor(Color.parseColor("#2196F3"));
        dataSet.setCircleColor(Color.parseColor("#2196F3"));
        dataSet.setCircleRadius(4f);
        dataSet.setDrawCircleHole(false);
        dataSet.setValueTextSize(9f);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(Color.parseColor("#2196F3"));
        dataSet.setFillAlpha(30);

        LineData lineData = new LineData(dataSet);
        chartDailyBalance.setData(lineData);

        XAxis xAxis = chartDailyBalance.getXAxis();
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int index = (int) value;
                if (index >= 0 && index < dateLabels.size()) {
                    return dateLabels.get(index);
                }
                return "";
            }
        });
        xAxis.setLabelCount(Math.min(dateLabels.size(), 10));

        chartDailyBalance.invalidate();
    }

    // ---------------- Current Balance Display ---------------- //
    private void updateCurrentBalance(List<Transaction> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            tvCurrentBalance.setText("Current Balance: ₹ 0.00");
            return;
        }

        float balance = 0f;
        for (Transaction t : transactions) {
            if ("INCOME".equalsIgnoreCase(t.type)) {
                balance += (float) t.amount;
            } else if ("EXPENSE".equalsIgnoreCase(t.type)) {
                balance -= (float) t.amount;
            }
        }

        tvCurrentBalance.setText("Current Balance: ₹ " + String.format("%.2f", balance));

        // Color code based on balance
        if (balance >= 0) {
            tvCurrentBalance.setTextColor(Color.parseColor("#4CAF50"));
        } else {
            tvCurrentBalance.setTextColor(Color.parseColor("#F44336"));
        }
    }
}