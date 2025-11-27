package com.saurabh.khatabook;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Toast;


import com.saurabh.khatabook.data.AppDatabase;
import com.saurabh.khatabook.data.Transaction;

import java.util.concurrent.Executors;

public class AddTransactionActivity extends AppCompatActivity {

    private EditText etTitle, etAmount;
    private RadioGroup rgType;
    private Button btnSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        etTitle  = findViewById(R.id.etTitle);
        etAmount = findViewById(R.id.etAmount);
        rgType   = findViewById(R.id.rgType);
        btnSave  = findViewById(R.id.btnSave);

        btnSave.setOnClickListener(v -> saveTransaction());
    }

    private void saveTransaction() {
        String title  = etTitle.getText().toString().trim();
        String amountStr = etAmount.getText().toString().trim();

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(amountStr)) {
            Toast.makeText(this, "Enter title and amount", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount = Double.parseDouble(amountStr);
        String type = (rgType.getCheckedRadioButtonId() == R.id.rbExpense)
                ? "EXPENSE" : "INCOME";

        Transaction t = new Transaction();
        t.title = title;
        t.amount = amount;
        t.type = type;
        t.categoryId = type.equals("EXPENSE") ? "GENERAL_EXPENSE" : "GENERAL_INCOME";
        t.dateTimeMillis = System.currentTimeMillis();
        t.notes = null;

        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase.getInstance(getApplicationContext())
                    .transactionDao()
                    .insert(t);
            runOnUiThread(this::finish);
        });
    }
}
