package com.example.quanlylichhoc.ui.fragment;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.dao.AssignmentDao;
import com.example.quanlylichhoc.data.dao.ScheduleDao;
import com.example.quanlylichhoc.data.model.Schedule;
import com.example.quanlylichhoc.ui.activity.MainActivity;
import com.example.quanlylichhoc.ui.adapter.ScheduleAdapter;
import com.example.quanlylichhoc.util.DateTimeUtils;

import java.util.List;

/**
 * Tab "Hôm nay": các buổi học của hôm nay + số deadline còn lại (màn hình ở slide 1).
 *
 * Phụ trách: Đào Trung Hiếu
 */
public class TodayFragment extends Fragment {

    private TextView tvDate;
    private TextView tvSummary;
    private TextView tvEmpty;
    private RecyclerView rvSchedules;

    private ScheduleDao scheduleDao;
    private AssignmentDao assignmentDao;
    private ScheduleAdapter scheduleAdapter;

    public TodayFragment() {
        super(R.layout.fragment_today);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tvDate = view.findViewById(R.id.tv_today_date);
        tvSummary = view.findViewById(R.id.tv_today_summary);
        tvEmpty = view.findViewById(R.id.tv_empty);
        rvSchedules = view.findViewById(R.id.rv_today_schedules);
        rvSchedules.setLayoutManager(new LinearLayoutManager(requireContext()));

        scheduleDao = new ScheduleDao(requireContext());
        assignmentDao = new AssignmentDao(requireContext());

        scheduleAdapter = new ScheduleAdapter(new ScheduleAdapter.OnScheduleInteractionListener() {
            @Override
            public void onScheduleClick(Schedule schedule) {
                ScheduleActionHelper.openEditor(TodayFragment.this, schedule);
            }

            @Override
            public void onScheduleLongClick(Schedule schedule) {
                // Adapter đã vào chế độ chọn và đánh dấu buổi học được nhấn giữ.
            }

            @Override
            public void onSelectionChanged(boolean selectionMode, int selectedCount,
                                           int totalCount, boolean allSelected) {
                updateSelectionActions(selectionMode, selectedCount, totalCount, allSelected);
            }
        });
        rvSchedules.setAdapter(scheduleAdapter);
    }

    /** Tải lại dữ liệu mỗi lần quay lại màn hình (vd sau khi thêm môn học xong). */
    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        List<Schedule> todaySchedules = scheduleDao.getByDay(DateTimeUtils.getTodayDayOfWeek());
        int pendingCount = assignmentDao.getPending().size();
        boolean isEmpty = todaySchedules.isEmpty();

        tvDate.setText(DateTimeUtils.getTodayHeader());
        tvSummary.setText(getString(R.string.today_summary, todaySchedules.size(), pendingCount));
        tvEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rvSchedules.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        scheduleAdapter.setData(todaySchedules);
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setTabHasContent(
                    R.id.nav_today, !todaySchedules.isEmpty());
        }
    }

    private void updateSelectionActions(boolean selectionMode, int selectedCount,
                                        int totalCount, boolean allSelected) {
        if (!(getActivity() instanceof MainActivity)) {
            return;
        }
        MainActivity activity = (MainActivity) getActivity();
        if (!selectionMode) {
            activity.hideSelectionActions();
            return;
        }
        activity.showSelectionActions(selectedCount, totalCount, allSelected,
                new MainActivity.SelectionActionsListener() {
                    @Override
                    public void onSelectAll(boolean selected) {
                        scheduleAdapter.setAllSelected(selected);
                    }

                    @Override
                    public void onDeleteSelected() {
                        ScheduleActionHelper.showBulkDeleteConfirmation(
                                TodayFragment.this, scheduleAdapter.getSelectedSchedules(),
                                scheduleDao, () -> {
                                    scheduleAdapter.setSelectionMode(false);
                                    loadData();
                                });
                    }

                    @Override
                    public void onCancelSelection() {
                        scheduleAdapter.setSelectionMode(false);
                    }
                });
    }
}
