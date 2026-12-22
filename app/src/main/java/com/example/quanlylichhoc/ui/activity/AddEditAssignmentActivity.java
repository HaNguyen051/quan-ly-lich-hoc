package com.example.quanlylichhoc.ui.activity;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.dao.AssignmentDao;
import com.example.quanlylichhoc.data.dao.SubjectDao;
import com.example.quanlylichhoc.data.model.Assignment;
import com.example.quanlylichhoc.data.model.Subject;
import com.example.quanlylichhoc.logic.ReminderScheduler;
import com.example.quanlylichhoc.util.DateTimeUtils;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Form thêm mới hoặc chỉnh sửa bài tập (deadline).
 *
 * Phụ trách: Nguyễn Thế Vỹ
 */
public class AddEditAssignmentActivity extends AppCompatActivity {

    private static final String TAG = "AddEditAssignmentActivity";

    // Khóa truyền ID bài tập khi mở màn hình ở chế độ sửa
    public static final String EXTRA_ASSIGNMENT_ID =
            "com.example.quanlylichhoc.extra.ASSIGNMENT_ID";

    private TextView tvTitleScreen;
    private Spinner spSubject;
    private TextView tvNoSubject;
    private TextInputEditText etTitle;
    private TextInputEditText etDate;
    private TextInputEditText etTime;
    private MaterialCheckBox cbDone;
    private Button btnCancel;
    private Button btnSave;
    private Button btnDelete;

    private AssignmentDao assignmentDao;
    private SubjectDao subjectDao;
    private final List<Subject> subjectList = new ArrayList<>();

