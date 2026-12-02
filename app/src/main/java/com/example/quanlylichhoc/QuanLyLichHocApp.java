package com.example.quanlylichhoc;

import android.app.Application;

import com.example.quanlylichhoc.util.NotificationHelper;

/**
 * Lớp Application: chạy MỘT lần mỗi khi tiến trình app khởi động, trước mọi Activity/Receiver.
 * Dùng để khởi tạo những thứ cần có sẵn cho cả app.
 * Đã khai báo trong AndroidManifest.xml (android:name=".QuanLyLichHocApp").
 */
public class QuanLyLichHocApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Tạo kênh thông báo sẵn để AlarmReceiver có thể hiện thông báo bất cứ lúc nào
        NotificationHelper.createChannels(this);
    }
}
