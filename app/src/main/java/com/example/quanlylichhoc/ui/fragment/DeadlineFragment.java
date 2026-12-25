package com.example.quanlylichhoc.ui.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.dao.AssignmentDao;
import com.example.quanlylichhoc.data.dao.ExamDao;
import com.example.quanlylichhoc.data.model.Assignment;
import com.example.quanlylichhoc.data.model.Exam;
import com.example.quanlylichhoc.logic.ReminderScheduler;
import com.example.quanlylichhoc.ui.activity.AddEditAssignmentActivity;
import com.example.quanlylichhoc.ui.activity.AddEditExamActivity;
import com.example.quanlylichhoc.ui.activity.MainActivity;
import com.example.quanlylichhoc.ui.adapter.AssignmentAdapter;
import com.example.quanlylichhoc.ui.adapter.ExamAdapter;
import com.example.quanlylichhoc.util.DateTimeUtils;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

/**
 * Tab "Deadline": 2 mục Bài tập / Lịch thi (màn hình 3 ở slide 9).
 *
 * <p>Đã có sẵn nút chuyển "Bài tập" / "Lịch thi" và nút + để thêm mới.</p>
 *
 * Phụ trách: Nguyễn Thế Vỹ
 */
public class DeadlineFragment extends Fragment {

    private static final String TAG = "DeadlineFragment";

    private RecyclerView rvItems;
    private AssignmentDao assignmentDao;
    private ExamDao examDao;
    private AssignmentAdapter assignmentAdapter;
    private ExamAdapter examAdapter;
    private View assignmentsIndicator;
    private View examsIndicator;

    /** true = đang xem Bài tập, false = đang xem Lịch thi. */
    private boolean showingAssignments = true;

