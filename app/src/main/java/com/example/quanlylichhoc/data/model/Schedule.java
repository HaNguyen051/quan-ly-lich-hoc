package com.example.quanlylichhoc.data.model;

/**
 * Một buổi học lặp lại hằng tuần - ứng với 1 dòng trong bảng "schedules".
 *
 * <p>Ví dụ: môn Lập trình di động, Thứ 3, 07:00 - 09:30, phòng A2.301, nhắc trước 15 phút.</p>
 */
public class Schedule {

    private long id;
    private long subjectId;
    private int dayOfWeek;      // 2 = Thứ 2 ... 7 = Thứ 7, 1 = Chủ nhật (giống java.util.Calendar)
    private String startTime;   // "HH:mm"
    private String endTime;     // "HH:mm"
    private String room;
    private int remindBefore;   // số phút nhắc trước, 0 = tắt nhắc

    // ---- Hai trường dưới KHÔNG lưu trong bảng schedules ----
    // ScheduleDao tự điền bằng JOIN với bảng subjects để màn hình hiển thị cho tiện.
    private String subjectName;
    private String subjectColor;

    public Schedule() {
    }

    public Schedule(long subjectId, int dayOfWeek, String startTime, String endTime,
                    String room, int remindBefore) {
        this.subjectId = subjectId;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.room = room;
        this.remindBefore = remindBefore;
    }

    /** Có bật nhắc cho buổi học này không. */
    public boolean isReminderEnabled() {
        return remindBefore > 0;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getSubjectId() { return subjectId; }
    public void setSubjectId(long subjectId) { this.subjectId = subjectId; }

    public int getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(int dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getRoom() { return room; }
    public void setRoom(String room) { this.room = room; }

    public int getRemindBefore() { return remindBefore; }
    public void setRemindBefore(int remindBefore) { this.remindBefore = remindBefore; }

    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }

    public String getSubjectColor() { return subjectColor; }
    public void setSubjectColor(String subjectColor) { this.subjectColor = subjectColor; }
}
