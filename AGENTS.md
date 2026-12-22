# AGENTS.md — Ứng dụng Quản lý lịch học (Nhóm 407)

Hướng dẫn cho AI coding agent (Claude Code, Codex, Cursor, Copilot...) khi làm việc trong repo này.
Con người đọc `README.md` và `407.pdf` (slide đề tài). File này tóm tắt những gì agent **bắt buộc** biết.

## 1. Dự án là gì

App Android giúp sinh viên quản lý thời khóa biểu, lịch thi, deadline và được nhắc lịch đúng giờ.
Chạy **offline**, dữ liệu lưu trên máy bằng SQLite. Đây là bài tập lớn môn Phát triển ứng dụng trên thiết bị di động.

| Mục | Giá trị |
|---|---|
| Ngôn ngữ | **Java** (không dùng Kotlin) |
| Package gốc | `com.example.quanlylichhoc` |
| minSdk / targetSdk / compileSdk | 24 / 36 / 36 |
| Java | 11 (`sourceCompatibility = 11`) |
| UI | XML Layout, Material 3 (theme Light), Fragment, RecyclerView, BottomNavigationView |
| CSDL | `SQLiteOpenHelper` thuần, **không dùng Room** |
| Nhắc lịch | `AlarmManager`, `BroadcastReceiver`, `NotificationManager` |
| Phiên bản thư viện | Xem `gradle/libs.versions.toml` (version catalog) |

**Ngoài phạm vi** (đừng tự thêm): đăng nhập, đồng bộ đám mây/Firebase, chế độ tối, widget, nhập từ Excel. Đây là "hướng phát triển" trong slide.

## 2. Lệnh thường dùng

Chạy ở thư mục gốc repo (nhóm dùng Windows + Android Studio; trên Windows dùng `gradlew.bat`):

```bash
./gradlew assembleDebug          # build APK debug
./gradlew testDebugUnitTest      # chạy unit test (JVM thuần, không cần máy ảo)
./gradlew lintDebug              # kiểm tra lint
```

- Unit test nằm ở `app/src/test/`. Nếu sửa `logic/` hoặc `util/`, **chạy lại test** trước khi báo xong.
- Test trên thiết bị/máy ảo (nhắc lịch, quyền, khởi động lại) do con người làm; agent không giả định đã test được phần này.
- Test BootReceiver: `adb shell am broadcast -a android.intent.action.BOOT_COMPLETED -p com.example.quanlylichhoc`

## 3. Kiến trúc 3 lớp (bắt buộc giữ nguyên)

```
ui  ──gọi──▶  logic  ──dùng──▶  data/model
 │                                  ▲
 └──────────gọi DAO đọc/ghi─────────┘
```

```
app/src/main/java/com/example/quanlylichhoc/
├── QuanLyLichHocApp.java      tạo kênh thông báo khi tiến trình khởi động
├── ui/activity/               MainActivity, AddEditSubject/Exam/AssignmentActivity
├── ui/fragment/               TodayFragment, WeekFragment, DeadlineFragment, SettingsFragment
├── ui/adapter/                ScheduleAdapter, ExamAdapter, AssignmentAdapter
├── logic/                     ScheduleValidator, ReminderScheduler
├── data/DatabaseHelper.java   schema + hằng số tên bảng/cột
├── data/model/                Subject, Schedule, Exam, Assignment
├── data/dao/                  SubjectDao, ScheduleDao, ExamDao, AssignmentDao, SubjectScheduleDao
├── receiver/                  AlarmReceiver, BootReceiver
└── util/                      DateTimeUtils, NotificationHelper
```

Quy tắc từng lớp:

- **ui**: chỉ hiển thị và nhận thao tác. **Không viết SQL** ở đây. Gọi DAO để đọc/ghi.
- **logic**: **không** dùng View, Toast, `findViewById`; **không** tự đọc CSDL. Nhận dữ liệu vào, trả kết quả ra để unit test được. Hàm tính toán nhận `nowMillis` làm tham số (xem `ReminderScheduler.computeNextTriggerTime`) thay vì tự lấy giờ hệ thống.
- **data**: mọi câu SQL chỉ nằm trong DAO. Dùng hằng số trong `DatabaseHelper.Subjects/Schedules/Exams/Assignments`, không gõ tay tên cột.
- Chức năng mới: đặt vào đúng lớp; không để logic nghiệp vụ trong Activity/Fragment.

