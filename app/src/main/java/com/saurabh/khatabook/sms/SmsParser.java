package com.saurabh.khatabook.sms;

import com.saurabh.khatabook.data.Transaction;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SmsParser {

    private static final Pattern AMOUNT_PATTERN =
            Pattern.compile("(?i)(rs\\.?|inr\\.?|₹)\\s*([0-9,]+\\.?[0-9]*)");

    public static Transaction parse(String body, String sender) {
        String lower = body.toLowerCase();

        // Debit keywords
        boolean isDebit = lower.contains("debited")
                || lower.contains("spent")
                || lower.contains("purchase")
                || lower.contains("withdrawn");

        // Credit keywords (more generous now)
        boolean isCredit = lower.contains("credited")
                || lower.contains("received")
                || lower.contains("deposited")
                || lower.contains("salary")
                || lower.contains("cr ")
                || lower.contains(" cr.");

        // If neither looks like money movement, ignore
        if (!isDebit && !isCredit) return null;

        Matcher m = AMOUNT_PATTERN.matcher(body);
        if (!m.find()) return null;

        String amtStr = m.group(2).replace(",", "");
        double amount;
        try {
            amount = Double.parseDouble(amtStr);
        } catch (NumberFormatException e) {
            return null;
        }

        Transaction t = new Transaction();
        t.amount = amount;
        t.type = isDebit ? "EXPENSE" : "INCOME";
        t.categoryId = isDebit ? "GENERAL_EXPENSE" : "GENERAL_INCOME";
        t.title = sender;
        t.dateTimeMillis = System.currentTimeMillis();
        t.notes = body;

        return t;
    }
}
