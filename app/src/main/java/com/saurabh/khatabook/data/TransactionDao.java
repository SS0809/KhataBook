package com.saurabh.khatabook.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface TransactionDao {

    @Insert
    long insert(Transaction t);

    @Update
    void update(Transaction t);

    @Delete
    void delete(Transaction t);

    @Query("SELECT * FROM transactions ORDER BY dateTimeMillis DESC")
    LiveData<List<Transaction>> getAll();

    @Query("SELECT EXISTS(SELECT 1 FROM transactions WHERE title = :title AND amount = :amount AND type = :type AND dateTimeMillis = :dateTimeMillis LIMIT 1)")
    boolean transactionExists(String title, double amount, String type, long dateTimeMillis);
    @Query("SELECT * FROM transactions " +
            "WHERE dateTimeMillis BETWEEN :start AND :end " +
            "ORDER BY dateTimeMillis DESC")
    LiveData<List<Transaction>> getBetween(long start, long end);

    @Query("SELECT SUM(amount) FROM transactions " +
            "WHERE type = :type AND dateTimeMillis BETWEEN :start AND :end")
    LiveData<Double> getTotalByType(String type, long start, long end);
}
