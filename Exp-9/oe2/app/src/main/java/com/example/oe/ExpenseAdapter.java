package com.example.oe;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ViewHolder> {

    ArrayList<Expense> list;

    public ExpenseAdapter(ArrayList<Expense> list) {
        this.list = list;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        TextView title, amount;

        public ViewHolder(View itemView) {
            super(itemView);

            title = itemView.findViewById(android.R.id.text1);
            amount = itemView.findViewById(android.R.id.text2);
        }
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(android.R.layout.simple_list_item_2, parent, false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {

        Expense e = list.get(position);

        holder.title.setText(e.title + " (" + e.type + ")");
        holder.amount.setText("₹" + e.amount + "  |  " + e.date);

        if ("Income".equals(e.type)) {
            holder.amount.setTextColor(Color.parseColor("#4CAF50")); // Green
        } else {
            holder.amount.setTextColor(Color.RED);
        }
    }

    @Override
    public int getItemCount() {
        return list.size();
    }
}