    public DeadlineFragment() {
        super(R.layout.fragment_deadline);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Khởi tạo DAO để đọc / cập nhật dữ liệu từ SQLite (không viết SQL trực tiếp trong Fragment)
        assignmentDao = new AssignmentDao(requireContext());
        examDao = new ExamDao(requireContext());
        assignmentsIndicator = view.findViewById(R.id.view_assignments_indicator);
        examsIndicator = view.findViewById(R.id.view_exams_indicator);

        // Cấu hình RecyclerView hiển thị danh sách theo chiều dọc
        rvItems = view.findViewById(R.id.rv_deadline_items);
        rvItems.setLayoutManager(new LinearLayoutManager(requireContext()));

        // Khởi tạo Adapter cho danh sách bài tập và lắng nghe thao tác của người dùng
        assignmentAdapter = new AssignmentAdapter(new AssignmentAdapter.OnAssignmentActionListener() {
            @Override
            public void onCheckedChanged(Assignment assignment, boolean isChecked) {
                final int updatedRows;
                try {
                    updatedRows = assignmentDao.setDone(assignment.getId(), isChecked);
                } catch (RuntimeException exception) {
                    Log.e(TAG, "Failed to update assignment completion state.", exception);
                    Toast.makeText(requireContext(), R.string.error_assignment_status_update,
                            Toast.LENGTH_SHORT).show();
                    loadData();
                    return;
                }
                if (updatedRows <= 0) {
                    Toast.makeText(requireContext(), R.string.error_assignment_status_update,
                            Toast.LENGTH_SHORT).show();
                    loadData();
                    return;
                }

                assignment.setDone(isChecked);
                ReminderScheduler.ScheduleResult reminderResult = isChecked
                        ? ReminderScheduler.cancelAssignmentReminder(
                                requireContext(), assignment.getId())
                        : ReminderScheduler.scheduleAssignmentReminder(
                                requireContext(), assignment);
                showReminderFailureIfNeeded(reminderResult);
                // Tải lại danh sách để các bài chưa xong/đã xong sắp xếp lại đúng thứ tự
                loadData();
            }

            @Override
            public void onItemClick(Assignment assignment) {
                // Tạm thời báo tên bài tập; bước form sửa bài tập sẽ mở màn hình chỉnh sửa tại đây
                //Toast.makeText(requireContext(), assignment.getTitle(), Toast.LENGTH_SHORT).show();
                // Mở form sửa bài tập và truyền theo ID của bài tập được bấm
                Intent intent = new Intent(requireContext(), AddEditAssignmentActivity.class);
                intent.putExtra(AddEditAssignmentActivity.EXTRA_ASSIGNMENT_ID, assignment.getId());
                startActivity(intent);
            }

            @Override
            public void onSelectionChanged(boolean selectionMode, int selectedCount,
                                           int totalCount, boolean allSelected) {
                updateSelectionActions(selectionMode, selectedCount, totalCount, allSelected);
            }
        });

        // Khởi tạo Adapter cho danh sách Lịch thi và mở form sửa khi bấm vào dòng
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
                updateSelectionActions(selectionMode, selectedCount, totalCount, allSelected);
            }
        });

        // Gắn sẵn adapter bài tập mặc định khi mở tab
        rvItems.setAdapter(assignmentAdapter);

        // Xử lý nút chuyển qua lại giữa "Bài tập" và "Lịch thi"
        MaterialButtonToggleGroup toggle = view.findViewById(R.id.toggle_deadline_type);
        toggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            // Chỉ xử lý khi nút được chọn (bỏ qua sự kiện bỏ chọn của nút cũ)
            if (!isChecked) return;
            assignmentAdapter.setSelectionMode(false);
            examAdapter.setSelectionMode(false);
            //showingAssignments = (checkedId == R.id.btn_tab_assignments);
            //loadData();
            // Theo quy ước nhóm: dùng if / else if thay vì switch với R.id.*
            if (checkedId == R.id.btn_tab_assignments) {
                showingAssignments = true;
                rvItems.setAdapter(assignmentAdapter);
            } else if (checkedId == R.id.btn_tab_exams) {
                showingAssignments = false;
                rvItems.setAdapter(examAdapter);
            }
            loadData();
        });

        // Nút + để thêm mới bài tập hoặc lịch thi tùy theo mục đang chọn
        FloatingActionButton fabAdd = view.findViewById(R.id.fab_add_deadline);
        fabAdd.setOnClickListener(v -> {
            if (showingAssignments) {
                //Toast.makeText(requireContext(), "Mở form thêm bài tập", Toast.LENGTH_SHORT).show();
                // Mở form thêm bài tập mới (không truyền EXTRA_ASSIGNMENT_ID)
                Intent intent = new Intent(requireContext(), AddEditAssignmentActivity.class);
                startActivity(intent);
            } else {
                //Toast.makeText(requireContext(), "Mở form thêm lịch thi", Toast.LENGTH_SHORT).show();
                // Mở form thêm lịch thi mới (không truyền EXTRA_EXAM_ID)
                Intent intent = new Intent(requireContext(), AddEditExamActivity.class);
                startActivity(intent);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // Luôn tải lại dữ liệu khi quay về màn hình để cập nhật thay đổi mới nhất
        loadData();
    }

    private void loadData() {
        List<Assignment> assignments = assignmentDao.getAll();
        List<Exam> upcomingExams = examDao.getUpcoming(DateTimeUtils.today());
        if (showingAssignments) {
            assignmentAdapter.setData(assignments);
        } else {
            // Tải các lịch thi từ ngày hôm nay trở đi theo đúng định dạng "yyyy-MM-dd"
            examAdapter.setData(upcomingExams);
        }
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setTabHasContent(
                    R.id.nav_deadline, !assignments.isEmpty() || !upcomingExams.isEmpty());
        }
        assignmentsIndicator.setVisibility(assignments.isEmpty() ? View.GONE : View.VISIBLE);
        examsIndicator.setVisibility(upcomingExams.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void showReminderFailureIfNeeded(ReminderScheduler.ScheduleResult result) {
        if (result == ReminderScheduler.ScheduleResult.SCHEDULED_INEXACT) {
            Toast.makeText(requireContext(), R.string.reminder_inexact_warning,
                    Toast.LENGTH_LONG).show();
        } else if (result == ReminderScheduler.ScheduleResult.TOO_SOON) {
            Toast.makeText(requireContext(), R.string.reminder_too_soon,
                    Toast.LENGTH_LONG).show();
        } else if (result == ReminderScheduler.ScheduleResult.PERMISSION_REQUIRED) {
            Toast.makeText(requireContext(), R.string.reminder_updated_permission_required,
                    Toast.LENGTH_LONG).show();
        } else if (result == ReminderScheduler.ScheduleResult.FAILED) {
            Toast.makeText(requireContext(), R.string.reminder_updated_failed,
                    Toast.LENGTH_LONG).show();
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
                        if (showingAssignments) {
                            assignmentAdapter.setAllSelected(selected);
                        } else {
                            examAdapter.setAllSelected(selected);
                        }
                    }

                    @Override
                    public void onDeleteSelected() {
                        if (showingAssignments) {
                            showDeleteAssignmentsConfirmation(
                                    assignmentAdapter.getSelectedAssignments());
                        } else {
                            showDeleteExamsConfirmation(examAdapter.getSelectedExams());
                        }
                    }

                    @Override
                    public void onCancelSelection() {
                        clearCurrentSelection();
                    }
                });
    }

    private void clearCurrentSelection() {
        if (showingAssignments) {
            assignmentAdapter.setSelectionMode(false);
        } else {
            examAdapter.setSelectionMode(false);
        }
    }

    private void showDeleteAssignmentsConfirmation(List<Assignment> selected) {
        if (selected.isEmpty()) {
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.title_delete_selected_confirmation)
                .setMessage(getString(R.string.message_delete_selected_assignments,
                        selected.size()))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete_selected,
                        (dialog, which) -> deleteSelectedAssignments(selected))
                .show();
    }

    private void deleteSelectedAssignments(List<Assignment> selected) {
        int deletedCount = 0;
        int failedCount = 0;
        int reminderFailureCount = 0;
        for (Assignment assignment : selected) {
            final int deletedRows;
            try {
                deletedRows = assignmentDao.delete(assignment.getId());
            } catch (RuntimeException exception) {
                Log.e(TAG, "Failed to delete assignment " + assignment.getId(), exception);
                failedCount++;
                continue;
            }
            if (deletedRows <= 0) {
                failedCount++;
                continue;
            }
            deletedCount++;
            try {
                if (ReminderScheduler.cancelAssignmentReminder(
                        requireContext(), assignment.getId())
                        == ReminderScheduler.ScheduleResult.FAILED) {
                    reminderFailureCount++;
                }
            } catch (RuntimeException exception) {
                Log.e(TAG, "Assignment was deleted but its reminder could not be cancelled.",
                        exception);
                reminderFailureCount++;
            }
        }
        assignmentAdapter.setSelectionMode(false);
        loadData();
        showBulkDeleteResult(deletedCount, failedCount, reminderFailureCount,
                R.string.info_selected_assignments_deleted);
    }

    private void showDeleteExamsConfirmation(List<Exam> selected) {
        if (selected.isEmpty()) {
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.title_delete_selected_confirmation)
                .setMessage(getString(R.string.message_delete_selected_exams, selected.size()))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete_selected,
                        (dialog, which) -> deleteSelectedExams(selected))
                .show();
    }

    private void deleteSelectedExams(List<Exam> selected) {
        int deletedCount = 0;
        int failedCount = 0;
        int reminderFailureCount = 0;
        for (Exam exam : selected) {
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
                Log.e(TAG, "Exam was deleted but its reminder could not be cancelled.",
                        exception);
                reminderFailureCount++;
            }
        }
        examAdapter.setSelectionMode(false);
        loadData();
        showBulkDeleteResult(deletedCount, failedCount, reminderFailureCount,
                R.string.info_selected_exams_deleted);
    }

    private void showBulkDeleteResult(int deletedCount, int failedCount,
                                      int reminderFailureCount, int successMessage) {
        if (failedCount > 0) {
            Toast.makeText(requireContext(),
                    getString(R.string.error_selected_items_delete_partial,
                            deletedCount, failedCount),
                    Toast.LENGTH_LONG).show();
        } else if (reminderFailureCount > 0) {
            Toast.makeText(requireContext(),
                    getString(R.string.error_selected_reminders_cancel_partial,
                            deletedCount, reminderFailureCount),
                    Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(requireContext(), getString(successMessage, deletedCount),
                    Toast.LENGTH_SHORT).show();
        }
    }
}
