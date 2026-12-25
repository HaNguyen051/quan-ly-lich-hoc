package com.example.quanlylichhoc.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.dao.AssignmentDao;
import com.example.quanlylichhoc.data.dao.ExamDao;
import com.example.quanlylichhoc.data.dao.ScheduleDao;
import com.example.quanlylichhoc.data.dao.SubjectDao;
import com.example.quanlylichhoc.data.model.Assignment;
import com.example.quanlylichhoc.data.model.Exam;
import com.example.quanlylichhoc.data.model.Schedule;
import com.example.quanlylichhoc.data.model.Subject;
import com.example.quanlylichhoc.util.DateTimeUtils;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Thay thế toàn bộ dữ liệu bằng bộ dữ liệu mẫu dành cho trình diễn.
 */
public final class SampleData {

    public static final class Result {
        private final boolean success;
        private final RuntimeException cause;

        private Result(boolean success, RuntimeException cause) {
            this.success = success;
            this.cause = cause;
        }

        public boolean isSuccess() {
            return success;
        }

        public RuntimeException getCause() {
            return cause;
        }
    }

    private SampleData() {
    }

    /** Xóa dữ liệu hiện có rồi nạp bộ mẫu trong cùng một transaction. */
    public static Result replaceWithSamples(Context context) {
        return runTransaction(context, true);
    }

    /** Xóa toàn bộ môn học và dữ liệu liên quan trong cùng một transaction. */
    public static Result clearAll(Context context) {
        return runTransaction(context, false);
    }

    private static Result runTransaction(Context context, boolean insertSamples) {
        if (context == null) {
            return new Result(false, new IllegalArgumentException("Context is required."));
        }

        SubjectDao subjectDao = new SubjectDao(context);
        ScheduleDao scheduleDao = new ScheduleDao(context);
        ExamDao examDao = new ExamDao(context);
        AssignmentDao assignmentDao = new AssignmentDao(context);
        SQLiteDatabase db = null;
        RuntimeException cause = null;
        boolean transactionMarkedSuccessful = false;

        try {
            db = DatabaseHelper.getInstance(context).getWritableDatabase();
            db.beginTransaction();
            deleteExistingSubjects(subjectDao);
            if (insertSamples) {
                insertSamples(context, subjectDao, scheduleDao, examDao, assignmentDao);
            }
            db.setTransactionSuccessful();
            transactionMarkedSuccessful = true;
        } catch (RuntimeException exception) {
            cause = exception;
        } finally {
            if (db != null && db.inTransaction()) {
                try {
                    db.endTransaction();
                } catch (RuntimeException exception) {
                    if (cause == null) {
                        cause = exception;
                    } else {
                        cause.addSuppressed(exception);
                    }
                }
            }
        }

        if (!transactionMarkedSuccessful && cause == null) {
            cause = new IllegalStateException("Sample-data transaction did not complete.");
        }
        return transactionMarkedSuccessful && cause == null
                ? new Result(true, null)
                : new Result(false, cause);
    }

    private static void deleteExistingSubjects(SubjectDao subjectDao) {
        List<Subject> subjects = subjectDao.getAll();
        for (Subject subject : subjects) {
            if (subjectDao.delete(subject.getId()) <= 0) {
                throw new IllegalStateException(
                        "Could not delete existing subject " + subject.getId());
            }
        }
    }

