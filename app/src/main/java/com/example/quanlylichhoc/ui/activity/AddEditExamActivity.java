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
import com.example.quanlylichhoc.data.dao.ExamDao;
import com.example.quanlylichhoc.data.dao.SubjectDao;
import com.example.quanlylichhoc.data.model.Exam;
import com.example.quanlylichhoc.data.model.Subject;
import com.example.quanlylichhoc.logic.ReminderScheduler;
import com.example.quanlylichhoc.util.DateTimeUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Form thêm mới hoặc chỉnh sửa lịch thi.
 *
 * Phụ trách: Nguyễn Thế Vỹ
 */
public class AddEditExamActivity extends AppCompatActivity {

    private static final String TAG = "AddEditExamActivity";

    // Khóa truyền ID lịch thi khi mở màn hình ở chế độ sửa
    public static final String EXTRA_EXAM_ID =
            "com.example.quanlylichhoc.extra.EXAM_ID";

    private TextView tvTitleScreen;
    private Spinner spSubject;
    private TextView tvNoSubject;
    private TextInputEditText etExamType;
    private TextInputEditText etExamDate;
    private TextInputEditText etExamTime;
    private TextInputEditText etExamRoom;
    private Button btnCancel;
    private Button btnSave;
    private Button btnDelete;

    private ExamDao examDao;
    private SubjectDao subjectDao;
    private final List<Subject> subjectList = new ArrayList<>();