## 4. Quy ước dữ liệu (sai là hỏng sắp xếp/nhắc lịch)

| Dữ liệu | Định dạng lưu | Ví dụ |
|---|---|---|
| Giờ | `HH:mm` | `07:00` |
| Ngày | `yyyy-MM-dd` | `2026-11-08` |
| Ngày giờ | `yyyy-MM-dd HH:mm` | `2026-11-08 23:59` |
| Thứ trong tuần | số của `java.util.Calendar` | 2 = Thứ 2 … 7 = Thứ 7, **1 = Chủ nhật** |
| Đúng/sai | INTEGER | 0 / 1 |
| Nhắc trước (`remind_before`) | số phút | `0` = tắt, hoặc `5` / `15` / `30` |

- **Không dùng `java.time`** (`LocalDate`, `LocalTime`...): cần API 26 mà app hỗ trợ từ API 24. Dùng `Calendar` và `DateTimeUtils`.
- Lưu đúng định dạng trên để `ORDER BY` chuỗi trong SQLite ra đúng thứ tự thời gian.
- Quan hệ 1–n: một `subjects` có nhiều `schedules`, `exams`, `assignments` qua `subject_id`, có `ON DELETE CASCADE` (khóa ngoại đã bật trong `onConfigure`).
- **Đổi cấu trúc bảng** = sửa câu `CREATE` **và tăng `DATABASE_VERSION`**. `onUpgrade` hiện xóa hết dữ liệu. Phải báo người dùng trước khi sửa schema.
- Ghi nhiều bảng cùng lúc thì dùng transaction (mẫu: `SubjectScheduleDao.insertSubjectWithSchedule`; các DAO có hàm `insert(SQLiteDatabase, model)` package-private cho mục đích này).

## 5. Quy tắc nhắc lịch (phần dễ lỗi nhất)

- Mỗi buổi học có **một** báo thức, `PendingIntent` dùng `scheduleId` làm requestCode nên đặt lại sẽ ghi đè, hủy sẽ đúng cái.
- Báo thức chỉ hẹn **lần học kế tiếp**. `AlarmReceiver` hiện thông báo xong phải gọi lại `ReminderScheduler.scheduleReminder` để hẹn tuần sau.
- **Thứ tự bắt buộc**: ghi CSDL thành công → rồi mới `scheduleReminder`. Xóa: xóa CSDL thành công → rồi mới `cancelReminder`.
- Khi **xóa môn học**: lấy trước danh sách id buổi học của môn (`ScheduleDao.getBySubject`), xóa môn, rồi `cancelReminder` cho từng id (CASCADE đã xóa các dòng nên không đọc lại được).
- Khi **sửa** buổi học (đổi giờ/thứ/số phút nhắc): gọi lại `scheduleReminder` sau khi `update` thành công.
- `scheduleReminder` trả `ScheduleResult` (`SCHEDULED`, `SCHEDULED_INEXACT`, `DISABLED`, `PERMISSION_REQUIRED`, `FAILED`); UI phải xử lý mọi kết quả. Với `SCHEDULED_INEXACT`, báo người dùng bật quyền báo thức chính xác để nhắc đúng giờ.
- Android 13+ cần quyền `POST_NOTIFICATIONS` (xin lúc chạy). Android 12+ cần quyền báo thức chính xác (`SCHEDULE_EXACT_ALARM`, người dùng bật trong Cài đặt hệ thống). Không âm thầm bỏ qua khi thiếu quyền.
- Receiver `AlarmReceiver` có `exported=false`; `BootReceiver` có `exported=true` (hệ thống gửi). Giữ nguyên.
- Tránh việc nặng/chặn trong `onReceive` (giới hạn thời gian của BroadcastReceiver).

