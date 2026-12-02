package com.example.quanlylichhoc.logic;

import com.example.quanlylichhoc.data.model.Schedule;
import com.example.quanlylichhoc.data.model.Subject;

import java.util.List;

/**
 * LỚP XỬ LÝ: kiểm tra dữ liệu nhập và phát hiện trùng lịch (slide 5, nhóm 1).
 *
 * <p>Lớp này KHÔNG đụng tới giao diện (View, Toast...) và KHÔNG tự đọc CSDL.
 * Màn hình lấy dữ liệu từ DAO rồi truyền vào đây, nhận về kết quả để hiển thị.
 * Nhờ vậy có thể viết Unit Test cho lớp này mà không cần máy ảo.</p>
 *
 * <p>Ví dụ dùng ở màn Thêm/Sửa môn học:</p>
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

    private ScheduleValidator() {
    }

    /**
     * Kiểm tra thông tin môn học.
     *
     * @return null nếu hợp lệ, ngược lại là câu báo lỗi để hiện cho người dùng
     */
    public static String validateSubject(Subject subject) {
        // TODO (Hiếu): kiểm tra tên môn không được rỗng, độ dài hợp lý...
        return null;
    }

    /**
     * Kiểm tra thông tin buổi học.
     *
     * @return null nếu hợp lệ, ngược lại là câu báo lỗi để hiện cho người dùng
     */
    public static String validateSchedule(Schedule schedule) {
        // TODO (Hiếu):
        //  - dayOfWeek phải nằm trong 1..7
        //  - startTime, endTime đúng định dạng "HH:mm" (dùng DateTimeUtils.timeToMinutes, trả -1 là sai)
        //  - giờ kết thúc phải sau giờ bắt đầu
        //  - remindBefore >= 0
        return null;
    }

    /**
     * Tìm buổi học bị trùng giờ với buổi học mới.
     *
     * @param newSchedule  buổi học đang thêm/sửa
     * @param sameDayList  các buổi học đã có trong CÙNG thứ (lấy bằng scheduleDao.getByDay(...))
     * @return buổi học bị trùng đầu tiên, hoặc null nếu không trùng
     */
    public static Schedule findConflict(Schedule newSchedule, List<Schedule> sameDayList) {
        // TODO (Hiếu):
        //  - Bỏ qua chính nó khi đang sửa (cùng id)
        //  - Hai khoảng [s1, e1) và [s2, e2) trùng nhau khi: s1 < e2 && s2 < e1
        //    (đổi giờ sang phút bằng DateTimeUtils.timeToMinutes để so sánh)
        return null;
    }
}
