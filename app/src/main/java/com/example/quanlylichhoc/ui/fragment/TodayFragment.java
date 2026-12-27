package com.example.quanlylichhoc.ui.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.dao.AssignmentDao;
import com.example.quanlylichhoc.data.dao.ExamDao;
import com.example.quanlylichhoc.data.dao.ScheduleDao;
import com.example.quanlylichhoc.data.model.Exam;
import com.example.quanlylichhoc.data.model.Schedule;
import com.example.quanlylichhoc.logic.ReminderScheduler;
import com.example.quanlylichhoc.ui.activity.AddEditExamActivity;
import com.example.quanlylichhoc.ui.activity.MainActivity;
import com.example.quanlylichhoc.ui.adapter.ExamAdapter;
import com.example.quanlylichhoc.ui.adapter.ScheduleAdapter;
import com.example.quanlylichhoc.util.DateTimeUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/**
 * Tab "Hôm nay": các buổi học của hôm nay + số deadline còn lại (màn hình ở slide 1).
 *
 * Phụ trách: Đào Trung Hiếu
 */
public class TodayFragment extends Fragment {

    private static final String TAG = "TodayFragment";

    private TextView tvDate;
    private TextView tvSummary;
    private TextView tvEmpty;
    private TextView tvExamsTitle;
    private RecyclerView rvSchedules;
    private RecyclerView rvExams;

    private ScheduleDao scheduleDao;
    private AssignmentDao assignmentDao;
    private ExamDao examDao;
    private ScheduleAdapter scheduleAdapter;
    private ExamAdapter examAdapter;
    private boolean scheduleSelectionMode;
    private boolean examSelectionMode;

    public TodayFragment() {
        super(R.layout.fragment_today);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tvDate = view.findViewById(R.id.tv_today_date);
        tvSummary = view.findViewById(R.id.tv_today_summary);
        tvEmpty = view.findViewById(R.id.tv_empty);
        tvExamsTitle = view.findViewById(R.id.tv_today_exams_title);
        rvSchedules = view.findViewById(R.id.rv_today_schedules);
        rvExams = view.findViewById(R.id.rv_today_exams);
        rvSchedules.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvExams.setLayoutManager(new LinearLayoutManager(requireContext()));

        scheduleDao = new ScheduleDao(requireContext());
        assignmentDao = new AssignmentDao(requireContext());
        examDao = new ExamDao(requireContext());

        scheduleAdapter = new ScheduleAdapter(new ScheduleAdapter.OnScheduleInteractionListener() {
            @Override
            public void onScheduleClick(Schedule schedule) {
                ScheduleActionHelper.openEditor(TodayFragment.this, schedule);
            }

            @Override
            public void onScheduleLongClick(Schedule schedule) {
                examAdapter.setSelectionMode(false);
            }

            @Override
            public void onSelectionChanged(boolean selectionMode, int selectedCount,
                                           int totalCount, boolean allSelected) {
                scheduleSelectionMode = selectionMode;
                updateScheduleSelectionActions(selectedCount, totalCount, allSelected);
            }
        });
        examAdapter = new ExamAdapter(new ExamAdapter.OnExamActionListener() {
            @Override
            public void onItemClick(Exam exam) {
                Intent intent = new Intent(requireContext(), AddEditExamActivity.class);
                intent.putExtra(AddEditExamActivity.EXTRA_EXAM_ID, exam.getId());
                startActivity(intent);
            }

            @Override
            public void onSelectionChanged(boolean selectionMode, int selectedCount,
                                           int totalCount, boolean allSelected) {
                if (selectionMode) {
                    scheduleAdapter.setSelectionMode(false);
                }
                examSelectionMode = selectionMode;
                updateExamSelectionActions(selectedCount, totalCount, allSelected);
            }
        }, true);
        rvSchedules.setAdapter(scheduleAdapter);
        rvExams.setAdapter(examAdapter);
    }

