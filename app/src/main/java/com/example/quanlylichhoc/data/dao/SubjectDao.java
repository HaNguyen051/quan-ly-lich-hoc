package com.example.quanlylichhoc.data.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.quanlylichhoc.data.DatabaseHelper;
import com.example.quanlylichhoc.data.DatabaseHelper.Subjects;
import com.example.quanlylichhoc.data.model.Subject;

import java.util.ArrayList;
import java.util.List;

/**
 * Thêm / sửa / xóa / đọc môn học trong bảng "subjects".
 *
 * <p>Cách dùng trong Activity/Fragment:</p>
 * <pre>
 *     SubjectDao subjectDao = new SubjectDao(requireContext());
 *     long newId = subjectDao.insert(new Subject("Lập trình di động", "Nguyễn Văn A", "#1F7A6C", ""));
 *     List&lt;Subject&gt; all = subjectDao.getAll();
 * </pre>
 */
public class SubjectDao {

    private final DatabaseHelper dbHelper;

    public SubjectDao(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    /** Thêm môn học mới. Trả về id vừa tạo, hoặc -1 nếu lỗi. */
    public long insert(Subject subject) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long id = insert(db, subject);
        subject.setId(id);
        return id;
    }

    /** Inserts using a caller-owned database handle; does not mutate the model. */
    long insert(SQLiteDatabase db, Subject subject) {
        return db.insert(Subjects.TABLE, null, toContentValues(subject));
    }

    /** Cập nhật môn học theo id. Trả về số dòng bị sửa (1 = thành công). */
    public int update(Subject subject) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return update(db, subject);
    }

    /** Updates using a caller-owned database handle. */
    int update(SQLiteDatabase db, Subject subject) {
        return db.update(Subjects.TABLE, toContentValues(subject),
                Subjects.ID + " = ?", new String[]{String.valueOf(subject.getId())});
    }

    /**
     * Xóa môn học theo id.
     * Lịch học, lịch thi, bài tập của môn này cũng bị xóa theo (ON DELETE CASCADE).
     * Caller cần lưu các ID buổi học trước khi xóa, rồi hủy báo thức của chúng
     * sau khi thao tác xóa môn học thành công.
     */
    public int delete(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(Subjects.TABLE, Subjects.ID + " = ?", new String[]{String.valueOf(id)});
    }

    /** Lấy 1 môn học theo id, trả về null nếu không có. */
    public Subject getById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(Subjects.TABLE, null, Subjects.ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            return c.moveToFirst() ? fromCursor(c) : null;
        }
    }

    /** Lấy tất cả môn học, sắp xếp theo tên. */
    public List<Subject> getAll() {
        List<Subject> result = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(Subjects.TABLE, null, null, null, null, null,
                Subjects.NAME + " COLLATE NOCASE ASC")) {
            while (c.moveToNext()) {
                result.add(fromCursor(c));
            }
        }
        return result;
    }

    // ===================== Chuyển đổi Model <-> CSDL =====================

    ContentValues toContentValues(Subject s) {
        ContentValues v = new ContentValues();
        v.put(Subjects.NAME, s.getName());
        v.put(Subjects.TEACHER, s.getTeacher());
        v.put(Subjects.COLOR, s.getColor());
        v.put(Subjects.NOTE, s.getNote());
        return v;
    }

    private Subject fromCursor(Cursor c) {
        Subject s = new Subject();
        s.setId(c.getLong(c.getColumnIndexOrThrow(Subjects.ID)));
        s.setName(c.getString(c.getColumnIndexOrThrow(Subjects.NAME)));
        s.setTeacher(c.getString(c.getColumnIndexOrThrow(Subjects.TEACHER)));
        s.setColor(c.getString(c.getColumnIndexOrThrow(Subjects.COLOR)));
        s.setNote(c.getString(c.getColumnIndexOrThrow(Subjects.NOTE)));
        return s;
    }
}
