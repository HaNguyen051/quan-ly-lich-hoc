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

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Adapter hiển thị danh sách lịch thi trong tab Deadline.
 *
 * Phụ trách: Nguyễn Thế Vỹ
 */
public class ExamAdapter extends RecyclerView.Adapter<ExamAdapter.ExamViewHolder> {

    public interface OnExamActionListener {
        void onItemClick(Exam exam);
    }

    private final List<Exam> items = new ArrayList<>();
    private final OnExamActionListener listener;

    public ExamAdapter(OnExamActionListener listener) {
        this.listener = listener;
    }

    /** Cập nhật danh sách lịch thi và vẽ lại RecyclerView. */
    public void setData(List<Exam> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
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

        ExamViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSubject = itemView.findViewById(R.id.tv_exam_subject);
            tvType = itemView.findViewById(R.id.tv_exam_type);
            tvDateTime = itemView.findViewById(R.id.tv_exam_datetime);
            tvRoom = itemView.findViewById(R.id.tv_exam_room);
        }

        void bind(Exam item) {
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

            // Bắt sự kiện bấm vào dòng lịch thi (sẽ dùng để mở form sửa ở bước form)
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(item);
                }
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
}