    /** Tải lại dữ liệu mỗi lần quay lại màn hình (vd sau khi thêm môn học xong). */
    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        List<Schedule> todaySchedules = scheduleDao.getByDay(DateTimeUtils.getTodayDayOfWeek());
        List<Exam> todayExams = examDao.getByDate(DateTimeUtils.today());
        int pendingCount = assignmentDao.getPending().size();
        boolean isEmpty = todaySchedules.isEmpty();
        boolean hasExams = !todayExams.isEmpty();

        tvDate.setText(DateTimeUtils.getTodayHeader());
        tvSummary.setText(getString(R.string.today_summary, todaySchedules.size(), pendingCount));
        tvEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rvSchedules.setVisibility(View.VISIBLE);
        tvExamsTitle.setVisibility(hasExams ? View.VISIBLE : View.GONE);
        rvExams.setVisibility(hasExams ? View.VISIBLE : View.GONE);
        scheduleAdapter.setData(todaySchedules);
        examAdapter.setData(todayExams);
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setTabHasContent(
                    R.id.nav_today, !todaySchedules.isEmpty() || hasExams);
        }
    }

    private void updateScheduleSelectionActions(int selectedCount, int totalCount,
                                               boolean allSelected) {
        if (!(getActivity() instanceof MainActivity)) {
            return;
        }
        MainActivity activity = (MainActivity) getActivity();
        if (!scheduleSelectionMode) {
            if (!examSelectionMode) {
                activity.hideSelectionActions();
            }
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

    private void updateExamSelectionActions(int selectedCount, int totalCount,
                                            boolean allSelected) {
        if (!(getActivity() instanceof MainActivity)) {
            return;
        }
        MainActivity activity = (MainActivity) getActivity();
        if (!examSelectionMode) {
            if (!scheduleSelectionMode) {
                activity.hideSelectionActions();
            }
            return;
        }
        activity.showSelectionActions(selectedCount, totalCount, allSelected,
                new MainActivity.SelectionActionsListener() {
                    @Override
                    public void onSelectAll(boolean selected) {
                        examAdapter.setAllSelected(selected);
                    }

                    @Override
                    public void onDeleteSelected() {
                        showDeleteExamsConfirmation(examAdapter.getSelectedExams());
                    }

                    @Override
                    public void onCancelSelection() {
                        examAdapter.setSelectionMode(false);
                    }
                });
    }

    private void showDeleteExamsConfirmation(List<Exam> selectedExams) {
        if (selectedExams.isEmpty()) {
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.title_delete_selected_confirmation)
                .setMessage(getString(R.string.message_delete_selected_exams,
                        selectedExams.size()))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete_selected,
                        (dialog, which) -> deleteSelectedExams(selectedExams))
                .show();
    }

    private void deleteSelectedExams(List<Exam> selectedExams) {
        int deletedCount = 0;
        int failedCount = 0;
        int reminderFailureCount = 0;
        for (Exam exam : selectedExams) {
            final int deletedRows;
            try {
                deletedRows = examDao.delete(exam.getId());
            } catch (RuntimeException exception) {
                Log.e(TAG, "Failed to delete exam " + exam.getId(), exception);
                failedCount++;
                continue;
            }
            if (deletedRows <= 0) {
                failedCount++;
                continue;
            }
            deletedCount++;
            try {
                if (ReminderScheduler.cancelExamReminder(requireContext(), exam.getId())
                        == ReminderScheduler.ScheduleResult.FAILED) {
                    reminderFailureCount++;
                }
            } catch (RuntimeException exception) {
                Log.e(TAG, "Deleted exam reminder could not be cancelled.", exception);
                reminderFailureCount++;
            }
        }
        examAdapter.setSelectionMode(false);
        loadData();
        if (failedCount > 0) {
            Toast.makeText(requireContext(), getString(
                    R.string.error_selected_items_delete_partial, deletedCount, failedCount),
                    Toast.LENGTH_LONG).show();
        } else if (reminderFailureCount > 0) {
            Toast.makeText(requireContext(), getString(
                    R.string.error_selected_reminders_cancel_partial,
                    deletedCount, reminderFailureCount), Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(requireContext(), getString(
                    R.string.info_selected_exams_deleted, deletedCount),
                    Toast.LENGTH_SHORT).show();
        }
    }
}
