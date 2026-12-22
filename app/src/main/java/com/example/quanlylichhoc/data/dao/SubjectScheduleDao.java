package com.example.quanlylichhoc.data.dao;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import com.example.quanlylichhoc.data.DatabaseHelper;
import com.example.quanlylichhoc.data.model.Schedule;
import com.example.quanlylichhoc.data.model.Subject;

/**
 * Lưu môn học mới và buổi học đầu tiên trong cùng một transaction.
 * Phụ trách: Đào Trung Hiếu.
 */
public class SubjectScheduleDao {

    public enum ErrorCode {
        SUCCESS,
        SUBJECT_INSERT_FAILED,
        SCHEDULE_INSERT_FAILED,
        SUBJECT_UPDATE_FAILED,
        SCHEDULE_UPDATE_FAILED,
        DATABASE_ERROR,
        INVALID_ARGUMENT
    }

    public static final class Result {
        private final ErrorCode errorCode;
        private final long subjectId;
        private final long scheduleId;
        private final RuntimeException cause;

        private Result(ErrorCode errorCode, long subjectId, long scheduleId,
                       RuntimeException cause) {
            this.errorCode = errorCode;
            this.subjectId = subjectId;
            this.scheduleId = scheduleId;
            this.cause = cause;
        }

        public boolean isSuccess() { return errorCode == ErrorCode.SUCCESS; }
        public ErrorCode getErrorCode() { return errorCode; }
        public long getSubjectId() { return subjectId; }
        public long getScheduleId() { return scheduleId; }
        public RuntimeException getCause() { return cause; }
    }

    private final DatabaseHelper dbHelper;
    private final SubjectDao subjectDao;
    private final ScheduleDao scheduleDao;

    public SubjectScheduleDao(Context context) {
        dbHelper = DatabaseHelper.getInstance(context);
        subjectDao = new SubjectDao(context);
        scheduleDao = new ScheduleDao(context);
    }

    /**
     * Inserts both records using exactly one writable SQLiteDatabase and transaction.
     * Model IDs are changed only after endTransaction has completed successfully.
     */
    public Result insertSubjectWithSchedule(Subject subject, Schedule schedule) {
        if (subject == null || schedule == null || subject.getName() == null
                || schedule.getStartTime() == null || schedule.getEndTime() == null) {
            return failure(ErrorCode.INVALID_ARGUMENT, null);
        }

        long originalSubjectId = subject.getId();
        long originalScheduleId = schedule.getId();
        long originalScheduleSubjectId = schedule.getSubjectId();
        SQLiteDatabase db = null;
        long subjectId = -1L;
        long scheduleId = -1L;
        ErrorCode errorCode = ErrorCode.DATABASE_ERROR;
        RuntimeException cause = null;
        boolean committed = false;

        try {
            db = dbHelper.getWritableDatabase();
            db.beginTransaction();

            subjectId = subjectDao.insert(db, subject);
            if (subjectId <= 0) {
                errorCode = ErrorCode.SUBJECT_INSERT_FAILED;
            } else {
                schedule.setSubjectId(subjectId);
                scheduleId = scheduleDao.insert(db, schedule);
                if (scheduleId <= 0) {
                    errorCode = ErrorCode.SCHEDULE_INSERT_FAILED;
                } else {
                    db.setTransactionSuccessful();
                    committed = true;
                    errorCode = ErrorCode.SUCCESS;
                }
            }
        } catch (RuntimeException exception) {
            cause = exception;
            errorCode = ErrorCode.DATABASE_ERROR;
        } finally {
            if (db != null && db.inTransaction()) {
                db.endTransaction();
            }
        }

        if (committed) {
            subject.setId(subjectId);
            schedule.setSubjectId(subjectId);
            schedule.setId(scheduleId);
            return new Result(ErrorCode.SUCCESS, subjectId, scheduleId, null);
        }

        subject.setId(originalSubjectId);
        schedule.setId(originalScheduleId);
        schedule.setSubjectId(originalScheduleSubjectId);
        return failure(errorCode, cause);
    }

    /**
     * Cập nhật thông tin môn học và một buổi học trong cùng transaction.
     */
    public Result updateSubjectAndSchedule(Subject subject, Schedule schedule) {
        if (subject == null || schedule == null || subject.getId() <= 0
                || schedule.getId() <= 0 || schedule.getSubjectId() != subject.getId()
                || subject.getName() == null || subject.getColor() == null
                || schedule.getStartTime() == null || schedule.getEndTime() == null) {
            return failure(ErrorCode.INVALID_ARGUMENT, null);
        }

        SQLiteDatabase db = null;
        ErrorCode errorCode = ErrorCode.DATABASE_ERROR;
        RuntimeException cause = null;
        boolean committed = false;

        try {
            db = dbHelper.getWritableDatabase();
            db.beginTransaction();

            if (subjectDao.update(db, subject) != 1) {
                errorCode = ErrorCode.SUBJECT_UPDATE_FAILED;
            } else if (scheduleDao.update(db, schedule) != 1) {
                errorCode = ErrorCode.SCHEDULE_UPDATE_FAILED;
            } else {
                db.setTransactionSuccessful();
                committed = true;
                errorCode = ErrorCode.SUCCESS;
            }
        } catch (RuntimeException exception) {
            cause = exception;
            errorCode = ErrorCode.DATABASE_ERROR;
        } finally {
            if (db != null && db.inTransaction()) {
                try {
                    db.endTransaction();
                } catch (RuntimeException exception) {
                    cause = exception;
                    errorCode = ErrorCode.DATABASE_ERROR;
                    committed = false;
                }
            }
        }

        if (committed) {
            return new Result(ErrorCode.SUCCESS, subject.getId(), schedule.getId(), null);
        }
        return failure(errorCode, cause);
    }

    private Result failure(ErrorCode errorCode, RuntimeException cause) {
        return new Result(errorCode, -1L, -1L, cause);
    }
}
