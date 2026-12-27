package com.example.quanlylichhoc.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.model.Exam;
import com.example.quanlylichhoc.util.DateTimeUtils;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Adapter hiển thị danh sách lịch thi trong tab Deadline.
 *
 * Phụ trách: Nguyễn Thế Vỹ
 */
public class ExamAdapter extends RecyclerView.Adapter<ExamAdapter.ExamViewHolder> {

    public interface OnExamActionListener {
        void onItemClick(Exam exam);

        default void onSelectionChanged(boolean selectionMode, int selectedCount,
                                        int totalCount, boolean allSelected) {
        }
    }

    private final List<Exam> items = new ArrayList<>();
    private final OnExamActionListener listener;
    private final boolean highlightItems;
    private final Set<Long> selectedIds = new HashSet<>();
    private boolean selectionMode;

    public ExamAdapter(OnExamActionListener listener) {
        this(listener, false);
    }

    public ExamAdapter(OnExamActionListener listener, boolean highlightItems) {
        this.listener = listener;
        this.highlightItems = highlightItems;
    }

    /** Cập nhật danh sách lịch thi và vẽ lại RecyclerView. */
    public void setData(List<Exam> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        Set<Long> visibleIds = new HashSet<>();
        for (Exam item : items) {
            visibleIds.add(item.getId());
        }
        selectedIds.retainAll(visibleIds);
        notifyDataSetChanged();
        notifySelectionChanged();
    }

    public void setSelectionMode(boolean enabled) {
        if (selectionMode == enabled) {
            return;
        }
        selectionMode = enabled;
        if (!enabled) {
            selectedIds.clear();
        }
        notifyDataSetChanged();
        notifySelectionChanged();
    }

    public void setAllSelected(boolean selected) {
        selectedIds.clear();
        if (selected) {
            for (Exam item : items) {
                selectedIds.add(item.getId());
            }
        }
        notifyDataSetChanged();
        notifySelectionChanged();
    }

    public List<Exam> getSelectedExams() {
        List<Exam> selected = new ArrayList<>();
        for (Exam item : items) {
            if (selectedIds.contains(item.getId())) {
                selected.add(item);
            }
        }
        return selected;
    }

    @NonNull
    @Override
    public ExamViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_exam, parent, false);
        return new ExamViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ExamViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class ExamViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvSubject;
        private final TextView tvType;
        private final TextView tvDateTime;
        private final TextView tvRoom;
        private final MaterialCheckBox cbSelect;

        ExamViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSubject = itemView.findViewById(R.id.tv_exam_subject);
            tvType = itemView.findViewById(R.id.tv_exam_type);
            tvDateTime = itemView.findViewById(R.id.tv_exam_datetime);
            tvRoom = itemView.findViewById(R.id.tv_exam_room);
            cbSelect = itemView.findViewById(R.id.cb_exam_select);
        }

        void bind(Exam item) {
            if (itemView instanceof MaterialCardView) {
                int backgroundColor = highlightItems
                        ? R.color.exam_highlight : R.color.white;
                ((MaterialCardView) itemView).setCardBackgroundColor(
                        itemView.getContext().getColor(backgroundColor));
            }
            cbSelect.setOnCheckedChangeListener(null);
            cbSelect.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
            cbSelect.setChecked(selectedIds.contains(item.getId()));
            cbSelect.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (selectionMode && selectedIds.contains(item.getId()) != isChecked) {
                    toggleSelection(item.getId());
                }
            });
            tvSubject.setText(item.getSubjectName() != null ? item.getSubjectName() : "");

            // Hiển thị loại kỳ thi (vd: Giữa kỳ, Cuối kỳ); nếu trống thì ẩn bớt để gọn giao diện
            if (item.getExamType() != null && !item.getExamType().trim().isEmpty()) {
                tvType.setVisibility(View.VISIBLE);
                tvType.setText(item.getExamType().trim());
            } else {
                tvType.setVisibility(View.GONE);
            }

            tvDateTime.setText(formatExamDateTime(item.getExamDate(), item.getExamTime()));

            String room = (item.getRoom() != null && !item.getRoom().trim().isEmpty())
                    ? item.getRoom().trim()
                    : "Chưa cập nhật";
            tvRoom.setText("Phòng: " + room);

            itemView.setOnClickListener(v -> {
                if (selectionMode) {
                    toggleSelection(item.getId());
                } else if (listener != null) {
                    listener.onItemClick(item);
                }
            });
            itemView.setOnLongClickListener(v -> {
                if (!selectionMode) {
                    selectionMode = true;
                    selectedIds.add(item.getId());
                    notifyDataSetChanged();
                    notifySelectionChanged();
                }
                return true;
            });
        }

        /** Định dạng ngày ("yyyy-MM-dd") + giờ ("HH:mm") sang dạng dễ đọc cho người dùng. */
        private String formatExamDateTime(String rawDate, String rawTime) {
            Calendar cal = DateTimeUtils.parse(rawDate, DateTimeUtils.PATTERN_DATE);
            String dateText = (cal != null)
                    ? DateTimeUtils.format(cal, "dd/MM/yyyy")
                    : (rawDate != null ? rawDate : "");

            String timeText = (rawTime != null && !rawTime.trim().isEmpty())
                    ? rawTime.trim()
                    : "";

            if (!dateText.isEmpty() && !timeText.isEmpty()) {
                return dateText + " • " + timeText;
            }
            return !dateText.isEmpty() ? dateText : timeText;
        }
    }

    private void toggleSelection(long id) {
        if (!selectionMode) {
            return;
        }
        if (!selectedIds.add(id)) {
            selectedIds.remove(id);
        }
        notifyDataSetChanged();
        notifySelectionChanged();
    }

    private void notifySelectionChanged() {
        if (listener != null) {
            int selectedCount = getSelectedExams().size();
            listener.onSelectionChanged(selectionMode, selectedCount, items.size(),
                    !items.isEmpty() && selectedCount == items.size());
        }
    }
}