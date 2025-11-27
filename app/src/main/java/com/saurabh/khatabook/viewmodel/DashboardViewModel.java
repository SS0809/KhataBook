// DashboardViewModel.java
package com.saurabh.khatabook.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.saurabh.khatabook.data.AppDatabase;
import com.saurabh.khatabook.data.Transaction;
import com.saurabh.khatabook.data.TransactionDao;
import com.saurabh.khatabook.utils.DateUtils;

import java.util.List;

public class DashboardViewModel extends AndroidViewModel {

    private final TransactionDao transactionDao;

    private final MediatorLiveData<List<Transaction>> monthTransactions =
            new MediatorLiveData<>();
    private final MediatorLiveData<Double> totalExpense = new MediatorLiveData<>();
    private final MediatorLiveData<Double> totalIncome  = new MediatorLiveData<>();

    private LiveData<List<Transaction>> currentTxSource;
    private LiveData<Double> currentExpenseSource;
    private LiveData<Double> currentIncomeSource;

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        AppDatabase db = AppDatabase.getInstance(application);
        transactionDao = db.transactionDao();
        // default: current month
        setMonth(System.currentTimeMillis());
    }

    public void setMonth(long anyDayInMonthMillis) {
        long start = DateUtils.getMonthStartMillis(anyDayInMonthMillis);
        long end   = DateUtils.getMonthEndMillis(anyDayInMonthMillis);

        // Remove old sources
        if (currentTxSource != null) monthTransactions.removeSource(currentTxSource);
        if (currentExpenseSource != null) totalExpense.removeSource(currentExpenseSource);
        if (currentIncomeSource != null) totalIncome.removeSource(currentIncomeSource);

        currentTxSource = transactionDao.getBetween(start, end);
        currentExpenseSource =
                transactionDao.getTotalByType("EXPENSE", start, end);
        currentIncomeSource =
                transactionDao.getTotalByType("INCOME", start, end);

        monthTransactions.addSource(currentTxSource, monthTransactions::setValue);
        totalExpense.addSource(currentExpenseSource,
                v -> totalExpense.setValue(v == null ? 0.0 : v));
        totalIncome.addSource(currentIncomeSource,
                v -> totalIncome.setValue(v == null ? 0.0 : v));
    }

    public LiveData<List<Transaction>> getAllTransactions() {
        return monthTransactions;
    }

    public LiveData<Double> getTotalExpense() {
        return totalExpense;
    }

    public LiveData<Double> getTotalIncome() {
        return totalIncome;
    }
}
