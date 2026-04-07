package com.example.expensetracker;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    ArrayList<TransactionModel> list;

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvAmount, tvCategory;
        TextView tvDate;

        public ViewHolder(View itemView) {
            super(itemView);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvDate = itemView.findViewById(R.id.tvDate);
        }
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        TransactionModel model = list.get(position);

        holder.tvDate.setText(model.getDate());
        holder.tvAmount.setText("₹" + model.getAmount());

// Merge type + category
        holder.tvCategory.setText(
                model.getType() + " • " + model.getCategory()
        );

// Dynamic color for amount
        if (model.getType().equalsIgnoreCase("Income")) {
            holder.tvAmount.setTextColor(android.graphics.Color.parseColor("#2E7D32")); // Green
        } else {
            holder.tvAmount.setTextColor(android.graphics.Color.parseColor("#C62828")); // Red
        }
        holder.itemView.setOnClickListener(v -> {
            listener.onItemClick(list.get(position));
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }
    public interface OnItemClickListener {
        void onItemClick(TransactionModel model);
    }

    OnItemClickListener listener;

    public TransactionAdapter(ArrayList<TransactionModel> list, OnItemClickListener listener) {
        this.list = list;
        this.listener = listener;
    }
}