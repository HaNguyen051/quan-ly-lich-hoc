package com.example.quanlylichhoc.data.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.quanlylichhoc.data.DatabaseHelper;
import com.example.quanlylichhoc.data.DatabaseHelper.Schedules;
import com.example.quanlylichhoc.data.DatabaseHelper.Subjects;
import com.example.quanlylichhoc.data.model.Schedule;

import java.util.ArrayList;
import java.util.List;

/**
 * Thêm / sửa / xóa / đọc buổi học trong bảng "schedules".
 *
 * <p>Các hàm đọc đều JOIN với bảng subjects nên Schedule trả về đã có sẵn
 * subjectName và subjectColor để hiển thị.</p>
 */
public class ScheduleDao {

    /** Câu SELECT dùng chung: lấy buổi học kèm tên và màu của môn học. */
    private static final String SELECT_WITH_SUBJECT =
            "SELECT s.*, sub." + Subjects.NAME + " AS subject_name, sub." + Subjects.COLOR + " AS subject_color"
                    + " FROM " + Schedules.TABLE + " s"
                    + " JOIN " + Subjects.TABLE + " sub ON s." + Schedules.SUBJECT_ID + " = sub." + Subjects.ID;

    private static final String ORDER_BY_TIME =
            " ORDER BY s." + Schedules.DAY_OF_WEEK + ", s." + Schedules.START_TIME;

    private final DatabaseHelper dbHelper;

    public ScheduleDao(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    /** Thêm buổi học mới. Trả về id vừa tạo, hoặc -1 nếu lỗi. */
    public long insert(Schedule schedule) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long id = insert(db, schedule);
        schedule.setId(id);
        return id;
    }

    /** Inserts using a caller-owned database handle; does not mutate the model. */
    long insert(SQLiteDatabase db, Schedule schedule) {
        return db.insert(Schedules.TABLE, null, toContentValues(schedule));
    }

    /** Cập nhật buổi học theo id. Trả về số dòng bị sửa (1 = thành công). */
    public int update(Schedule schedule) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return update(db, schedule);
    }

    /** Updates using a caller-owned database handle. */
    int update(SQLiteDatabase db, Schedule schedule) {
        return db.update(Schedules.TABLE, toContentValues(schedule),
                Schedules.ID + " = ?", new String[]{String.valueOf(schedule.getId())});
    }

    /**
     * Xóa buổi học theo id. Nếu xóa thành công, caller cần gọi
     * ReminderScheduler.cancelReminder(context, id) để hủy báo thức tương ứng.
     */
    public int delete(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(Schedules.TABLE, Schedules.ID + " = ?", new String[]{String.valueOf(id)});
    }

    /** Lấy 1 buổi học theo id, trả về null nếu không có. */
    public Schedule getById(long id) {
        List<Schedule> list = query(" WHERE s." + Schedules.ID + " = ?", String.valueOf(id));
        return list.isEmpty() ? null : list.get(0);
    }

    /** Lấy tất cả buổi học, sắp theo thứ rồi theo giờ bắt đầu. */
    public List<Schedule> getAll() {
        return query("");
    }

    /**
     * Lấy các buổi học của một thứ trong tuần (dùng cho màn Hôm nay / Tuần).
     *
     * @param dayOfWeek 2 = Thứ 2 ... 7 = Thứ 7, 1 = CN (xem DateTimeUtils.getTodayDayOfWeek())
     */
    public List<Schedule> getByDay(int dayOfWeek) {
        return query(" WHERE s." + Schedules.DAY_OF_WEEK + " = ?", String.valueOf(dayOfWeek));
    }

    /** Lấy các buổi học của một môn. */
    public List<Schedule> getBySubject(long subjectId) {
        return query(" WHERE s." + Schedules.SUBJECT_ID + " = ?", String.valueOf(subjectId));
    }

    /** Đếm số buổi học của một môn. */
    public int countBySubject(long subjectId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM " + Schedules.TABLE
                + " WHERE " + Schedules.SUBJECT_ID + " = ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(subjectId)})) {
            if (!cursor.moveToFirst()) {
                throw new IllegalStateException("Schedule count query returned no result.");
            }
            return cursor.getInt(0);
        }
    }

    // ===================== Hàm phụ =====================

    private List<Schedule> query(String where, String... args) {
        List<Schedule> result = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(SELECT_WITH_SUBJECT + where + ORDER_BY_TIME, args)) {
            while (c.moveToNext()) {
                result.add(fromCursor(c));
            }
        }
        return result;
    }

    ContentValues toContentValues(Schedule s) {
        ContentValues v = new ContentValues();
        v.put(Schedules.SUBJECT_ID, s.getSubjectId());
        v.put(Schedules.DAY_OF_WEEK, s.getDayOfWeek());
        v.put(Schedules.START_TIME, s.getStartTime());
        v.put(Schedules.END_TIME, s.getEndTime());
        v.put(Schedules.ROOM, s.getRoom());
        v.put(Schedules.REMIND_BEFORE, s.getRemindBefore());
        return v;
    }

    private Schedule fromCursor(Cursor c) {
        Schedule s = new Schedule();
        s.setId(c.getLong(c.getColumnIndexOrThrow(Schedules.ID)));
        s.setSubjectId(c.getLong(c.getColumnIndexOrThrow(Schedules.SUBJECT_ID)));
        s.setDayOfWeek(c.getInt(c.getColumnIndexOrThrow(Schedules.DAY_OF_WEEK)));
        s.setStartTime(c.getString(c.getColumnIndexOrThrow(Schedules.START_TIME)));
        s.setEndTime(c.getString(c.getColumnIndexOrThrow(Schedules.END_TIME)));
        s.setRoom(c.getString(c.getColumnIndexOrThrow(Schedules.ROOM)));
        s.setRemindBefore(c.getInt(c.getColumnIndexOrThrow(Schedules.REMIND_BEFORE)));
        s.setSubjectName(c.getString(c.getColumnIndexOrThrow("subject_name")));
        s.setSubjectColor(c.getString(c.getColumnIndexOrThrow("subject_color")));
        return s;
    }
}
