package com.example.quanlylichhoc.ui.fragment;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.dao.ScheduleDao;
import com.example.quanlylichhoc.data.model.Schedule;
import com.example.quanlylichhoc.ui.activity.AddEditSubjectActivity;
import com.example.quanlylichhoc.ui.activity.MainActivity;
import com.example.quanlylichhoc.ui.adapter.ScheduleAdapter;
import com.example.quanlylichhoc.util.DateTimeUtils;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

/**
 * Tab "Tuần": thời khóa biểu theo từng thứ T2 ... CN (màn hình 1 ở slide 9).
 * Nút + để mở màn Thêm môn học.
 *
 * Phụ trách: Đào Trung Hiếu
 */
public class WeekFragment extends Fragment {

    private RecyclerView rvSchedules;
    private LinearLayout daySelector;
    private TextView tvEmpty;
    private ScheduleDao scheduleDao;
    private ScheduleAdapter scheduleAdapter;
    private final List<TextView> dayButtons = new ArrayList<>();

    /** Thứ đang chọn, mặc định là hôm nay. */
    private int selectedDay = DateTimeUtils.getTodayDayOfWeek();

    public WeekFragment() {
        super(R.layout.fragment_week);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        scheduleDao = new ScheduleDao(requireContext());

        daySelector = view.findViewById(R.id.layout_day_selector);
        createDaySelector();

        rvSchedules = view.findViewById(R.id.rv_week_schedules);
        rvSchedules.setLayoutManager(new LinearLayoutManager(requireContext()));
        tvEmpty = createEmptyView();
        LinearLayout listContainer = (LinearLayout) rvSchedules.getParent();
        listContainer.addView(tvEmpty, listContainer.indexOfChild(rvSchedules));

        scheduleAdapter = new ScheduleAdapter(new ScheduleAdapter.OnScheduleInteractionListener() {
            @Override
            public void onScheduleClick(Schedule schedule) {
                ScheduleActionHelper.openEditor(WeekFragment.this, schedule);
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

        FloatingActionButton fabAdd = view.findViewById(R.id.fab_add_subject);
        fabAdd.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddEditSubjectActivity.class)));

    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        List<Schedule> daySchedules = scheduleDao.getByDay(selectedDay);
        boolean isEmpty = daySchedules.isEmpty();
        scheduleAdapter.setData(daySchedules);
        tvEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rvSchedules.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    private void createDaySelector() {
        daySelector.removeAllViews();
        dayButtons.clear();

        for (int day : DateTimeUtils.WEEK_DAYS) {
            TextView dayButton = new TextView(requireContext());
            dayButton.setText(DateTimeUtils.getShortDayLabel(day));
            dayButton.setContentDescription(DateTimeUtils.getDayLabel(day));
            dayButton.setGravity(Gravity.CENTER);
            dayButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            dayButton.setSingleLine(true);
            dayButton.setFocusable(true);
            dayButton.setPadding(dpToPx(4), 0, dpToPx(4), 0);

            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                    0, dpToPx(40), 1f);
            layoutParams.setMargins(dpToPx(2), 0, dpToPx(2), 0);
            daySelector.addView(dayButton, layoutParams);
            dayButtons.add(dayButton);

            dayButton.setOnClickListener(button -> {
                scheduleAdapter.setSelectionMode(false);
                selectedDay = day;
                updateDayButtonStates();
                loadData();
            });
        }

        updateDayButtonStates();
    }

    private void updateDayButtonStates() {
        for (int index = 0; index < DateTimeUtils.WEEK_DAYS.length; index++) {
            boolean isSelected = DateTimeUtils.WEEK_DAYS[index] == selectedDay;
            TextView dayButton = dayButtons.get(index);

            GradientDrawable background = new GradientDrawable();
            background.setShape(GradientDrawable.RECTANGLE);
            background.setCornerRadius(dpToPx(20));
            background.setColor(requireContext().getColor(
                    isSelected ? R.color.brand_primary : R.color.surface_soft));
            background.setStroke(dpToPx(1), requireContext().getColor(
                    isSelected ? R.color.brand_primary : R.color.text_secondary));

            dayButton.setBackground(background);
            dayButton.setTextColor(requireContext().getColor(
                    isSelected ? R.color.white : R.color.text_secondary));
            dayButton.setSelected(isSelected);
        }
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView createEmptyView() {
        TextView emptyView = new TextView(requireContext());
        emptyView.setText(R.string.week_empty);
        emptyView.setTextColor(requireContext().getColor(R.color.text_secondary));
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setVisibility(View.GONE);

        int marginTop = (int) (32 * getResources().getDisplayMetrics().density + 0.5f);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        layoutParams.topMargin = marginTop;
        emptyView.setLayoutParams(layoutParams);
        return emptyView;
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
                                WeekFragment.this, scheduleAdapter.getSelectedSchedules(),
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
