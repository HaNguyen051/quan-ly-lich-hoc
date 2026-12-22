package com.example.quanlylichhoc.ui.activity;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.dao.AssignmentDao;
import com.example.quanlylichhoc.data.dao.ExamDao;
import com.example.quanlylichhoc.data.dao.ScheduleDao;
import com.example.quanlylichhoc.data.dao.SubjectDao;
import com.example.quanlylichhoc.data.dao.SubjectScheduleDao;
import com.example.quanlylichhoc.data.model.Assignment;
import com.example.quanlylichhoc.data.model.Exam;
import com.example.quanlylichhoc.data.model.Schedule;
import com.example.quanlylichhoc.data.model.Subject;
import com.example.quanlylichhoc.logic.ReminderScheduler;
import com.example.quanlylichhoc.logic.ScheduleValidator;
import com.example.quanlylichhoc.util.DateTimeUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Form thông tin môn học và một buổi học; hỗ trợ tải dữ liệu khi sửa.
 * Phụ trách: Đào Trung Hiếu.
 */
public class AddEditSubjectActivity extends AppCompatActivity {

    private static final String TAG = "AddEditSubjectActivity";

    public static final String EXTRA_SCHEDULE_ID =
            "com.example.quanlylichhoc.extra.SCHEDULE_ID";

    private static final int[] REMINDER_OPTIONS = {0, 5, 15, 30};

    private TextView activityTitle;
    private TextView subjectEditNote;
    private View saveButton;
    private View deleteSubjectButton;
    private TextInputEditText subjectName;
    private TextInputEditText subjectTeacher;
    private TextInputEditText subjectColor;
    private TextInputEditText subjectNote;
    private RadioGroup subjectMode;
    private View existingSubjectPicker;
    private Spinner existingSubjectSpinner;
    private TextView noExistingSubjectsMessage;
    private Spinner scheduleDay;
    private TextInputEditText scheduleStartTime;
    private TextInputEditText scheduleEndTime;
    private TextInputEditText scheduleRoom;
    private Spinner scheduleReminder;

