package com.saurabh.khatabook.utils;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;

public class Prefs {

    private static final String NAME = "khatabook_prefs";

    // --------- Key helpers ---------

    private static String keyForMonth(int year, int monthZeroBased) {
        // monthZeroBased: 0=Jan .. 11=Dec
        return "salary_" + year + "_" + monthZeroBased;
    }

    // --------- Core set/get for arbitrary month ---------

    public static void setMonthlySalary(Context ctx, int year, int monthZeroBased, double amount) {
        SharedPreferences sp = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE);
        sp.edit().putFloat(keyForMonth(year, monthZeroBased), (float) amount).apply();
    }

    public static double getMonthlySalary(Context ctx, int year, int monthZeroBased) {
        SharedPreferences sp = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE);
        return sp.getFloat(keyForMonth(year, monthZeroBased), 0f);
    }

    // --------- Convenience for current month ---------

    public static void setCurrentMonthSalary(Context ctx, double amount) {
        Calendar c = Calendar.getInstance();
        setMonthlySalary(ctx, c.get(Calendar.YEAR), c.get(Calendar.MONTH), amount);
    }

    public static double getCurrentMonthSalary(Context ctx) {
        Calendar c = Calendar.getInstance();
        return getMonthlySalary(ctx, c.get(Calendar.YEAR), c.get(Calendar.MONTH));
    }

    // --------- Past & upcoming helpers ---------

    public static double getPreviousMonthSalary(Context ctx) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.MONTH, -1);
        return getMonthlySalary(ctx, c.get(Calendar.YEAR), c.get(Calendar.MONTH));
    }

    public static double getNextMonthExpectedSalary(Context ctx) {
        // Simple rule: assume next month salary == this month salary
        // If this month is 0, fallback to last non-zero: previous month
        double current = getCurrentMonthSalary(ctx);
        if (current > 0) return current;

        double previous = getPreviousMonthSalary(ctx);
        return previous;
    }
}
