package com.example.quanlylichhoc.logic;

import com.example.quanlylichhoc.data.model.Schedule;
import com.example.quanlylichhoc.data.model.Subject;
import com.example.quanlylichhoc.util.DateTimeUtils;

import java.util.List;
import java.util.regex.Pattern;

/**
 * LỚP XỬ LÝ: kiểm tra dữ liệu nhập và phát hiện trùng lịch (slide 5, nhóm 1).
 *
 * <p>
 * Lớp này KHÔNG đụng tới giao diện (View, Toast...) và KHÔNG tự đọc CSDL.
 * Màn hình lấy dữ liệu từ DAO rồi truyền vào đây, nhận về kết quả để hiển thị.
 * Nhờ vậy có thể viết Unit Test cho lớp này mà không cần máy ảo.
 * </p>
 *
 * <p>
 * Ví dụ dùng ở màn Thêm/Sửa môn học:
 * </p>
 * 
 * <pre>
 *     String error = ScheduleValidator.validateSubject(subject);
 *     if (error == null) error = ScheduleValidator.validateSchedule(schedule);
 *     if (error != null) { showError(error); return; }
 *
 *     Schedule conflict = ScheduleValidator.findConflict(schedule, scheduleDao.getByDay(schedule.getDayOfWeek()));
 *     if (conflict != null) { hỏi người dùng có muốn lưu tiếp không }
 * </pre>
 *
 * Phụ trách: Đào Trung Hiếu
 */
public final class ScheduleValidator {

    // README không quy định giới hạn tên môn; giới hạn hợp lý cho tên hiển thị là
    // 100 ký tự.
    private static final int MAX_SUBJECT_NAME_LENGTH = 100;
    private static final Pattern TIME_PATTERN = Pattern.compile("[0-9]{2}:[0-9]{2}");
    private static final Pattern SUBJECT_COLOR_PATTERN = Pattern.compile("#[0-9A-Fa-f]{6}");

    private ScheduleValidator() {
    }

    /**
     * Kiểm tra thông tin môn học.
     *
     * @return null nếu hợp lệ, ngược lại là câu báo lỗi để hiện cho người dùng
     */
    public static String validateSubject(Subject subject) {
        if (subject == null) {
            return "Thông tin môn học không hợp lệ.";
        }

        String name = subject.getName();
        String trimmedName = name == null ? null : name.trim(); // java không chấp nhận null.trim()
        if (trimmedName == null || trimmedName.isEmpty()) {
            return "Tên môn học không được để trống.";
        }
        if (trimmedName.length() > MAX_SUBJECT_NAME_LENGTH) {
            return "Tên môn học không được vượt quá " + MAX_SUBJECT_NAME_LENGTH + " ký tự.";
        }
        return null;
    }

    /** Mã màu môn học phải ở dạng #RRGGBB. */
    public static boolean isValidSubjectColor(String color) {
        return color != null && SUBJECT_COLOR_PATTERN.matcher(color.trim()).matches();
    }

    /**
     * Kiểm tra thông tin buổi học.
     *
     * @return null nếu hợp lệ, ngược lại là câu báo lỗi để hiện cho người dùng
     */
    public static String validateSchedule(Schedule schedule) {
        if (schedule == null) {
            return "Thông tin buổi học không hợp lệ.";
        }
        if (schedule.getDayOfWeek() < 1 || schedule.getDayOfWeek() > 7) {
            return "Thứ trong tuần phải từ 1 đến 7.";
        }

        int startTime = parseTime(schedule.getStartTime());
        int endTime = parseTime(schedule.getEndTime());
        if (startTime < 0 || endTime < 0) {
            return "Giờ bắt đầu hoặc kết thúc không đúng định dạng HH:mm.";
        }
        if (endTime <= startTime) {
            return "Giờ kết thúc phải sau giờ bắt đầu.";
        }

        int remindBefore = schedule.getRemindBefore();
        if (remindBefore != 0 && remindBefore != 5
                && remindBefore != 15 && remindBefore != 30) {
            return "Thời gian nhắc trước chỉ được là 0, 5, 15 hoặc 30 phút.";
        }
        return null;
    }

    /**
     * Tìm buổi học bị trùng giờ với buổi học mới.
     *
     * @param newSchedule buổi học đang thêm/sửa
     * @param sameDayList các buổi học đã có trong CÙNG thứ (lấy bằng
     *                    scheduleDao.getByDay(...))
     * @return buổi học bị trùng đầu tiên, hoặc null nếu không trùng
     */
    public static Schedule findConflict(Schedule newSchedule, List<Schedule> sameDayList) {
        if (newSchedule == null || sameDayList == null
                || newSchedule.getDayOfWeek() < 1 || newSchedule.getDayOfWeek() > 7) {
            return null;
        }

        int newStart = parseTime(newSchedule.getStartTime());
        int newEnd = parseTime(newSchedule.getEndTime());
        if (newStart < 0 || newEnd <= newStart) {
            return null;
        }

        long newId = newSchedule.getId();
        for (Schedule existing : sameDayList) {
            if (existing == null || existing.getDayOfWeek() != newSchedule.getDayOfWeek()) {
                continue;
            }
            if (newId > 0 && existing.getId() == newId) {
                continue;
            }

            int existingStart = parseTime(existing.getStartTime());
            int existingEnd = parseTime(existing.getEndTime());
            if (existingStart < 0 || existingEnd <= existingStart) {
                continue;
            }
            if (newStart < existingEnd && existingStart < newEnd) {
                return existing;
            }
        }
        return null;
    }

    // Chuyển giờ dạng "HH:mm" sang số phút từ 00:00. Trả về -1 nếu không hợp lệ.
    private static int parseTime(String time) {
        if (time == null || !TIME_PATTERN.matcher(time).matches()) {
            return -1;
        }
        return DateTimeUtils.timeToMinutes(time);
    }
}
