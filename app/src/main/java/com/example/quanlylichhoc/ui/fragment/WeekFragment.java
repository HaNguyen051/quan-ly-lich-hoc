package com.example.quanlylichhoc.ui.fragment;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.dao.ScheduleDao;
import com.example.quanlylichhoc.util.DateTimeUtils;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

/**
 * Tab "Tuần": thời khóa biểu theo từng thứ T2 ... CN (màn hình 1 ở slide 9).
 * Nút + để mở màn Thêm môn học.
 *
 * Phụ trách: Đào Trung Hiếu
 */
public class WeekFragment extends Fragment {

    private RecyclerView rvSchedules;
    private ScheduleDao scheduleDao;

    /** Thứ đang chọn, mặc định là hôm nay. */
    private int selectedDay = DateTimeUtils.getTodayDayOfWeek();

    public WeekFragment() {
        super(R.layout.fragment_week);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        scheduleDao = new ScheduleDao(requireContext());

        rvSchedules = view.findViewById(R.id.rv_week_schedules);
        rvSchedules.setLayoutManager(new LinearLayoutManager(requireContext()));

        FloatingActionButton fabAdd = view.findViewById(R.id.fab_add_subject);
        fabAdd.setOnClickListener(v -> {
            // TODO (Hiếu): mở màn Thêm môn học
            //  startActivity(new Intent(requireContext(), AddEditSubjectActivity.class));
        });

        // TODO (Hiếu):
        //  - Tạo thanh chọn thứ T2..CN trong layout_day_selector (dùng DateTimeUtils.WEEK_DAYS
        //    và DateTimeUtils.getShortDayLabel), bấm vào thứ nào thì gán selectedDay rồi loadData()
        //  - Bấm vào 1 buổi học -> mở màn Sửa; nhấn giữ -> hỏi xóa
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        // TODO (Hiếu): adapter.setData(scheduleDao.getByDay(selectedDay));
    }
}