## 6. Quy ước code

- **Chữ hiển thị** đặt trong `res/values/strings.xml`, **màu** trong `colors.xml`. Không viết thẳng chữ hay mã `#RRGGBB` trong layout hoặc Java (trừ màu môn học do người dùng nhập, lưu trong cột `color`).
- Bảng màu theo slide: `brand_dark` `#123D3F`, `brand_primary` `#1F7A6C`, `brand_accent` `#F2B33D`, `brand_danger` `#C8553D`, `surface_soft` `#E8F1EE`. Dùng tên màu, không dùng mã.
- **Không dùng `switch` với `R.id.xxx`** (từ AGP 8 id không còn là hằng số). Dùng `if / else if`.
- Đặt tên: class `PascalCase` có hậu tố loại (`...Activity`, `...Fragment`, `...Adapter`, `...Dao`); layout `activity_*.xml`, `fragment_*.xml`, `item_*.xml`; icon `ic_*.xml`.
- Tiền tố id view: `tv_` TextView, `et_` EditText, `btn_` Button, `rv_` RecyclerView, `fab_` FAB, `sw_` Switch, `sp_` Spinner, `rg_` RadioGroup.
- Mỗi Fragment tải lại dữ liệu trong `onResume()`.
- Đầu mỗi class mới ghi Javadoc mô tả ngắn (tiếng Việt) và dòng `Phụ trách: <tên>` nếu rõ chủ file.
- **Ngôn ngữ**: comment, chuỗi giao diện và thông báo lỗi bằng **tiếng Việt có dấu**; tên biến/hàm/lớp bằng tiếng Anh.
- Khai báo Activity/Receiver mới trong `AndroidManifest.xml` (`exported` đặt rõ ràng).
- Xử lý lỗi theo mẫu hiện có: DAO trả `-1`/`0` khi lỗi, UI kiểm tra và báo người dùng bằng thông báo ngắn, `Log.e` kèm exception. Không nuốt lỗi âm thầm.
- Không thêm thư viện mới (Room, Kotlin, Firebase, Glide...) khi chưa được người dùng đồng ý. Nếu cần, nêu lý do rồi hỏi.

## 7. Hiện trạng và việc còn dở (cập nhật theo code ngày 22/12/2026; hạn nộp 25/12/2026)

Đã xong và khớp thiết kế: CSDL 4 bảng, `ScheduleValidator` (kiểm tra + phát hiện trùng giờ, có test), `ReminderScheduler`/`AlarmReceiver`/`BootReceiver`, tab Cài đặt (trạng thái quyền, đặt lại nhắc), luồng Bài tập và Lịch thi (thêm/sửa/tick xong), form `AddEditSubjectActivity` (thêm môn + buổi học, chọn môn có sẵn, sửa buổi học).

Việc còn dở, theo độ ưu tiên:

1. **[Chặn] Chưa mở được form Thêm môn học.** Nút `+` trong `WeekFragment` (`fab_add_subject`) đang bị comment. Cần `startActivity(new Intent(requireContext(), AddEditSubjectActivity.class))`.
2. **Sửa buổi học:** `onScheduleClick` ở `TodayFragment`/`WeekFragment` còn TODO. `AddEditSubjectActivity` đã có chế độ sửa qua `scheduleId` (xem cách nó nhận extra) nên chỉ cần nối vào.
3. **Xóa buổi học/môn học (đã chốt làm cả hai):** `onScheduleLongClick` còn TODO; `ScheduleDao.delete`, `SubjectDao.delete` chưa được dùng. Tuân thủ mục 5 (hủy báo thức sau khi xóa thành công).
4. **Sửa môn học** (tên, giảng viên, màu, ghi chú; đã chốt làm): chế độ sửa hiện đặt các ô này read-only; `SubjectDao.update` chưa được dùng. Thay đổi áp dụng cho mọi buổi học của môn đó.
5. **Nhắc lịch thi và deadline (bản rút gọn, đã chốt làm):** mỗi lịch thi và mỗi bài tập chưa hoàn thành có **một** báo thức một lần, đặt trước giờ thi/hạn nộp một khoảng cố định (hằng số trong code, mặc định 24 giờ). **Không đổi schema, không tăng `DATABASE_VERSION`.** Phải hủy báo thức khi xóa, khi tick hoàn thành, khi sửa ngày giờ, và đặt lại khi máy khởi động lại hoặc bấm "Đặt lại tất cả" ở Cài đặt.
6. **[Đã làm] Dự phòng khi thiếu quyền báo thức chính xác:** dùng `setAndAllowWhileIdle`, trả `SCHEDULED_INEXACT` và hướng dẫn bật quyền để nhắc đúng giờ.
7. **[Đã làm]** Bỏ phần phòng trống trong thông báo buổi học, dọn TODO đã hoàn tất ở `DeadlineFragment` và hiện Snackbar khi từ chối quyền thông báo ở `MainActivity`.

