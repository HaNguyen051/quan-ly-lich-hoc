package com.example.quanlylichhoc.ui.adapter;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.model.Assignment;
import com.example.quanlylichhoc.util.DateTimeUtils;
import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Adapter hiển thị danh sách bài tập (deadline) trong tab Deadline.
 *
 * Phụ trách: Nguyễn Thế Vỹ
 */
public class AssignmentAdapter extends RecyclerView.Adapter<AssignmentAdapter.AssignmentViewHolder> {

    public interface OnAssignmentActionListener {
        void onCheckedChanged(Assignment assignment, boolean isChecked);
        void onItemClick(Assignment assignment);
    }

    private final List<Assignment> items = new ArrayList<>();
    private final OnAssignmentActionListener listener;

    public AssignmentAdapter(OnAssignmentActionListener listener) {
        this.listener = listener;
    }

    public void setData(List<Assignment> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AssignmentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_assignment, parent, false);
        return new AssignmentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AssignmentViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class AssignmentViewHolder extends RecyclerView.ViewHolder {

        private final MaterialCheckBox cbDone;
        private final TextView tvTitle;
        private final TextView tvSubject;
        private final TextView tvDeadline;
        private final TextView tvRemaining;

        AssignmentViewHolder(@NonNull View itemView) {
            super(itemView);
            cbDone = itemView.findViewById(R.id.cb_assignment_done);
            tvTitle = itemView.findViewById(R.id.tv_assignment_title);
            tvSubject = itemView.findViewById(R.id.tv_assignment_subject);
            tvDeadline = itemView.findViewById(R.id.tv_assignment_deadline);
            tvRemaining = itemView.findViewById(R.id.tv_assignment_remaining);
        }

        void bind(Assignment item) {
            tvTitle.setText(item.getTitle());
            tvSubject.setText(item.getSubjectName() != null ? item.getSubjectName() : "");
            tvDeadline.setText(formatDeadlineDisplay(item.getDeadline()));

            // Tránh kích hoạt listener cũ khi RecyclerView tái sử dụng ViewHolder
            cbDone.setOnCheckedChangeListener(null);
            cbDone.setChecked(item.isDone());
            applyDoneStyle(item.isDone());
            tvRemaining.setText(buildRemainingText(item));

            cbDone.setOnCheckedChangeListener((buttonView, isChecked) -> {
                applyDoneStyle(isChecked);
                if (listener != null) {
                    listener.onCheckedChanged(item, isChecked);
                }
            });

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(item);
                }
            });
        }

        private void applyDoneStyle(boolean isDone) {
            if (isDone) {
                tvTitle.setPaintFlags(tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                tvTitle.setAlpha(0.6f);
            } else {
                tvTitle.setPaintFlags(tvTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
                tvTitle.setAlpha(1.0f);
            }
        }

        private String formatDeadlineDisplay(String rawDeadline) {
            Calendar cal = DateTimeUtils.parse(rawDeadline, DateTimeUtils.PATTERN_DATE_TIME);
            if (cal == null) {
                return rawDeadline != null ? rawDeadline : "";
            }
            return "Hạn: " + DateTimeUtils.format(cal, "dd/MM/yyyy HH:mm");
        }

        private String buildRemainingText(Assignment item) {
            if (item.isDone()) {
                return "Đã xong";
            }
            Calendar target = DateTimeUtils.parse(item.getDeadline(), DateTimeUtils.PATTERN_DATE_TIME);
            if (target == null) {
                return "";
            }
            long diffMillis = target.getTimeInMillis() - System.currentTimeMillis();
            if (diffMillis < 0) {
                return "Quá hạn";
            }
            long days = TimeUnit.MILLISECONDS.toDays(diffMillis);
            if (days == 0) {
                long hours = TimeUnit.MILLISECONDS.toHours(diffMillis);
                return hours > 0 ? "Còn " + hours + " giờ" : "Sắp hết hạn";
            }
            return "Còn " + days + " ngày";
        }
    }
}