package com.saurabh.khatabook.sms;

import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;

import androidx.core.app.ActivityCompat;

import com.saurabh.khatabook.data.AppDatabase;
import com.saurabh.khatabook.data.Transaction;
import com.saurabh.khatabook.data.TransactionDao;
import com.saurabh.khatabook.utils.Prefs;

import android.Manifest;

import java.util.Calendar;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SmsSyncManager {

    private static double extractAmountFromText(String text) {
        Pattern pattern = Pattern.compile("INR\\s*([\\d,]+(?:\\.\\d{1,2})?)");
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            String amountStr = matcher.group(1).replace(",", "");
            try {
                return Double.parseDouble(amountStr);
            } catch (NumberFormatException e) {
                e.printStackTrace();
            }
        }
        return -1;
    }

    public static void importPastMessages(Context context, long sinceMillis) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.READ_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Uri uri = Uri.parse("content://sms/inbox");
        String[] projection = new String[]{"_id", "address", "body", "date"};
        String selection = "date >= ?";
        String[] selectionArgs = new String[]{String.valueOf(sinceMillis)};
        String sortOrder = "date ASC";

        try (Cursor cursor = context.getContentResolver()
                .query(uri, projection, selection, selectionArgs, sortOrder)) {

            if (cursor == null) return;

            AppDatabase db = AppDatabase.getInstance(context);
            TransactionDao dao = db.transactionDao();

            while (cursor.moveToNext()) {
                String body = cursor.getString(cursor.getColumnIndexOrThrow("body"));
                String address = cursor.getString(cursor.getColumnIndexOrThrow("address"));
                long date = cursor.getLong(cursor.getColumnIndexOrThrow("date"));

                Transaction t = SmsParser.parse(body, address);
                if (t != null) {
                    // use actual SMS date
                    t.dateTimeMillis = date;

                    // Check if transaction already exists (to prevent duplicates)
                    boolean exists = dao.transactionExists(t.title, t.amount, t.type, t.dateTimeMillis);

                    if (!exists) {
                        dao.insert(t);

                        // Salary per month based on SMS date
                        if ("INCOME".equalsIgnoreCase(t.type)
                                && ( (t.amount >= 37000.0 && t.amount <= 40000.0)
                                || (t.notes != null && t.notes.toUpperCase().contains("CAPGEMINI")) )) {

                            // Use amount from notes if it's a Capgemini SMS
                            double amount = t.amount;
                            if (t.notes != null && t.notes.toUpperCase().contains("CAPGEMINI")) {
                                double parsedAmount = extractAmountFromText(t.notes);
                                if (parsedAmount > 0) {
                                    amount = parsedAmount;
                                }
                            }

                            // Extract year/month from transaction timestamp
                            Calendar cal = Calendar.getInstance();
                            cal.setTimeInMillis(t.dateTimeMillis);
                            int year = cal.get(Calendar.YEAR);
                            int month = cal.get(Calendar.MONTH); // 0-based

                            // Save monthly salary
                            Prefs.setMonthlySalary(context, year, month, amount);
                        }
                    }
                }
            }
        }
    }
}