    private static void insertSamples(Context context, SubjectDao subjectDao,
                                      ScheduleDao scheduleDao, ExamDao examDao,
                                      AssignmentDao assignmentDao) {
        Calendar today = Calendar.getInstance();
        int todayDay = today.get(Calendar.DAY_OF_WEEK);

        Subject mobileProgramming = insertSubject(subjectDao,
                "Lập trình di động", "Nguyễn Văn A",
                colorHex(context, R.color.brand_primary));
        Subject database = insertSubject(subjectDao,
                "Cơ sở dữ liệu", "Nguyễn Văn B",
                colorHex(context, R.color.brand_accent));
        Subject networking = insertSubject(subjectDao,
                "Mạng máy tính", "Nguyễn Văn C",
                colorHex(context, R.color.brand_danger));
        Subject softwareEngineering = insertSubject(subjectDao,
                "Kỹ thuật phần mềm", "Nguyễn Văn D",
                colorHex(context, R.color.brand_primary));
        Subject technicalEnglish = insertSubject(subjectDao,
                "Tiếng Anh chuyên ngành", "Nguyễn Thị E",
                colorHex(context, R.color.brand_accent));

        Subject[] weeklySubjects = {
                mobileProgramming, database, networking,
                softwareEngineering, technicalEnglish
        };
        String[] weeklyRooms = {
                "A2.301", "B1.204", "C3.105", "A1.202", "B2.103"
        };
        String[] startTimes = {"07:00", "09:45", "13:00"};
        String[] endTimes = {"09:30", "11:15", "15:30"};

        for (int dayIndex = 0; dayIndex < DateTimeUtils.WEEK_DAYS.length; dayIndex++) {
            int day = DateTimeUtils.WEEK_DAYS[dayIndex];
            if (day == todayDay) {
                insertSchedule(scheduleDao, mobileProgramming, day,
                        startTimes[0], endTimes[0], weeklyRooms[0], 15);
                insertSchedule(scheduleDao, database, day,
                        startTimes[1], endTimes[1], weeklyRooms[1], 15);
                insertSchedule(scheduleDao, networking, day,
                        startTimes[2], endTimes[2], weeklyRooms[2], 15);
                continue;
            }

            for (int slot = 0; slot < startTimes.length; slot++) {
                int subjectIndex = (dayIndex + slot) % weeklySubjects.length;
                insertSchedule(scheduleDao, weeklySubjects[subjectIndex], day,
                        startTimes[slot], endTimes[slot], weeklyRooms[subjectIndex],
                        subjectIndex < 3 ? 15 : 0);
            }
        }

        Assignment projectReport = new Assignment(
                mobileProgramming.getId(), "Báo cáo đồ án",
                dateAfter(today, 2, "23:59"));
        insertAssignment(assignmentDao, projectReport);

        Assignment sqlExercise = new Assignment(
                database.getId(), "Bài tập SQL tuần 5",
                dateAfter(today, 5, "23:59"));
        insertAssignment(assignmentDao, sqlExercise);

        Assignment presentationSlides = new Assignment(
                softwareEngineering.getId(), "Slide thuyết trình",
                dateAfter(today, 1, "23:59"));
        presentationSlides.setDone(true);
        insertAssignment(assignmentDao, presentationSlides);

        Exam midterm = new Exam(networking.getId(),
                dateAfter(today, 3, null), "07:30", "C3.105", "Giữa kỳ");
        if (examDao.insert(midterm) <= 0) {
            throw new IllegalStateException("Could not insert sample exam.");
        }

        Assignment finalProject = new Assignment(
                mobileProgramming.getId(), "Dự án cuối kỳ",
                "2026-12-29 23:59");
        insertAssignment(assignmentDao, finalProject);

        Exam finalExam = new Exam(database.getId(),
                "2026-12-29", "08:00", "A2.301", "Cuối kỳ");
        if (examDao.insert(finalExam) <= 0) {
            throw new IllegalStateException("Could not insert sample exam.");
        }
    }

    private static Subject insertSubject(SubjectDao subjectDao, String name,
                                         String teacher, String color) {
        Subject subject = new Subject(name, teacher, color, "");
        if (subjectDao.insert(subject) <= 0) {
            throw new IllegalStateException("Could not insert sample subject: " + name);
        }
        return subject;
    }

    private static void insertSchedule(ScheduleDao scheduleDao, Subject subject, int day,
                                       String start, String end, String room,
                                       int remindBefore) {
        Schedule schedule = new Schedule(
                subject.getId(), day, start, end, room, remindBefore);
        if (scheduleDao.insert(schedule) <= 0) {
            throw new IllegalStateException(
                    "Could not insert sample schedule for " + subject.getName());
        }
    }

    private static void insertAssignment(AssignmentDao assignmentDao, Assignment assignment) {
        if (assignmentDao.insert(assignment) <= 0) {
            throw new IllegalStateException(
                    "Could not insert sample assignment: " + assignment.getTitle());
        }
    }

    private static String dateAfter(Calendar today, int days, String time) {
        Calendar date = (Calendar) today.clone();
        date.add(Calendar.DAY_OF_YEAR, days);
        String result = DateTimeUtils.format(date, DateTimeUtils.PATTERN_DATE);
        return time == null ? result : result + " " + time;
    }

    private static String colorHex(Context context, int colorResource) {
        return String.format(Locale.US, "#%06X",
                context.getColor(colorResource) & 0xFFFFFF);
    }
}
