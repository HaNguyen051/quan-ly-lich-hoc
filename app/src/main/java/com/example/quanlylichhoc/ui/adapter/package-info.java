/**
 * Chứa các RecyclerView.Adapter để hiển thị danh sách.
 *
 * <p>Dự kiến:</p>
 * <ul>
 *     <li>ScheduleAdapter   - danh sách buổi học (Hôm nay, Tuần)      - Hiếu   - layout item_schedule.xml</li>
 *     <li>AssignmentAdapter - danh sách bài tập, có checkbox hoàn thành - Vỹ   - layout item_assignment.xml</li>
 *     <li>ExamAdapter       - danh sách lịch thi                       - Vỹ    - layout item_exam.xml</li>
 * </ul>
 *
 * <p>Mẫu chung: Adapter nhận List model qua hàm setData(list) rồi gọi notifyDataSetChanged();
 * sự kiện bấm vào item thì truyền ra ngoài bằng interface OnItemClickListener để Fragment xử lý.</p>
 */
package com.example.quanlylichhoc.ui.adapter;
