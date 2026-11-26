package com.example.personalexpensetracker.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.models.Expense;
import com.example.personalexpensetracker.utils.CategoryUtils;
import com.example.personalexpensetracker.utils.CurrencyUtils;
import com.example.personalexpensetracker.utils.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder> {

    public interface OnExpenseActionListener {
        void onEdit(Expense expense);

        void onDelete(Expense expense);
    }

    private final List<Expense> expenses = new ArrayList<>();
    private final OnExpenseActionListener listener;

    public ExpenseAdapter(OnExpenseActionListener listener) {
        this.listener = listener;
        setHasStableIds(true);
    }

    public void setExpenses(List<Expense> newExpenses) {
        expenses.clear();
        if (newExpenses != null) {
            expenses.addAll(newExpenses);
        }
        notifyDataSetChanged();
    }

    @Override
    public long getItemId(int position) {
        return expenses.get(position).getExpenseId();
    }

    @NonNull
    @Override
    public ExpenseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_expense, parent, false);
        return new ExpenseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ExpenseViewHolder holder, int position) {
        Expense expense = expenses.get(position);
        Context context = holder.itemView.getContext();
        int categoryColor = CategoryUtils.color(context, expense.getCategory());

        holder.icon.setImageResource(CategoryUtils.iconRes(expense.getCategory()));
        ImageViewCompat.setImageTintList(holder.icon, ColorStateList.valueOf(categoryColor));
        holder.icon.setBackgroundTintList(ColorStateList.valueOf(
                ColorUtils.setAlphaComponent(categoryColor, 46)));
        holder.icon.setContentDescription(expense.getCategory());

        holder.categoryName.setText(expense.getCategory());
        holder.amount.setText(CurrencyUtils.format(expense.getAmount()));

        if (expense.getNote() == null || expense.getNote().trim().isEmpty()) {
            holder.note.setText(R.string.no_note);
            holder.note.setTextColor(ContextCompat.getColor(context, R.color.text_muted));
            holder.note.setTypeface(null, Typeface.ITALIC);
        } else {
            holder.note.setText(expense.getNote().trim());
            holder.note.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
            holder.note.setTypeface(null, Typeface.NORMAL);
        }

        holder.paymentMode.setText(expense.getPaymentMode());
        holder.paymentMode.setTextColor(paymentModeColor(context, expense.getPaymentMode()));
        holder.dateTime.setText(DateUtils.toDisplayDateTime(
                expense.getExpenseDate(), expense.getExpenseTime()));

        holder.editButton.setOnClickListener(v -> {
            int adapterPosition = holder.getBindingAdapterPosition();
            if (adapterPosition != RecyclerView.NO_POSITION && listener != null) {
                listener.onEdit(expenses.get(adapterPosition));
            }
        });

        holder.deleteButton.setOnClickListener(v -> {
            int adapterPosition = holder.getBindingAdapterPosition();
            if (adapterPosition != RecyclerView.NO_POSITION && listener != null) {
                listener.onDelete(expenses.get(adapterPosition));
            }
        });
    }

    @Override
    public int getItemCount() {
        return expenses.size();
    }

    private int paymentModeColor(Context context, String paymentMode) {
        if ("Cash".equals(paymentMode)) {
            return ContextCompat.getColor(context, R.color.success);
        } else if ("Card".equals(paymentMode)) {
            return ContextCompat.getColor(context, R.color.teal);
        }
        return ContextCompat.getColor(context, R.color.accent);
    }

    static class ExpenseViewHolder extends RecyclerView.ViewHolder {

        final ImageView icon;
        final TextView categoryName;
        final TextView amount;
        final TextView note;
        final TextView paymentMode;
        final TextView dateTime;
        final ImageButton editButton;
        final ImageButton deleteButton;

        ExpenseViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.ivCategoryIcon);
            categoryName = itemView.findViewById(R.id.tvCategoryName);
            amount = itemView.findViewById(R.id.tvExpenseAmount);
            note = itemView.findViewById(R.id.tvExpenseNote);
            paymentMode = itemView.findViewById(R.id.tvPaymentMode);
            dateTime = itemView.findViewById(R.id.tvExpenseDateTime);
            editButton = itemView.findViewById(R.id.btnEditExpense);
            deleteButton = itemView.findViewById(R.id.btnDeleteExpense);
        }
    }
}
