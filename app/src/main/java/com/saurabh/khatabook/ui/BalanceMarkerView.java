package com.saurabh.khatabook.ui;

import android.content.Context;
import android.widget.TextView;

import com.github.mikephil.charting.components.MarkerView;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.utils.MPPointF;
import com.saurabh.khatabook.R;

public class BalanceMarkerView extends MarkerView {

    private final TextView tvBalance;

    public BalanceMarkerView(Context context) {
        super(context, R.layout.marker_balance);
        tvBalance = findViewById(R.id.tvBalance);
    }

    // Use this method signature (no @Override annotation)
    public void refreshContent(Entry e, Highlight highlight) {
        tvBalance.setText("Balance: ₹ " + String.format("%.2f", e.getY()));
        super.refreshContent(e, highlight);
    }

    @Override
    public MPPointF getOffset() {
        // Center horizontally, above the point
        return new MPPointF(-(getWidth() / 2f), -getHeight() - 10f);
    }
}
