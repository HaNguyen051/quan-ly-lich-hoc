package com.example.quanlylichhoc.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * Tạo và quản lý file CSDL SQLite của app (thiết kế ở slide 8).
 *
 * <p>Gồm 4 bảng: subjects (môn học), schedules (lịch học), exams (lịch thi),
 * assignments (bài tập). 3 bảng sau liên kết tới subjects qua subject_id (quan hệ 1 - n).</p>
 *
 * <p>Cách dùng: KHÔNG tự new DatabaseHelper, hãy gọi {@link #getInstance(Context)}
 * (thường các DAO đã làm sẵn việc này).</p>
 *
 * <p>Khi cần thêm/sửa cột: sửa câu CREATE bên dưới rồi TĂNG {@link #DATABASE_VERSION} lên 1,
 * nếu không app trên máy cũ sẽ không tạo lại bảng.</p>
 *
 * Phụ trách: Nguyễn Văn Hà
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "quan_ly_lich_hoc.db";
    public static final int DATABASE_VERSION = 1;

    // ===================== Tên bảng và tên cột =====================
    // Dùng các hằng số này trong DAO thay vì gõ tay chuỗi, tránh gõ sai tên cột.

    /** Bảng môn học. */
    public static final class Subjects {
        public static final String TABLE = "subjects";
        public static final String ID = "id";
        public static final String NAME = "name";
        public static final String TEACHER = "teacher";
        public static final String COLOR = "color";   // mã màu dạng "#1F7A6C"
        public static final String NOTE = "note";
    }

    /** Bảng lịch học (mỗi dòng là một buổi học lặp lại hằng tuần). */
    public static final class Schedules {
        public static final String TABLE = "schedules";
        public static final String ID = "id";
        public static final String SUBJECT_ID = "subject_id";
        public static final String DAY_OF_WEEK = "day_of_week";     // xem DateTimeUtils: 2 = Thứ 2 ... 7 = Thứ 7, 1 = CN
        public static final String START_TIME = "start_time";       // "HH:mm"
        public static final String END_TIME = "end_time";           // "HH:mm"
        public static final String ROOM = "room";
        public static final String REMIND_BEFORE = "remind_before"; // số phút nhắc trước, 0 = tắt nhắc
    }

    /** Bảng lịch thi. */
    public static final class Exams {
        public static final String TABLE = "exams";
        public static final String ID = "id";
        public static final String SUBJECT_ID = "subject_id";
        public static final String EXAM_DATE = "exam_date";  // "yyyy-MM-dd"
        public static final String EXAM_TIME = "exam_time";  // "HH:mm"
        public static final String ROOM = "room";
        public static final String EXAM_TYPE = "exam_type";  // vd: "Giữa kỳ", "Cuối kỳ", "Vấn đáp"
    }

    /** Bảng bài tập / deadline. */
    public static final class Assignments {
        public static final String TABLE = "assignments";
        public static final String ID = "id";
        public static final String SUBJECT_ID = "subject_id";
        public static final String TITLE = "title";
        public static final String DEADLINE = "deadline";    // "yyyy-MM-dd HH:mm"
        public static final String IS_DONE = "is_done";      // 0 = chưa xong, 1 = đã xong
    }

    // ===================== Câu lệnh tạo bảng =====================

    private static final String SQL_CREATE_SUBJECTS =
            "CREATE TABLE " + Subjects.TABLE + " ("
                    + Subjects.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + Subjects.NAME + " TEXT NOT NULL, "
                    + Subjects.TEACHER + " TEXT, "
                    + Subjects.COLOR + " TEXT, "
                    + Subjects.NOTE + " TEXT)";

    // ON DELETE CASCADE: xóa môn học thì tự xóa luôn lịch học, lịch thi, bài tập của môn đó
    private static final String SQL_CREATE_SCHEDULES =
            "CREATE TABLE " + Schedules.TABLE + " ("
                    + Schedules.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + Schedules.SUBJECT_ID + " INTEGER NOT NULL, "
                    + Schedules.DAY_OF_WEEK + " INTEGER NOT NULL, "
                    + Schedules.START_TIME + " TEXT NOT NULL, "
                    + Schedules.END_TIME + " TEXT NOT NULL, "
                    + Schedules.ROOM + " TEXT, "
                    + Schedules.REMIND_BEFORE + " INTEGER NOT NULL DEFAULT 15, "
                    + "FOREIGN KEY (" + Schedules.SUBJECT_ID + ") REFERENCES "
                    + Subjects.TABLE + "(" + Subjects.ID + ") ON DELETE CASCADE)";

    private static final String SQL_CREATE_EXAMS =
            "CREATE TABLE " + Exams.TABLE + " ("
                    + Exams.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + Exams.SUBJECT_ID + " INTEGER NOT NULL, "
                    + Exams.EXAM_DATE + " TEXT NOT NULL, "
                    + Exams.EXAM_TIME + " TEXT, "
                    + Exams.ROOM + " TEXT, "
                    + Exams.EXAM_TYPE + " TEXT, "
                    + "FOREIGN KEY (" + Exams.SUBJECT_ID + ") REFERENCES "
                    + Subjects.TABLE + "(" + Subjects.ID + ") ON DELETE CASCADE)";

    private static final String SQL_CREATE_ASSIGNMENTS =
            "CREATE TABLE " + Assignments.TABLE + " ("
                    + Assignments.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + Assignments.SUBJECT_ID + " INTEGER NOT NULL, "
                    + Assignments.TITLE + " TEXT NOT NULL, "
                    + Assignments.DEADLINE + " TEXT NOT NULL, "
                    + Assignments.IS_DONE + " INTEGER NOT NULL DEFAULT 0, "
                    + "FOREIGN KEY (" + Assignments.SUBJECT_ID + ") REFERENCES "
                    + Subjects.TABLE + "(" + Subjects.ID + ") ON DELETE CASCADE)";

    // ===================== Singleton =====================

    private static DatabaseHelper instance;

    /** Lấy đối tượng DatabaseHelper dùng chung cho cả app. */
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            // Dùng ApplicationContext để không giữ tham chiếu tới Activity (tránh rò rỉ bộ nhớ)
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // SQLite mặc định TẮT khóa ngoại, phải bật thì ON DELETE CASCADE mới chạy
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_SUBJECTS);
        db.execSQL(SQL_CREATE_SCHEDULES);
        db.execSQL(SQL_CREATE_EXAMS);
        db.execSQL(SQL_CREATE_ASSIGNMENTS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Giai đoạn phát triển: xóa hết rồi tạo lại cho đơn giản (sẽ MẤT dữ liệu cũ).
        db.execSQL("DROP TABLE IF EXISTS " + Assignments.TABLE);
        db.execSQL("DROP TABLE IF EXISTS " + Exams.TABLE);
        db.execSQL("DROP TABLE IF EXISTS " + Schedules.TABLE);
        db.execSQL("DROP TABLE IF EXISTS " + Subjects.TABLE);
        onCreate(db);
    }
}
