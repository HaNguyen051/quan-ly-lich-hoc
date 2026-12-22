# Ứng dụng Quản lý lịch học — Nhóm 407

Bài tập lớn môn **Phát triển ứng dụng trên thiết bị di động** (lớp 20261IT6029004, GVHD: Lê Nguyên Khôi).

App Android giúp sinh viên quản lý thời khóa biểu, lịch thi, deadline và nhắc lịch đúng giờ.
Chi tiết đề tài xem file [407.pdf](407.pdf).

| | |
|---|---|
| Ngôn ngữ | Java |
| Android tối thiểu | 7.0 (API 24) |
| CSDL | SQLite qua `SQLiteOpenHelper` (offline) |
| Giao diện | XML Layout, Material 3, RecyclerView, Fragment, BottomNavigationView |
| Nhắc lịch | AlarmManager, BroadcastReceiver, NotificationManager |

---

## 1. Chạy project

1. Mở thư mục này bằng **Android Studio** → chờ Gradle Sync xong.
2. Tạo máy ảo (Device Manager) Android 13 trở lên để test được quyền thông báo.
3. Bấm ▶ Run.

Base hiện tại đã chạy được: có 4 tab ở dưới, CSDL đã được tạo, tab Hôm nay đã đọc dữ liệu từ SQLite.

---

## 2. Cấu trúc thư mục

Code được chia theo **mô hình 3 lớp** (slide 7): Giao diện → Xử lý → Dữ liệu.

```
app/src/main/
├── AndroidManifest.xml          Khai báo Activity, Receiver, quyền
│
├── java/com/example/quanlylichhoc/
│   ├── QuanLyLichHocApp.java    Chạy 1 lần khi mở app (tạo kênh thông báo)
│   │
│   ├── ui/                      ══ LỚP GIAO DIỆN (View) ══
│   │   ├── activity/
│   │   │   └── MainActivity.java        Khung chính + thanh điều hướng 4 tab
│   │   ├── fragment/
│   │   │   ├── TodayFragment.java       Tab Hôm nay
│   │   │   ├── WeekFragment.java        Tab Tuần (thời khóa biểu)
│   │   │   ├── DeadlineFragment.java    Tab Deadline & lịch thi
│   │   │   └── SettingsFragment.java    Tab Cài đặt
│   │   └── adapter/                     Các RecyclerView.Adapter (xem package-info.java)
│   │
│   ├── logic/                   ══ LỚP XỬ LÝ (Logic) ══
│   │   ├── ScheduleValidator.java       Kiểm tra dữ liệu nhập, phát hiện trùng lịch
│   │   └── ReminderScheduler.java       Tính giờ nhắc, đặt / hủy báo thức
│   │
│   ├── data/                    ══ LỚP DỮ LIỆU (Data) ══
│   │   ├── DatabaseHelper.java          Tạo 4 bảng SQLite, tên bảng / tên cột
│   │   ├── model/                       Subject, Schedule, Exam, Assignment
│   │   └── dao/                         SubjectDao, ScheduleDao, ExamDao, AssignmentDao
│   │
│   ├── receiver/                Nhận sự kiện từ hệ thống
│   │   ├── AlarmReceiver.java           Đến giờ nhắc → hiện thông báo
│   │   └── BootReceiver.java            Máy khởi động lại → đặt lại báo thức
│   │
│   └── util/                    Tiện ích dùng chung
│       ├── DateTimeUtils.java           Định dạng ngày giờ, thứ trong tuần
│       └── NotificationHelper.java      Kênh thông báo, hiện thông báo
│
└── res/
    ├── layout/       activity_*.xml, fragment_*.xml, item_*.xml (dòng của RecyclerView)
    ├── menu/         bottom_nav_menu.xml (4 tab)
    ├── drawable/     Icon (ic_*.xml)
    └── values/       colors.xml (màu theo slide), strings.xml (chữ tiếng Việt), themes.xml
```

### Quy tắc giữa các lớp

```
ui  ──gọi──▶  logic  ──dùng──▶  data/model
 │                                  ▲
 └──────────gọi DAO đọc/ghi─────────┘
```

- **ui**: chỉ lo hiển thị và nhận thao tác. Không viết câu SQL ở đây.
- **logic**: không dùng View, Toast, findViewById và không tự đọc CSDL. Nhận dữ liệu vào và trả kết quả ra, nhờ vậy viết được Unit Test.
- **data**: mọi câu SQL chỉ nằm trong DAO. Màn hình gọi `new XxxDao(context).getAll()`...

---

## 3. Phân công (theo slide 10)

| Thành viên | Vai trò | File phụ trách |
|---|---|---|
| **Nguyễn Văn Hà** | Nhóm trưởng: CSDL, báo cáo | `data/` (đã có sẵn trong base), viết báo cáo, review code |
| **Đào Trung Hiếu** | Quản lý lịch học, thời khóa biểu | `TodayFragment`, `WeekFragment`, `AddEditSubjectActivity` (tạo mới), `ScheduleAdapter`, `ScheduleValidator` |
| **Nguyễn Thanh Tùng** | Nhắc lịch | `ReminderScheduler`, `AlarmReceiver`, `SettingsFragment`, xử lý quyền báo thức / thông báo |
| **Nguyễn Thế Vỹ** | Giao diện, lịch thi & deadline, kiểm thử | `DeadlineFragment`, `AssignmentAdapter`, `ExamAdapter`, form thêm bài tập / lịch thi, `item_*.xml`, kiểm thử |

Tìm việc của mình: trong Android Studio mở tab **TODO** (View → Tool Windows → TODO), lọc theo tên, ví dụ `TODO (Hiếu)`.

---