    // Nếu khác null nghĩa là đang ở chế độ sửa bài tập có sẵn
    private Assignment assignmentBeingEdited;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_assignment);

        // Khởi tạo DAO truy xuất CSDL
        assignmentDao = new AssignmentDao(this);
        subjectDao = new SubjectDao(this);

        bindViews();
        loadSubjectsIntoSpinner();
        setupListeners();

        // Kiểm tra có truyền EXTRA_ASSIGNMENT_ID không để phân biệt Thêm mới vs Chỉnh sửa
        if (getIntent().hasExtra(EXTRA_ASSIGNMENT_ID)) {
            long assignmentId = getIntent().getLongExtra(EXTRA_ASSIGNMENT_ID, -1L);
            if (assignmentId <= 0) {
                Toast.makeText(this, "ID bài tập không hợp lệ", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            loadAssignmentForEdit(assignmentId);
        } else {
            setupCreateMode();
        }
    }

    /** Ánh xạ các view từ layout XML. */
    private void bindViews() {
        tvTitleScreen = findViewById(R.id.tv_assignment_form_title);
        spSubject = findViewById(R.id.sp_assignment_subject);
        tvNoSubject = findViewById(R.id.tv_assignment_no_subject);
        etTitle = findViewById(R.id.et_assignment_title);
        etDate = findViewById(R.id.et_assignment_date);
        etTime = findViewById(R.id.et_assignment_time);
        cbDone = findViewById(R.id.cb_assignment_form_done);
        btnCancel = findViewById(R.id.btn_assignment_cancel);
        btnSave = findViewById(R.id.btn_assignment_save);
        btnDelete = findViewById(R.id.btn_assignment_delete);
    }

    /** Tải danh sách môn học vào Spinner để người dùng chọn. */
    private void loadSubjectsIntoSpinner() {
        subjectList.clear();
        subjectList.addAll(subjectDao.getAll());

        List<String> subjectNames = new ArrayList<>();
        for (Subject s : subjectList) {
            // Hiển thị tên môn học (nếu có mã/giảng viên có thể ghép thêm nếu cần)
            subjectNames.add(s.getName());
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                subjectNames
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spSubject.setAdapter(adapter);

        boolean hasSubjects = !subjectList.isEmpty();
        spSubject.setEnabled(hasSubjects);
        tvNoSubject.setVisibility(hasSubjects ? View.GONE : View.VISIBLE);
    }

    /** Gắn sự kiện cho các ô chọn ngày, giờ và nút Hủy / Lưu. */
    private void setupListeners() {
        etDate.setOnClickListener(v -> showDatePicker());
        etTime.setOnClickListener(v -> showTimePicker());
        btnCancel.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> saveAssignment());
        btnDelete.setOnClickListener(v -> showDeleteConfirmation());
    }

    /** Thiết lập mặc định khi tạo bài tập mới. */
    private void setupCreateMode() {
        tvTitleScreen.setText("Thêm bài tập");
        // Mặc định điền ngày hôm nay ("yyyy-MM-dd") và cuối ngày ("23:59") cho tiện nhập
        etDate.setText(DateTimeUtils.today());
        etTime.setText("23:59");
        cbDone.setChecked(false);
    }

    /** Tải dữ liệu bài tập cũ lên form khi chỉnh sửa. */
    private void loadAssignmentForEdit(long assignmentId) {
        assignmentBeingEdited = assignmentDao.getById(assignmentId);
        if (assignmentBeingEdited == null) {
            Toast.makeText(this, "Không tìm thấy bài tập", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvTitleScreen.setText("Sửa bài tập");
        btnDelete.setVisibility(View.VISIBLE);
        etTitle.setText(assignmentBeingEdited.getTitle());
        cbDone.setChecked(assignmentBeingEdited.isDone());

        // Chọn đúng môn học tương ứng với subjectId của bài tập
        int subjectPos = findSubjectPosition(assignmentBeingEdited.getSubjectId());
        if (subjectPos >= 0) {
            spSubject.setSelection(subjectPos);
        }

        // Tách chuỗi deadline ("yyyy-MM-dd HH:mm") thành ngày và giờ riêng biệt
        Calendar cal = DateTimeUtils.parse(
                assignmentBeingEdited.getDeadline(),
                DateTimeUtils.PATTERN_DATE_TIME
        );
        if (cal != null) {
            etDate.setText(DateTimeUtils.format(cal, DateTimeUtils.PATTERN_DATE));
            etTime.setText(DateTimeUtils.format(cal, DateTimeUtils.PATTERN_TIME));
        } else if (assignmentBeingEdited.getDeadline() != null) {
            // Dự phòng nếu dữ liệu cũ lưu hơi khác định dạng
            String raw = assignmentBeingEdited.getDeadline().trim();
            if (raw.length() >= 16) {
                etDate.setText(raw.substring(0, 10));
                etTime.setText(raw.substring(11, 16));
            }
        }
    }

    /** Mở hộp thoại chọn ngày theo chuẩn Calendar (tương thích API 24). */
    private void showDatePicker() {
        Calendar cal = DateTimeUtils.parse(readText(etDate), DateTimeUtils.PATTERN_DATE);
        if (cal == null) {
            cal = Calendar.getInstance();
        }
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH); // 0 - 11
        int day = cal.get(Calendar.DAY_OF_MONTH);

        new DatePickerDialog(this, (view, selectedYear, selectedMonth, selectedDay) ->
                etDate.setText(DateTimeUtils.formatDate(selectedYear, selectedMonth, selectedDay)),
                year, month, day
        ).show();
    }

    /** Mở hộp thoại chọn giờ ("HH:mm") theo chuẩn Calendar. */
    private void showTimePicker() {
        int minutes = DateTimeUtils.timeToMinutes(readText(etTime));
        Calendar now = Calendar.getInstance();
        int hour = minutes < 0 ? now.get(Calendar.HOUR_OF_DAY) : minutes / 60;
        int minute = minutes < 0 ? now.get(Calendar.MINUTE) : minutes % 60;

        new TimePickerDialog(this, (view, selectedHour, selectedMinute) ->
                etTime.setText(DateTimeUtils.formatTime(selectedHour, selectedMinute)),
                hour, minute, true
        ).show();
    }

    /** Kiểm tra dữ liệu và lưu (insert hoặc update) vào bảng assignments. */
    private void saveAssignment() {
        if (subjectList.isEmpty()) {
            Toast.makeText(this, "Vui lòng thêm môn học trước khi tạo bài tập", Toast.LENGTH_SHORT).show();
            return;
        }

        int selectedPos = spSubject.getSelectedItemPosition();
        if (selectedPos < 0 || selectedPos >= subjectList.size()) {
            Toast.makeText(this, "Vui lòng chọn môn học", Toast.LENGTH_SHORT).show();
            return;
        }

        String title = readText(etTitle);
        if (TextUtils.isEmpty(title)) {
            etTitle.setError("Nhập tên bài tập");
            etTitle.requestFocus();
            return;
        }

        String dateStr = readText(etDate);
        String timeStr = readText(etTime);
        if (DateTimeUtils.parse(dateStr, DateTimeUtils.PATTERN_DATE) == null) {
            Toast.makeText(this, "Ngày hết hạn chưa đúng định dạng", Toast.LENGTH_SHORT).show();
            return;
        }
        if (DateTimeUtils.timeToMinutes(timeStr) < 0) {
            Toast.makeText(this, "Giờ hết hạn chưa đúng định dạng", Toast.LENGTH_SHORT).show();
            return;
        }

        // Ghép thành chuẩn CSDL: "yyyy-MM-dd HH:mm"
        String deadlineFormatted = dateStr + " " + timeStr;
        long subjectId = subjectList.get(selectedPos).getId();
        boolean done = cbDone.isChecked();

        if (assignmentBeingEdited == null) {
            // Tạo bài tập mới
            Assignment newAssignment = new Assignment(subjectId, title, deadlineFormatted);
            newAssignment.setDone(done);
            long insertedId = assignmentDao.insert(newAssignment);
            if (insertedId <= 0) {
                Toast.makeText(this, "Lưu bài tập thất bại", Toast.LENGTH_SHORT).show();
                return;
            }
            showSaveResult(ReminderScheduler.scheduleAssignmentReminder(this, newAssignment),
                    "Đã thêm bài tập");
        } else {
            // Cập nhật bài tập đang sửa
            assignmentBeingEdited.setSubjectId(subjectId);
            assignmentBeingEdited.setTitle(title);
            assignmentBeingEdited.setDeadline(deadlineFormatted);
            assignmentBeingEdited.setDone(done);
            int updatedRows = assignmentDao.update(assignmentBeingEdited);
            if (updatedRows <= 0) {
                Toast.makeText(this, "Cập nhật bài tập thất bại", Toast.LENGTH_SHORT).show();
                return;
            }
            showSaveResult(ReminderScheduler.scheduleAssignmentReminder(
                    this, assignmentBeingEdited), "Đã cập nhật bài tập");
        }

        setResult(RESULT_OK);
        finish();
    }

    private void showSaveResult(ReminderScheduler.ScheduleResult reminderResult,
                                String successMessage) {
        if (reminderResult == ReminderScheduler.ScheduleResult.SCHEDULED_INEXACT) {
            Toast.makeText(this, R.string.reminder_inexact_warning, Toast.LENGTH_LONG).show();
        } else if (reminderResult == ReminderScheduler.ScheduleResult.TOO_SOON) {
            Toast.makeText(this, R.string.reminder_too_soon, Toast.LENGTH_LONG).show();
        } else if (reminderResult == ReminderScheduler.ScheduleResult.PERMISSION_REQUIRED) {
            Toast.makeText(this, R.string.reminder_saved_permission_required,
                    Toast.LENGTH_LONG).show();
        } else if (reminderResult == ReminderScheduler.ScheduleResult.FAILED) {
            Toast.makeText(this, R.string.reminder_saved_failed, Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, successMessage, Toast.LENGTH_SHORT).show();
        }
    }

    private void showDeleteConfirmation() {
        if (assignmentBeingEdited == null) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.title_delete_assignment_confirmation)
                .setMessage(getString(R.string.message_delete_assignment_confirmation,
                        assignmentBeingEdited.getTitle()))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete_assignment,
                        (dialog, which) -> deleteAssignment())
                .show();
    }

    private void deleteAssignment() {
        final int deletedRows;
        try {
            deletedRows = assignmentDao.delete(assignmentBeingEdited.getId());
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to delete assignment " + assignmentBeingEdited.getId(), exception);
            Toast.makeText(this, R.string.error_assignment_delete_failed,
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (deletedRows <= 0) {
            Toast.makeText(this, R.string.error_assignment_delete_failed,
                    Toast.LENGTH_LONG).show();
            return;
        }

        ReminderScheduler.ScheduleResult cancellationResult;
        try {
            cancellationResult = ReminderScheduler.cancelAssignmentReminder(
                    this, assignmentBeingEdited.getId());
        } catch (RuntimeException exception) {
            cancellationResult = ReminderScheduler.ScheduleResult.FAILED;
            Log.e(TAG, "Failed to cancel reminder for deleted assignment "
                    + assignmentBeingEdited.getId(), exception);
        }
        setResult(RESULT_OK);
        if (cancellationResult == ReminderScheduler.ScheduleResult.FAILED
                || cancellationResult == ReminderScheduler.ScheduleResult.PERMISSION_REQUIRED) {
            Toast.makeText(this, R.string.warning_assignment_deleted_reminder_failed,
                    Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, R.string.info_assignment_deleted, Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    private int findSubjectPosition(long subjectId) {
        for (int i = 0; i < subjectList.size(); i++) {
            if (subjectList.get(i).getId() == subjectId) {
                return i;
            }
        }
        return -1;
    }

    private String readText(EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }
}