    private ScheduleDao scheduleDao;
    private SubjectDao subjectDao;
    private SubjectScheduleDao subjectScheduleDao;
    private ExamDao examDao;
    private AssignmentDao assignmentDao;
    private Schedule scheduleBeingEdited;
    private Subject subjectBeingEdited;
    private Subject selectedExistingSubject;
    private Subject newSubjectDraft;
    private boolean isExistingSubjectMode;
    private boolean hasExistingSubjects;
    private boolean isSaving;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_subject);

        bindViews();
        scheduleDao = new ScheduleDao(this);
        subjectDao = new SubjectDao(this);
        subjectScheduleDao = new SubjectScheduleDao(this);
        examDao = new ExamDao(this);
        assignmentDao = new AssignmentDao(this);
        setupListeners();

        if (getIntent().hasExtra(EXTRA_SCHEDULE_ID)) {
            long scheduleId = getIntent().getLongExtra(EXTRA_SCHEDULE_ID, -1L);
            if (scheduleId <= 0) {
                showMessage(R.string.error_invalid_schedule_id);
                finish();
                return;
            }
            loadScheduleForEdit(scheduleId);
        } else {
            setupCreateMode();
        }
    }

    private void bindViews() {
        activityTitle = findViewById(R.id.tv_activity_title);
        subjectEditNote = findViewById(R.id.tv_subject_edit_note);
        saveButton = findViewById(R.id.btn_save);
        deleteSubjectButton = findViewById(R.id.btn_delete_subject);
        subjectName = findViewById(R.id.et_subject_name);
        subjectTeacher = findViewById(R.id.et_subject_teacher);
        subjectColor = findViewById(R.id.et_subject_color);
        subjectNote = findViewById(R.id.et_subject_note);
        subjectMode = findViewById(R.id.rg_subject_mode);
        existingSubjectPicker = findViewById(R.id.layout_existing_subject_picker);
        existingSubjectSpinner = findViewById(R.id.sp_existing_subject);
        noExistingSubjectsMessage = findViewById(R.id.tv_no_existing_subjects);
        scheduleDay = findViewById(R.id.sp_schedule_day);
        scheduleStartTime = findViewById(R.id.et_schedule_start_time);
        scheduleEndTime = findViewById(R.id.et_schedule_end_time);
        scheduleRoom = findViewById(R.id.et_schedule_room);
        scheduleReminder = findViewById(R.id.sp_schedule_reminder);
    }

    private void setupListeners() {
        scheduleStartTime.setOnClickListener(view -> showTimePicker(scheduleStartTime));
        scheduleEndTime.setOnClickListener(view -> showTimePicker(scheduleEndTime));
        findViewById(R.id.btn_cancel).setOnClickListener(view -> finish());
        saveButton.setOnClickListener(view -> saveScheduleFromForm());
        deleteSubjectButton.setOnClickListener(view -> showDeleteSubjectConfirmation());
        subjectMode.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radio_new_subject) {
                setExistingSubjectMode(false);
            } else if (checkedId == R.id.radio_existing_subject
                    && hasExistingSubjects) {
                setExistingSubjectMode(true);
            }
        });
    }

    private void setupCreateMode() {
        activityTitle.setText(R.string.title_add_subject);
        loadExistingSubjects();
        int todayPosition = findDayPosition(DateTimeUtils.getTodayDayOfWeek());
        if (todayPosition >= 0) {
            scheduleDay.setSelection(todayPosition);
        }
        scheduleReminder.setSelection(2);
        subjectColor.setText(formatColor(getColor(R.color.brand_primary)));
    }

    private void loadExistingSubjects() {
        List<Subject> subjects = subjectDao.getAll();
        hasExistingSubjects = !subjects.isEmpty();

        ArrayAdapter<Subject> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, new ArrayList<>(subjects));
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        existingSubjectSpinner.setAdapter(adapter);
        existingSubjectSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view,
                                               int position, long id) {
                        Object item = parent.getItemAtPosition(position);
                        selectedExistingSubject = item instanceof Subject
                                ? (Subject) item
                                : null;
                        if (isExistingSubjectMode) {
                            displaySubject(selectedExistingSubject);
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                        selectedExistingSubject = null;
                        if (isExistingSubjectMode) {
                            displaySubject(null);
                        }
                    }
                });

        View existingSubjectOption = findViewById(R.id.radio_existing_subject);
        existingSubjectOption.setEnabled(hasExistingSubjects);
        noExistingSubjectsMessage.setVisibility(
                hasExistingSubjects ? View.GONE : View.VISIBLE);
    }

    private void setExistingSubjectMode(boolean useExistingSubject) {
        if (scheduleBeingEdited != null || useExistingSubject == isExistingSubjectMode) {
            return;
        }

        if (useExistingSubject) {
            newSubjectDraft = readSubjectFields();
        }
        isExistingSubjectMode = useExistingSubject;
        existingSubjectPicker.setVisibility(useExistingSubject ? View.VISIBLE : View.GONE);
        setSubjectFieldsReadOnly(useExistingSubject);

        if (useExistingSubject) {
            updateSelectedExistingSubject();
        } else {
            displaySubject(newSubjectDraft);
            if (newSubjectDraft == null) {
                subjectColor.setText(formatColor(getColor(R.color.brand_primary)));
            }
        }
    }

    private void updateSelectedExistingSubject() {
        Object selectedItem = existingSubjectSpinner.getSelectedItem();
        selectedExistingSubject = selectedItem instanceof Subject
                ? (Subject) selectedItem
                : null;
        displaySubject(selectedExistingSubject);
    }

    private void setSubjectFieldsReadOnly(boolean readOnly) {
        setFieldReadOnly(subjectName, readOnly);
        setFieldReadOnly(subjectTeacher, readOnly);
        setFieldReadOnly(subjectColor, readOnly);
        setFieldReadOnly(subjectNote, readOnly);
    }

    private void setFieldReadOnly(TextInputEditText field, boolean readOnly) {
        field.setFocusable(!readOnly);
        field.setFocusableInTouchMode(!readOnly);
        field.setClickable(!readOnly);
        field.setCursorVisible(!readOnly);
        field.setLongClickable(!readOnly);
    }

    private void loadScheduleForEdit(long scheduleId) {
        scheduleBeingEdited = scheduleDao.getById(scheduleId);
        if (scheduleBeingEdited == null) {
            showMessage(R.string.error_schedule_not_found);
            finish();
            return;
        }

        subjectBeingEdited = subjectDao.getById(scheduleBeingEdited.getSubjectId());
        if (subjectBeingEdited == null) {
            showMessage(R.string.error_subject_not_found);
            finish();
            return;
        }

        int dayPosition = findDayPosition(scheduleBeingEdited.getDayOfWeek());
        int reminderPosition = findReminderPosition(scheduleBeingEdited.getRemindBefore());
        if (dayPosition < 0 || reminderPosition < 0) {
            showMessage(R.string.error_invalid_schedule_data);
            finish();
            return;
        }

        activityTitle.setText(R.string.title_edit_schedule);
        subjectMode.setVisibility(View.GONE);
        existingSubjectPicker.setVisibility(View.GONE);
        noExistingSubjectsMessage.setVisibility(View.GONE);
        subjectEditNote.setVisibility(View.VISIBLE);
        deleteSubjectButton.setVisibility(View.VISIBLE);
        setSubjectFieldsReadOnly(false);
        displaySubject(subjectBeingEdited);
        scheduleDay.setSelection(dayPosition);
        scheduleStartTime.setText(scheduleBeingEdited.getStartTime());
        scheduleEndTime.setText(scheduleBeingEdited.getEndTime());
        scheduleRoom.setText(scheduleBeingEdited.getRoom());
        scheduleReminder.setSelection(reminderPosition);
    }

    private void saveScheduleFromForm() {
        if (isSaving) {
            return;
        }
        setSaving(true);

        Subject subject = getSelectedSubject();
        if (subject == null) {
            showSaveError(R.string.error_select_subject);
            return;
        }

        boolean isCreatingSubject = scheduleBeingEdited == null && !isExistingSubjectMode;
        boolean isEditingSchedule = scheduleBeingEdited != null;
        if (isEditingSchedule) {
            subjectBeingEdited.setName(readText(subjectName));
            subjectBeingEdited.setTeacher(readText(subjectTeacher));
            subjectBeingEdited.setColor(readText(subjectColor));
            subjectBeingEdited.setNote(readText(subjectNote));
        }
        if (isCreatingSubject || isEditingSchedule) {
            subject.setName(subject.getName() == null ? "" : subject.getName().trim());
            String subjectError = ScheduleValidator.validateSubject(subject);
            if (subjectError != null) {
                showSaveError(subjectError);
                return;
            }
            if (!ScheduleValidator.isValidSubjectColor(subject.getColor())) {
                showSaveError(R.string.error_invalid_subject_color);
                return;
            }
        }

        long subjectId = scheduleBeingEdited != null
                ? scheduleBeingEdited.getSubjectId()
                : subject.getId();
        Schedule schedule = new Schedule(
                subjectId,
                getSelectedDay(),
                readText(scheduleStartTime),
                readText(scheduleEndTime),
                readText(scheduleRoom),
                getSelectedReminder());
        if (scheduleBeingEdited != null) {
            schedule.setId(scheduleBeingEdited.getId());
        }

        String scheduleError = ScheduleValidator.validateSchedule(schedule);
        if (scheduleError != null) {
            showSaveError(scheduleError);
            return;
        }

        Schedule conflict;
        try {
            conflict = ScheduleValidator.findConflict(
                    schedule, scheduleDao.getByDay(schedule.getDayOfWeek()));
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to check schedule conflicts.", exception);
            showSaveError(R.string.error_schedule_save_failed);
            return;
        }
        if (conflict != null) {
            showConflictDialog(schedule, conflict);
            return;
        }

        persistSchedule(schedule);
    }

    private void showConflictDialog(Schedule schedule, Schedule conflict) {
        String message = getString(
                R.string.message_schedule_conflict,
                conflict.getSubjectName(),
                conflict.getStartTime(),
                conflict.getEndTime());

        new AlertDialog.Builder(this)
                .setTitle(R.string.title_schedule_conflict)
                .setMessage(message)
                .setNegativeButton(R.string.action_edit_again,
                        (dialog, which) -> setSaving(false))
                .setPositiveButton(R.string.action_save_anyway,
                        (dialog, which) -> persistSchedule(schedule))
                .setOnCancelListener(dialog -> setSaving(false))
                .show();
    }

    private void persistSchedule(Schedule schedule) {
        try {
            if (scheduleBeingEdited == null && !isExistingSubjectMode) {
                Subject subject = getSelectedSubject();
                SubjectScheduleDao.Result result = subjectScheduleDao
                        .insertSubjectWithSchedule(subject, schedule);
                if (!result.isSuccess()) {
                    Log.e(TAG, "Failed to save subject and schedule: "
                            + result.getErrorCode(), result.getCause());
                    showSaveError(result.getErrorCode()
                            == SubjectScheduleDao.ErrorCode.INVALID_ARGUMENT
                            ? R.string.error_invalid_subject_schedule
                            : R.string.error_subject_schedule_save_failed);
                    return;
                }
            } else if (scheduleBeingEdited != null) {
                SubjectScheduleDao.Result result = subjectScheduleDao
                        .updateSubjectAndSchedule(getSelectedSubject(), schedule);
                if (!result.isSuccess()) {
                    Log.e(TAG, "Failed to update subject and schedule: "
                            + result.getErrorCode(), result.getCause());
                    showSaveError(result.getErrorCode()
                            == SubjectScheduleDao.ErrorCode.INVALID_ARGUMENT
                            ? R.string.error_invalid_subject_schedule
                            : R.string.error_subject_schedule_update_failed);
                    return;
                }
            } else {
                long insertedId = scheduleDao.insert(schedule);
                if (insertedId <= 0) {
                    showSaveError(R.string.error_schedule_save_failed);
                    return;
                }
            }

            // Chỉ đặt báo thức sau khi CSDL đã xác nhận insert/update và schedule có ID.
            ReminderScheduler.ScheduleResult reminderResult =
                    ReminderScheduler.scheduleReminder(this, schedule);
            if (reminderResult == ReminderScheduler.ScheduleResult.SCHEDULED_INEXACT) {
                showMessage(R.string.reminder_inexact_warning);
            } else if (reminderResult == ReminderScheduler.ScheduleResult.PERMISSION_REQUIRED) {
                showMessage(R.string.info_schedule_saved_exact_alarm_required);
            } else if (reminderResult == ReminderScheduler.ScheduleResult.FAILED) {
                showMessage(R.string.info_schedule_saved_reminder_failed);
            } else {
                showMessage(R.string.info_schedule_saved);
            }
            setResult(RESULT_OK);
            finish();
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to save schedule.", exception);
            showSaveError(R.string.error_schedule_save_failed);
        }
    }

    private void showDeleteSubjectConfirmation() {
        if (subjectBeingEdited == null) {
            return;
        }

        int scheduleCount;
        int examCount;
        int assignmentCount;
        try {
            long subjectId = subjectBeingEdited.getId();
            scheduleCount = scheduleDao.countBySubject(subjectId);
            examCount = examDao.countBySubject(subjectId);
            assignmentCount = assignmentDao.countBySubject(subjectId);
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to count records for subject deletion.", exception);
            showMessage(R.string.error_subject_delete_counts_failed);
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.title_delete_subject_confirmation)
                .setMessage(getString(
                        R.string.message_delete_subject_confirmation,
                        subjectBeingEdited.getName(),
                        scheduleCount,
                        examCount,
                        assignmentCount))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete_subject,
                        (dialog, which) -> deleteSubject(subjectBeingEdited))
                .show();
    }

    private void deleteSubject(Subject subject) {
        List<Schedule> schedules;
        List<Exam> exams;
        List<Assignment> assignments;
        try {
            schedules = scheduleDao.getBySubject(subject.getId());
            exams = examDao.getBySubject(subject.getId());
            assignments = assignmentDao.getBySubject(subject.getId());
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to load related records before deleting subject "
                    + subject.getId(), exception);
            showMessage(R.string.error_subject_delete_failed);
            return;
        }

        final int deletedRows;
        try {
            deletedRows = subjectDao.delete(subject.getId());
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to delete subject " + subject.getId(), exception);
            showMessage(R.string.error_subject_delete_failed);
            return;
        }
        if (deletedRows <= 0) {
            showMessage(R.string.error_subject_delete_failed);
            return;
        }

        boolean reminderCancellationFailed = false;
        for (Schedule schedule : schedules) {
            try {
                ReminderScheduler.cancelReminder(this, schedule.getId());
            } catch (RuntimeException exception) {
                reminderCancellationFailed = true;
                Log.e(TAG, "Failed to cancel reminder for deleted schedule "
                        + schedule.getId(), exception);
            }
        }

        for (Exam exam : exams) {
            ReminderScheduler.ScheduleResult result =
                    ReminderScheduler.cancelExamReminder(this, exam.getId());
            if (result == ReminderScheduler.ScheduleResult.FAILED
                    || result == ReminderScheduler.ScheduleResult.PERMISSION_REQUIRED) {
                reminderCancellationFailed = true;
                Log.e(TAG, "Failed to cancel reminder for deleted exam " + exam.getId());
            }
        }
        for (Assignment assignment : assignments) {
            ReminderScheduler.ScheduleResult result =
                    ReminderScheduler.cancelAssignmentReminder(this, assignment.getId());
            if (result == ReminderScheduler.ScheduleResult.FAILED
                    || result == ReminderScheduler.ScheduleResult.PERMISSION_REQUIRED) {
                reminderCancellationFailed = true;
                Log.e(TAG, "Failed to cancel reminder for deleted assignment "
                        + assignment.getId());
            }
        }

        setResult(RESULT_OK);
        if (reminderCancellationFailed) {
            showMessage(R.string.warning_subject_deleted_reminders_failed);
        } else {
            Toast.makeText(this, R.string.info_subject_deleted, Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    private void showSaveError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        setSaving(false);
    }

    private void showSaveError(int messageResource) {
        showMessage(messageResource);
        setSaving(false);
    }

    private void setSaving(boolean saving) {
        isSaving = saving;
        saveButton.setEnabled(!saving);
    }

    private Subject getSelectedSubject() {
        if (scheduleBeingEdited != null) {
            return subjectBeingEdited;
        }
        if (isExistingSubjectMode) {
            updateSelectedExistingSubject();
            return selectedExistingSubject;
        }
        return readSubjectFields();
    }

    private Subject readSubjectFields() {
        return new Subject(
                readText(subjectName),
                readText(subjectTeacher),
                readText(subjectColor),
                readText(subjectNote));
    }

    private void displaySubject(Subject subject) {
        if (subject == null) {
            subjectName.setText("");
            subjectTeacher.setText("");
            subjectColor.setText("");
            subjectNote.setText("");
            return;
        }
        subjectName.setText(subject.getName());
        subjectTeacher.setText(subject.getTeacher());
        subjectColor.setText(subject.getColor());
        subjectNote.setText(subject.getNote());
    }

    private void showTimePicker(EditText target) {
        int minutes = DateTimeUtils.timeToMinutes(readText(target));
        Calendar now = Calendar.getInstance();
        int hour = minutes < 0 ? now.get(Calendar.HOUR_OF_DAY) : minutes / 60;
        int minute = minutes < 0 ? now.get(Calendar.MINUTE) : minutes % 60;

        new TimePickerDialog(this, (timePicker, selectedHour, selectedMinute) ->
                target.setText(DateTimeUtils.formatTime(selectedHour, selectedMinute)),
                hour, minute, true).show();
    }

    private int getSelectedDay() {
        int position = scheduleDay.getSelectedItemPosition();
        if (position < 0 || position >= DateTimeUtils.WEEK_DAYS.length) {
            return -1;
        }
        return DateTimeUtils.WEEK_DAYS[position];
    }

    private int getSelectedReminder() {
        int position = scheduleReminder.getSelectedItemPosition();
        if (position < 0 || position >= REMINDER_OPTIONS.length) {
            return -1;
        }
        return REMINDER_OPTIONS[position];
    }

    private int findDayPosition(int dayOfWeek) {
        for (int position = 0; position < DateTimeUtils.WEEK_DAYS.length; position++) {
            if (DateTimeUtils.WEEK_DAYS[position] == dayOfWeek) {
                return position;
            }
        }
        return -1;
    }

    private int findReminderPosition(int reminderBefore) {
        for (int position = 0; position < REMINDER_OPTIONS.length; position++) {
            if (REMINDER_OPTIONS[position] == reminderBefore) {
                return position;
            }
        }
        return -1;
    }

    private String readText(EditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    private String formatColor(int color) {
        return String.format(Locale.US, "#%06X", color & 0xFFFFFF);
    }

    private void showMessage(int messageResource) {
        Toast.makeText(this, messageResource, Toast.LENGTH_LONG).show();
    }
}