    // Nếu khác null nghĩa là đang ở chế độ sửa lịch thi có sẵn
    private Exam examBeingEdited;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_exam);

        // Khởi tạo DAO truy xuất CSDL
        examDao = new ExamDao(this);
        subjectDao = new SubjectDao(this);

        bindViews();
        loadSubjectsIntoSpinner();
        setupListeners();

        // Phân biệt chế độ Thêm mới và Chỉnh sửa dựa vào EXTRA_EXAM_ID
        if (getIntent().hasExtra(EXTRA_EXAM_ID)) {
            long examId = getIntent().getLongExtra(EXTRA_EXAM_ID, -1L);
            if (examId <= 0) {
                Toast.makeText(this, "ID lịch thi không hợp lệ", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            loadExamForEdit(examId);
        } else {
            setupCreateMode();
        }
    }

    /** Ánh xạ các view từ layout XML. */
    private void bindViews() {
        tvTitleScreen = findViewById(R.id.tv_exam_form_title);
        spSubject = findViewById(R.id.sp_exam_subject);
        tvNoSubject = findViewById(R.id.tv_exam_no_subject);
        etExamType = findViewById(R.id.et_exam_type);
        etExamDate = findViewById(R.id.et_exam_date);
        etExamTime = findViewById(R.id.et_exam_time);
        etExamRoom = findViewById(R.id.et_exam_room);
        btnCancel = findViewById(R.id.btn_exam_cancel);
        btnSave = findViewById(R.id.btn_exam_save);
        btnDelete = findViewById(R.id.btn_exam_delete);
    }

    /** Tải danh sách môn học vào Spinner để người dùng chọn. */
    private void loadSubjectsIntoSpinner() {
        subjectList.clear();
        subjectList.addAll(subjectDao.getAll());

        List<String> subjectNames = new ArrayList<>();
        for (Subject s : subjectList) {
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
        etExamDate.setOnClickListener(v -> showDatePicker());
        etExamTime.setOnClickListener(v -> showTimePicker());
        btnCancel.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> saveExam());
        btnDelete.setOnClickListener(v -> showDeleteConfirmation());
    }

    /** Thiết lập mặc định khi tạo lịch thi mới. */
    private void setupCreateMode() {
        tvTitleScreen.setText("Thêm lịch thi");
        etExamDate.setText(DateTimeUtils.today());
        etExamTime.setText("07:30");
        etExamType.setText("Cuối kỳ");
    }

    /** Tải dữ liệu lịch thi cũ lên form khi chỉnh sửa. */
    private void loadExamForEdit(long examId) {
        examBeingEdited = examDao.getById(examId);
        if (examBeingEdited == null) {
            Toast.makeText(this, "Không tìm thấy lịch thi", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvTitleScreen.setText("Sửa lịch thi");
        btnDelete.setVisibility(View.VISIBLE);
        etExamType.setText(examBeingEdited.getExamType());
        etExamDate.setText(examBeingEdited.getExamDate());
        etExamTime.setText(examBeingEdited.getExamTime());
        etExamRoom.setText(examBeingEdited.getRoom());

        // Chọn đúng môn học theo subjectId của lịch thi
        int subjectPos = findSubjectPosition(examBeingEdited.getSubjectId());
        if (subjectPos >= 0) {
            spSubject.setSelection(subjectPos);
        }
    }

    /** Mở hộp thoại chọn ngày theo chuẩn Calendar (tương thích API 24). */
    private void showDatePicker() {
        Calendar cal = DateTimeUtils.parse(readText(etExamDate), DateTimeUtils.PATTERN_DATE);
        if (cal == null) {
            cal = Calendar.getInstance();
        }
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH);
        int day = cal.get(Calendar.DAY_OF_MONTH);

        new DatePickerDialog(this, (view, selectedYear, selectedMonth, selectedDay) ->
                etExamDate.setText(DateTimeUtils.formatDate(selectedYear, selectedMonth, selectedDay)),
                year, month, day
        ).show();
    }

    /** Mở hộp thoại chọn giờ ("HH:mm") theo chuẩn Calendar. */
    private void showTimePicker() {
        int minutes = DateTimeUtils.timeToMinutes(readText(etExamTime));
        Calendar now = Calendar.getInstance();
        int hour = minutes < 0 ? now.get(Calendar.HOUR_OF_DAY) : minutes / 60;
        int minute = minutes < 0 ? now.get(Calendar.MINUTE) : minutes % 60;

        new TimePickerDialog(this, (view, selectedHour, selectedMinute) ->
                etExamTime.setText(DateTimeUtils.formatTime(selectedHour, selectedMinute)),
                hour, minute, true
        ).show();
    }

    /** Kiểm tra dữ liệu và lưu (insert hoặc update) vào bảng exams. */
    private void saveExam() {
        if (subjectList.isEmpty()) {
            Toast.makeText(this, "Vui lòng thêm môn học trước khi tạo lịch thi", Toast.LENGTH_SHORT).show();
            return;
        }

        int selectedPos = spSubject.getSelectedItemPosition();
        if (selectedPos < 0 || selectedPos >= subjectList.size()) {
            Toast.makeText(this, "Vui lòng chọn môn học", Toast.LENGTH_SHORT).show();
            return;
        }

        String dateStr = readText(etExamDate);
        String timeStr = readText(etExamTime);
        String room = readText(etExamRoom);
        String examType = readText(etExamType);

        if (DateTimeUtils.parse(dateStr, DateTimeUtils.PATTERN_DATE) == null) {
            Toast.makeText(this, "Ngày thi chưa đúng định dạng (yyyy-MM-dd)", Toast.LENGTH_SHORT).show();
            return;
        }
        if (DateTimeUtils.timeToMinutes(timeStr) < 0) {
            Toast.makeText(this, "Giờ thi chưa đúng định dạng (HH:mm)", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(room)) {
            etExamRoom.setError("Nhập phòng thi");
            etExamRoom.requestFocus();
            return;
        }

        long subjectId = subjectList.get(selectedPos).getId();

        if (examBeingEdited == null) {
            // Tạo lịch thi mới
            Exam newExam = new Exam(subjectId, dateStr, timeStr, room, examType);
            long insertedId = examDao.insert(newExam);
            if (insertedId <= 0) {
                Toast.makeText(this, "Lưu lịch thi thất bại", Toast.LENGTH_SHORT).show();
                return;
            }
            showSaveResult(ReminderScheduler.scheduleExamReminder(this, newExam),
                    "Đã thêm lịch thi");
        } else {
            // Cập nhật lịch thi đang sửa
            examBeingEdited.setSubjectId(subjectId);
            examBeingEdited.setExamDate(dateStr);
            examBeingEdited.setExamTime(timeStr);
            examBeingEdited.setRoom(room);
            examBeingEdited.setExamType(examType);
            int updatedRows = examDao.update(examBeingEdited);
            if (updatedRows <= 0) {
                Toast.makeText(this, "Cập nhật lịch thi thất bại", Toast.LENGTH_SHORT).show();
                return;
            }
            showSaveResult(ReminderScheduler.scheduleExamReminder(this, examBeingEdited),
                    "Đã cập nhật lịch thi");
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
        if (examBeingEdited == null) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.title_delete_exam_confirmation)
                .setMessage(getString(R.string.message_delete_exam_confirmation,
                        examBeingEdited.getExamType(),
                        examBeingEdited.getExamDate(),
                        examBeingEdited.getExamTime()))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete_exam,
                        (dialog, which) -> deleteExam())
                .show();
    }

    private void deleteExam() {
        final int deletedRows;
        try {
            deletedRows = examDao.delete(examBeingEdited.getId());
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to delete exam " + examBeingEdited.getId(), exception);
            Toast.makeText(this, R.string.error_exam_delete_failed, Toast.LENGTH_LONG).show();
            return;
        }

        if (deletedRows <= 0) {
            Toast.makeText(this, R.string.error_exam_delete_failed, Toast.LENGTH_LONG).show();
            return;
        }

        ReminderScheduler.ScheduleResult cancellationResult;
        try {
            cancellationResult =
                    ReminderScheduler.cancelExamReminder(this, examBeingEdited.getId());
        } catch (RuntimeException exception) {
            cancellationResult = ReminderScheduler.ScheduleResult.FAILED;
            Log.e(TAG, "Failed to cancel reminder for deleted exam "
                    + examBeingEdited.getId(), exception);
        }
        setResult(RESULT_OK);
        if (cancellationResult == ReminderScheduler.ScheduleResult.FAILED
                || cancellationResult == ReminderScheduler.ScheduleResult.PERMISSION_REQUIRED) {
            Toast.makeText(this, R.string.warning_exam_deleted_reminder_failed,
                    Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, R.string.info_exam_deleted, Toast.LENGTH_SHORT).show();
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