Khi nhận một việc trong danh sách này, đọc phần comment `TODO (<tên>)` trong code để biết chủ file.

## 8. Git và quy trình làm việc

- Làm trên **nhánh riêng**, không commit thẳng lên `main`. Tên nhánh gợi ý: `feature/<mô-tả-ngắn>` (ví dụ `feature/thoi-khoa-bieu`, `feature/nhac-lich`, `feature/deadline-lich-thi`).
- Thay đổi vào `main` qua Pull Request và có người review.
- File dùng chung (`strings.xml`, `colors.xml`, `AndroidManifest.xml`, `DatabaseHelper.java`) dễ conflict: sửa gọn, ít dòng nhất có thể.
- Thông điệp commit bằng tiếng Việt, mô tả việc đã làm (ví dụ: `Thêm xóa buổi học và hủy báo thức`).
- **Không commit**: thư mục `build/`, `.idea/`, `local.properties`, file khóa/keystore, `.gradle/`.
- Agent **không tự `git push`, không tự merge** trừ khi người dùng yêu cầu rõ.

## 9. Quy tắc cho agent

**Nên làm**
- Đọc file liên quan và `README.md` trước khi sửa; bắt chước phong cách code đang có.
- Sửa nhỏ, đúng phạm vi yêu cầu; mỗi lần một chức năng.
- Thêm unit test cho logic mới trong `app/src/test/` (JUnit 4, không phụ thuộc Android framework).
- Sau khi sửa, tóm tắt: đã đổi file nào, cách kiểm tra, phần nào chưa test được trên máy ảo.

**Không làm (nếu chưa hỏi)**
- Không đổi schema CSDL, `DATABASE_VERSION`, `minSdk`/`targetSdk`, version Gradle/AGP.
- Không refactor hàng loạt, không đổi tên/di chuyển package, không đổi kiến trúc 3 lớp.
- Không xóa hoặc làm yếu unit test đang có để cho qua.
- Không thêm quyền mới vào manifest (đặc biệt `USE_EXACT_ALARM`, `INTERNET`) khi chưa được đồng ý; app chủ trương offline.
- Không bịa API: nếu không chắc một lớp/hàm tồn tại, đọc code hoặc hỏi.

**Cần hỏi người dùng khi**
- Yêu cầu mâu thuẫn với slide hoặc quy ước ở trên.
- Việc cần thay đổi dữ liệu người dùng đã lưu (nâng version DB làm mất dữ liệu).
- Có nhiều hướng làm khác nhau đáng kể (ví dụ phạm vi nhắc lịch thi/deadline).

## 10. Chưa xác định (agent đừng tự đoán)

- Khoảng thời gian nhắc trước cho lịch thi và deadline (mặc định tạm: 24 giờ, nhóm có thể đổi).
- Chuẩn code format/lint của nhóm (chưa có file cấu hình; tạm bám phong cách code hiện có).
- Có CI/CD trên GitHub hay không (chưa thấy workflow).
- Chính sách đặt tên/ghi chú trong thông điệp commit và quy trình review chính thức ngoài README.
