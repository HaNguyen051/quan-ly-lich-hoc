package com.example.quanlylichhoc.data.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.quanlylichhoc.data.DatabaseHelper;
import com.example.quanlylichhoc.data.DatabaseHelper.Assignments;
import com.example.quanlylichhoc.data.DatabaseHelper.Subjects;
import com.example.quanlylichhoc.data.model.Assignment;

import java.util.ArrayList;
import java.util.List;

/**
 * Thêm / sửa / xóa / đọc bài tập (deadline) trong bảng "assignments".
 * Các hàm đọc JOIN với subjects nên Assignment trả về có sẵn subjectName.
 */
public class AssignmentDao {

    private static final String SELECT_WITH_SUBJECT =
            "SELECT a.*, sub." + Subjects.NAME + " AS subject_name"
                    + " FROM " + Assignments.TABLE + " a"
                    + " JOIN " + Subjects.TABLE + " sub ON a." + Assignments.SUBJECT_ID + " = sub." + Subjects.ID;

    /** Bài chưa xong lên trước, trong cùng nhóm thì hạn gần nhất lên trước (slide 5). */
    private static final String ORDER_BY_DEADLINE =
            " ORDER BY a." + Assignments.IS_DONE + " ASC, a." + Assignments.DEADLINE + " ASC";

    private final DatabaseHelper dbHelper;

    public AssignmentDao(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    /** Thêm bài tập mới. Trả về id vừa tạo, hoặc -1 nếu lỗi. */
    public long insert(Assignment assignment) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long id = db.insert(Assignments.TABLE, null, toContentValues(assignment));
        assignment.setId(id);
        return id;
    }

    /** Cập nhật bài tập theo id. */
    public int update(Assignment assignment) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.update(Assignments.TABLE, toContentValues(assignment),
                Assignments.ID + " = ?", new String[]{String.valueOf(assignment.getId())});
    }

    /** Đánh dấu hoàn thành / chưa hoàn thành (dùng khi bấm checkbox). */
    public int setDone(long id, boolean done) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(Assignments.IS_DONE, done ? 1 : 0);
        return db.update(Assignments.TABLE, v, Assignments.ID + " = ?", new String[]{String.valueOf(id)});
    }

    /** Xóa bài tập theo id. */
    public int delete(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(Assignments.TABLE, Assignments.ID + " = ?", new String[]{String.valueOf(id)});
    }

    /** Lấy 1 bài tập theo id, trả về null nếu không có. */
    public Assignment getById(long id) {
        List<Assignment> list = query(" WHERE a." + Assignments.ID + " = ?", String.valueOf(id));
        return list.isEmpty() ? null : list.get(0);
    }

    /** Lấy tất cả bài tập: chưa xong trước, hạn gần nhất trước. */
    public List<Assignment> getAll() {
        return query("");
    }

    /** Lấy các bài tập của một môn. */
    public List<Assignment> getBySubject(long subjectId) {
        return query(" WHERE a." + Assignments.SUBJECT_ID + " = ?", String.valueOf(subjectId));
    }

    /** Lấy các bài tập chưa hoàn thành. */
    public List<Assignment> getPending() {
        return query(" WHERE a." + Assignments.IS_DONE + " = 0");
    }

    /** Đếm số bài tập của một môn. */
    public int countBySubject(long subjectId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM " + Assignments.TABLE
                + " WHERE " + Assignments.SUBJECT_ID + " = ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(subjectId)})) {
            if (!cursor.moveToFirst()) {
                throw new IllegalStateException("Assignment count query returned no result.");
            }
            return cursor.getInt(0);
        }
    }

    // ===================== Hàm phụ =====================

    private List<Assignment> query(String where, String... args) {
        List<Assignment> result = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(SELECT_WITH_SUBJECT + where + ORDER_BY_DEADLINE, args)) {
            while (c.moveToNext()) {
                result.add(fromCursor(c));
            }
        }
        return result;
    }

    private ContentValues toContentValues(Assignment a) {
        ContentValues v = new ContentValues();
        v.put(Assignments.SUBJECT_ID, a.getSubjectId());
        v.put(Assignments.TITLE, a.getTitle());
        v.put(Assignments.DEADLINE, a.getDeadline());
        v.put(Assignments.IS_DONE, a.isDone() ? 1 : 0);
        return v;
    }

    private Assignment fromCursor(Cursor c) {
        Assignment a = new Assignment();
        a.setId(c.getLong(c.getColumnIndexOrThrow(Assignments.ID)));
        a.setSubjectId(c.getLong(c.getColumnIndexOrThrow(Assignments.SUBJECT_ID)));
        a.setTitle(c.getString(c.getColumnIndexOrThrow(Assignments.TITLE)));
        a.setDeadline(c.getString(c.getColumnIndexOrThrow(Assignments.DEADLINE)));
        a.setDone(c.getInt(c.getColumnIndexOrThrow(Assignments.IS_DONE)) == 1);
        a.setSubjectName(c.getString(c.getColumnIndexOrThrow("subject_name")));
        return a;
    }
}
