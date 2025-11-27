package com.saurabh.khatabook.sms;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;

import com.saurabh.khatabook.data.AppDatabase;
import com.saurabh.khatabook.data.Transaction;
import com.saurabh.khatabook.utils.Prefs;

import java.util.Calendar;
import java.util.concurrent.Executors;

public class SmsReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Bundle bundle = intent.getExtras();
        if (bundle == null) return;

        Object[] pdus = (Object[]) bundle.get("pdus");
        if (pdus == null) return;

        for (Object pdu : pdus) {
            SmsMessage sms = SmsMessage.createFromPdu((byte[]) pdu);
            String body   = sms.getMessageBody();
            String sender = sms.getDisplayOriginatingAddress();

            Transaction t = SmsParser.parse(body, sender);
            if (t != null) {

                // 1) Save transaction to DB (as before)
                Executors.newSingleThreadExecutor().execute(() ->
                        AppDatabase.getInstance(context)
                                .transactionDao()
                                .insert(t));

                // 2) Auto-set monthly salary for credit between 37k and 40k
                if ("INCOME".equalsIgnoreCase(t.type)
                        && t.amount >= 37000.0
                        && t.amount <= 40000.0) {

                    Calendar cal = Calendar.getInstance();
                    cal.setTimeInMillis(t.dateTimeMillis);

                    Prefs.setMonthlySalary(
                            context,
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            t.amount
                    );
                }

            }
        }
    }
}