## 4. Quy ước chung (bắt buộc)

### Dữ liệu
| Dữ liệu | Định dạng lưu | Ví dụ |
|---|---|---|
| Giờ | `HH:mm` | `07:00` |
| Ngày | `yyyy-MM-dd` | `2026-11-08` |
| Ngày giờ | `yyyy-MM-dd HH:mm` | `2026-11-08 23:59` |
| Thứ trong tuần | số theo `java.util.Calendar` | 2 = Thứ 2 … 7 = Thứ 7, **1 = CN** |
| Đúng / sai | INTEGER | 0 / 1 |
| Nhắc trước | số phút | `0` = tắt nhắc, `5` / `15` / `30` |

- Dùng các hàm trong `DateTimeUtils`, **không dùng `java.time`** (`LocalDate`...) vì cần API 26 mà app hỗ trợ từ API 24.
- Sửa cấu trúc bảng thì **tăng `DATABASE_VERSION`** trong `DatabaseHelper` (dữ liệu cũ trên máy sẽ bị xóa). Báo cả nhóm trước khi sửa.

### Đặt tên
| Loại | Quy tắc | Ví dụ |
|---|---|---|
| Class | PascalCase + hậu tố loại | `AddEditSubjectActivity`, `ScheduleAdapter` |
| Layout | `loại_tên.xml` | `activity_add_edit_subject.xml`, `item_schedule.xml` |
| Id view | `tiềnTố_tên` | `tv_` TextView, `et_` EditText, `btn_` Button, `rv_` RecyclerView, `fab_`, `sw_` Switch |
| Icon | `ic_tên.xml` | `ic_nav_today.xml` |

### Code
- Chữ hiển thị đặt trong `strings.xml`, màu trong `colors.xml`, **không viết thẳng trong layout**.
- Không dùng `switch` với `R.id.xxx` (từ AGP 8 các id không còn là hằng số), hãy dùng `if / else if`.
- Đầu mỗi class ghi comment mô tả và người phụ trách.
- Mỗi Fragment tải lại dữ liệu trong `onResume()` để khi quay về từ màn hình khác thì danh sách được cập nhật.

---

## 5. Làm việc với Git

Mỗi người làm trên **nhánh riêng**, không code thẳng lên `main`.

```bash
git checkout main
git pull                                  # lấy code mới nhất
git checkout -b feature/thoi-khoa-bieu    # tạo nhánh cho chức năng của mình

# ... code ...

git add .
git commit -m "Thêm màn hình thời khóa biểu theo tuần"
git push -u origin feature/thoi-khoa-bieu
# Lên GitHub tạo Pull Request vào main, nhờ 1 người review rồi mới merge
```

Gợi ý tên nhánh: `feature/thoi-khoa-bieu` (Hiếu), `feature/nhac-lich` (Tùng), `feature/deadline-lich-thi` (Vỹ).

Tránh conflict:
- Mỗi người chủ yếu sửa file của mình (bảng phân công ở trên).
- Các file dùng chung (`strings.xml`, `colors.xml`, `AndroidManifest.xml`, `DatabaseHelper.java`) thì **pull trước khi sửa** và commit sớm.

---

## 6. Hướng dẫn nhanh

**Thêm màn hình mới (Activity)**
1. Tạo class trong `ui/activity/`, layout trong `res/layout/activity_xxx.xml`.
2. Khai báo trong `AndroidManifest.xml` (đã có mẫu comment cho `AddEditSubjectActivity`).
3. Mở bằng `startActivity(new Intent(requireContext(), XxxActivity.class))`.

**Tạo Adapter cho danh sách**
1. Tạo `res/layout/item_xxx.xml` cho 1 dòng.
2. Tạo `ui/adapter/XxxAdapter.java` kế thừa `RecyclerView.Adapter`, có hàm `setData(List<...>)`.
3. Trong Fragment: `rv.setAdapter(adapter)` rồi gọi `adapter.setData(dao.getAll())` trong `loadData()`.

**Đọc / ghi CSDL**
```java
SubjectDao subjectDao = new SubjectDao(requireContext());
long subjectId = subjectDao.insert(new Subject("Lập trình di động", "Nguyễn Văn A", "#1F7A6C", ""));

ScheduleDao scheduleDao = new ScheduleDao(requireContext());
Schedule s = new Schedule(subjectId, Calendar.TUESDAY, "07:00", "09:30", "A2.301", 15);
long scheduleId = scheduleDao.insert(s);
if (scheduleId > 0) {
    ReminderScheduler.ScheduleResult result =
            ReminderScheduler.scheduleReminder(requireContext(), s);
    // SCHEDULED_INEXACT: nhắc có thể trễ; hướng người dùng bật quyền báo thức chính xác.
}
```

`scheduleReminder` dùng ID đã lưu để đặt hoặc thay báo thức cũ. Nếu `remindBefore = 0`,
báo thức cũ được hủy và kết quả là `DISABLED`. Khi xóa buổi học, chỉ gọi
`cancelReminder(context, scheduleId)` sau khi xóa CSDL thành công. Android 12 trở lên
cần quyền báo thức chính xác để nhắc đúng giờ. Nếu chưa có quyền, ứng dụng dùng
`AlarmManager.setAndAllowWhileIdle` làm phương án dự phòng và trả `SCHEDULED_INEXACT`;
người dùng được thông báo rằng nhắc có thể trễ vài phút. Tab **Cài đặt** giải thích
trạng thái quyền thông báo / báo thức và cho phép đặt lại tất cả lịch nhắc.

**Test nhắc lịch khi khởi động lại máy**
```bash
adb shell am broadcast -a android.intent.action.BOOT_COMPLETED -p com.example.quanlylichhoc
```
