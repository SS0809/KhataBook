package com.saurabh.khatabook.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "transactions")
public class Transaction {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String title;

    public double amount;

    @NonNull
    public String type;  // "EXPENSE" or "INCOME"

    @NonNull
    public String categoryId;

    public long dateTimeMillis;

    @Nullable
    public String notes;
}
