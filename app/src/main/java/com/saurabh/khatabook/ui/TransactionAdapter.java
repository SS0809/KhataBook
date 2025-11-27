package com.saurabh.khatabook.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.saurabh.khatabook.R;
import com.saurabh.khatabook.data.Transaction;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TransactionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_HEADER = 0;
    private static final int VIEW_TYPE_ITEM = 1;

    private List<Object> items = new ArrayList<>();
    private Map<String, Boolean> expandedDays = new HashMap<>();

    public void submitList(List<Transaction> transactions) {
        items.clear();

        // Group transactions by day
        Map<String, List<Transaction>> grouped = new HashMap<>();
        SimpleDateFormat dayFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

        for (Transaction t : transactions) {
            String day = dayFormat.format(new Date(t.dateTimeMillis));
            if (!grouped.containsKey(day)) {
                grouped.put(day, new ArrayList<>());
            }
            grouped.get(day).add(t);
        }

        // Sort days and create item list
        List<String> sortedDays = new ArrayList<>(grouped.keySet());
        sortedDays.sort((d1, d2) -> {
            try {
                Date date1 = dayFormat.parse(d1);
                Date date2 = dayFormat.parse(d2);
                return date2.compareTo(date1); // Descending order
            } catch (Exception e) {
                return 0;
            }
        });

        for (String day : sortedDays) {
            DayHeader header = new DayHeader(day, grouped.get(day));
            items.add(header);

            // Add transactions if expanded
            if (expandedDays.getOrDefault(day, false)) {
                items.addAll(grouped.get(day));
            }
        }

        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position) instanceof DayHeader ? VIEW_TYPE_HEADER : VIEW_TYPE_ITEM;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_HEADER) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_day_header, parent, false);
            return new HeaderViewHolder(v);
        } else {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_transaction, parent, false);
            return new TransactionViewHolder(v);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof HeaderViewHolder) {
            DayHeader header = (DayHeader) items.get(position);
            ((HeaderViewHolder) holder).bind(header, expandedDays.getOrDefault(header.day, false));
        } else {
            Transaction transaction = (Transaction) items.get(position);
            ((TransactionViewHolder) holder).bind(transaction);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    // Header ViewHolder
    class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView tvDay, tvCount, tvTotal;

        public HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDay = itemView.findViewById(R.id.tvDay);
            tvCount = itemView.findViewById(R.id.tvCount);
            tvTotal = itemView.findViewById(R.id.tvTotal);
        }

        void bind(DayHeader header, boolean isExpanded) {
            tvDay.setText(header.day);
            tvCount.setText(header.transactions.size() + " transactions");

            // Calculate total
            double total = 0;
            for (Transaction t : header.transactions) {
                if ("credit".equalsIgnoreCase(t.type)) {
                    total += t.amount;
                } else {
                    total -= t.amount;
                }
            }
            tvTotal.setText("₹ " + String.format("%.2f", Math.abs(total)));

            // Toggle expand/collapse on click
            itemView.setOnClickListener(v -> {
                boolean newState = !expandedDays.getOrDefault(header.day, false);
                expandedDays.put(header.day, newState);

                int position = getAdapterPosition();
                if (newState) {
                    // Expand: insert transactions
                    for (int i = 0; i < header.transactions.size(); i++) {
                        items.add(position + 1 + i, header.transactions.get(i));
                    }
                    notifyItemRangeInserted(position + 1, header.transactions.size());
                } else {
                    // Collapse: remove transactions
                    for (int i = 0; i < header.transactions.size(); i++) {
                        items.remove(position + 1);
                    }
                    notifyItemRangeRemoved(position + 1, header.transactions.size());
                }
            });
        }
    }

    // Transaction ViewHolder
    static class TransactionViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvAmount, tvDate;

        public TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvDate = itemView.findViewById(R.id.tvDate);
        }

        void bind(Transaction t) {
            tvTitle.setText(t.title);
            tvAmount.setText("₹ " + String.format("%.2f", t.amount));

            // Color coding for debit transactions
            if ("debit".equalsIgnoreCase(t.type)) {
                if (t.amount < 500) {
                    tvAmount.setTextColor(0xFF4CAF50); // Green - low amount
                } else if (t.amount < 2000) {
                    tvAmount.setTextColor(0xFFFF9800); // Orange - medium amount
                } else {
                    tvAmount.setTextColor(0xFFF44336); // Red - high amount
                }
            } else {
                tvAmount.setTextColor(0xFF4CAF50); // Green for credit
            }

            SimpleDateFormat fmt = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            tvDate.setText(fmt.format(new Date(t.dateTimeMillis)));
        }
    }

    // Day Header model
    static class DayHeader {
        String day;
        List<Transaction> transactions;

        DayHeader(String day, List<Transaction> transactions) {
            this.day = day;
            this.transactions = transactions;
        }
    }
}