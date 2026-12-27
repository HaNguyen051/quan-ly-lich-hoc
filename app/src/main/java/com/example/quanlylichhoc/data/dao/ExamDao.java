package com.example.quanlylichhoc.data.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.quanlylichhoc.data.DatabaseHelper;
import com.example.quanlylichhoc.data.DatabaseHelper.Exams;
import com.example.quanlylichhoc.data.DatabaseHelper.Subjects;
import com.example.quanlylichhoc.data.model.Exam;

import java.util.ArrayList;
import java.util.List;

/**
 * Thêm / sửa / xóa / đọc lịch thi trong bảng "exams".
 * Các hàm đọc JOIN với subjects nên Exam trả về có sẵn subjectName.
 */
public class ExamDao {

    private static final String SELECT_WITH_SUBJECT =
            "SELECT e.*, sub." + Subjects.NAME + " AS subject_name"
                    + " FROM " + Exams.TABLE + " e"
                    + " JOIN " + Subjects.TABLE + " sub ON e." + Exams.SUBJECT_ID + " = sub." + Subjects.ID;

    private static final String ORDER_BY_DATE =
            " ORDER BY e." + Exams.EXAM_DATE + ", e." + Exams.EXAM_TIME;

    private final DatabaseHelper dbHelper;

    public ExamDao(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    /** Thêm lịch thi mới. Trả về id vừa tạo, hoặc -1 nếu lỗi. */
    public long insert(Exam exam) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long id = db.insert(Exams.TABLE, null, toContentValues(exam));
        exam.setId(id);
        return id;
    }

    /** Cập nhật lịch thi theo id. */
    public int update(Exam exam) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.update(Exams.TABLE, toContentValues(exam),
                Exams.ID + " = ?", new String[]{String.valueOf(exam.getId())});
    }

    /** Xóa lịch thi theo id. */
    public int delete(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(Exams.TABLE, Exams.ID + " = ?", new String[]{String.valueOf(id)});
    }

    /** Lấy 1 lịch thi theo id, trả về null nếu không có. */
    public Exam getById(long id) {
        List<Exam> list = query(" WHERE e." + Exams.ID + " = ?", String.valueOf(id));
        return list.isEmpty() ? null : list.get(0);
    }

    /** Lấy tất cả lịch thi, sắp theo ngày giờ thi. */
    public List<Exam> getAll() {
        return query("");
    }

    /** Lấy các lịch thi của một môn. */
    public List<Exam> getBySubject(long subjectId) {
        return query(" WHERE e." + Exams.SUBJECT_ID + " = ?", String.valueOf(subjectId));
    }

    /**
     * Lấy các lịch thi từ ngày fromDate trở đi (dùng cho mục "Lịch thi sắp tới").
     *
     * @param fromDate dạng "yyyy-MM-dd", vd DateTimeUtils.today()
     */
    public List<Exam> getUpcoming(String fromDate) {
        return query(" WHERE e." + Exams.EXAM_DATE + " >= ?", fromDate);
    }

    /** Lấy lịch thi diễn ra đúng ngày được truyền vào. */
    public List<Exam> getByDate(String examDate) {
        return query(" WHERE e." + Exams.EXAM_DATE + " = ?", examDate);
    }

    /** Đếm số lịch thi của một môn. */
    public int countBySubject(long subjectId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM " + Exams.TABLE
                + " WHERE " + Exams.SUBJECT_ID + " = ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(subjectId)})) {
            if (!cursor.moveToFirst()) {
                throw new IllegalStateException("Exam count query returned no result.");
            }
            return cursor.getInt(0);
        }
    }

    // ===================== Hàm phụ =====================

    private List<Exam> query(String where, String... args) {
        List<Exam> result = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(SELECT_WITH_SUBJECT + where + ORDER_BY_DATE, args)) {
            while (c.moveToNext()) {
                result.add(fromCursor(c));
            }
        }
        return result;
    }

    private ContentValues toContentValues(Exam e) {
        ContentValues v = new ContentValues();
        v.put(Exams.SUBJECT_ID, e.getSubjectId());
        v.put(Exams.EXAM_DATE, e.getExamDate());
        v.put(Exams.EXAM_TIME, e.getExamTime());
        v.put(Exams.ROOM, e.getRoom());
        v.put(Exams.EXAM_TYPE, e.getExamType());
        return v;
    }

    private Exam fromCursor(Cursor c) {
        Exam e = new Exam();
        e.setId(c.getLong(c.getColumnIndexOrThrow(Exams.ID)));
        e.setSubjectId(c.getLong(c.getColumnIndexOrThrow(Exams.SUBJECT_ID)));
        e.setExamDate(c.getString(c.getColumnIndexOrThrow(Exams.EXAM_DATE)));
        e.setExamTime(c.getString(c.getColumnIndexOrThrow(Exams.EXAM_TIME)));
        e.setRoom(c.getString(c.getColumnIndexOrThrow(Exams.ROOM)));
        e.setExamType(c.getString(c.getColumnIndexOrThrow(Exams.EXAM_TYPE)));
        e.setSubjectName(c.getString(c.getColumnIndexOrThrow("subject_name")));
        return e;
    }
}
