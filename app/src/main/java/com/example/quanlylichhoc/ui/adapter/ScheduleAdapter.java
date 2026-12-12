package com.example.quanlylichhoc.ui.adapter;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.model.Schedule;

import java.util.ArrayList;
import java.util.List;

/**
 * Hiển thị các buổi học và chuyển tiếp thao tác trên buổi học ra màn hình gọi.
 * Phụ trách: Đào Trung Hiếu.
 */
public class ScheduleAdapter extends RecyclerView.Adapter<ScheduleAdapter.ScheduleViewHolder> {

    private static final String TAG = "ScheduleAdapter";

    private final List<Schedule> schedules = new ArrayList<>();
    private final OnScheduleInteractionListener listener;

    public ScheduleAdapter(OnScheduleInteractionListener listener) {
        this.listener = listener;
    }

    /** Thay thế danh sách hiện tại; danh sách null được xem như danh sách rỗng. */
    public void setData(List<Schedule> schedules) {
        this.schedules.clear();
        if (schedules != null) {
            this.schedules.addAll(schedules);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ScheduleViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_schedule, parent, false);
        return new ScheduleViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ScheduleViewHolder holder, int position) {
        Schedule schedule = schedules.get(position);
        holder.bind(schedule);
    }

    @Override
    public int getItemCount() {
        return schedules.size();
    }

    /** Nhận cả hai thao tác để Fragment tự quyết định cách xử lý buổi học được chọn. */
    public interface OnScheduleInteractionListener {
        void onScheduleClick(Schedule schedule);

        void onScheduleLongClick(Schedule schedule);
    }

    class ScheduleViewHolder extends RecyclerView.ViewHolder {

        private final View subjectColorDot;
        private final TextView subjectName;
        private final TextView startTime;
        private final TextView endTime;
        private final TextView room;
        private Schedule schedule;

        ScheduleViewHolder(@NonNull View itemView) {
            super(itemView);
            subjectColorDot = itemView.findViewById(R.id.view_schedule_subject_color);
            subjectName = itemView.findViewById(R.id.tv_schedule_subject);
            startTime = itemView.findViewById(R.id.tv_schedule_start_time);
            endTime = itemView.findViewById(R.id.tv_schedule_end_time);
            room = itemView.findViewById(R.id.tv_schedule_room);

            itemView.setOnClickListener(view -> {
                if (listener != null && schedule != null
                        && getBindingAdapterPosition() != RecyclerView.NO_POSITION) {
                    listener.onScheduleClick(schedule);
                }
            });
            itemView.setOnLongClickListener(view -> {
                if (listener == null || schedule == null
                        || getBindingAdapterPosition() == RecyclerView.NO_POSITION) {
                    return false;
                }
                listener.onScheduleLongClick(schedule);
                return true;
            });
        }

        void bind(Schedule schedule) {
            this.schedule = schedule;
            subjectName.setText(schedule == null ? null : schedule.getSubjectName());
            startTime.setText(schedule == null ? null : schedule.getStartTime());
            endTime.setText(schedule == null ? null : schedule.getEndTime());
            room.setText(schedule == null ? null : schedule.getRoom());

            int color = resolveSubjectColor(itemView.getContext(),
                    schedule == null ? null : schedule.getSubjectColor());
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(color);
            subjectColorDot.setBackground(dot);
        }
    }

    private int resolveSubjectColor(Context context, String subjectColor) {
        int fallbackColor = context.getColor(R.color.brand_primary);
        if (subjectColor == null || subjectColor.trim().isEmpty()) {
            return fallbackColor;
        }
        try {
            return Color.parseColor(subjectColor);
        } catch (IllegalArgumentException exception) {
            Log.w(TAG, "Invalid subject color; using the primary color instead.", exception);
            return fallbackColor;
        }
    }
}
