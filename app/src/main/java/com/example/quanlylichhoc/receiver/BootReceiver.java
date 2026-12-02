package com.example.quanlylichhoc.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.quanlylichhoc.logic.ReminderScheduler;

/**
 * Khi điện thoại khởi động lại, mọi báo thức của AlarmManager đều bị xóa.
 * Receiver này nhận sự kiện BOOT_COMPLETED và đặt lại toàn bộ lịch nhắc.
 * Đã khai báo trong AndroidManifest.xml.
 *
 * <p>Cách test trên máy ảo: tắt máy ảo rồi mở lại (Cold Boot), hoặc chạy lệnh
 * {@code adb shell am broadcast -a android.intent.action.BOOT_COMPLETED -p com.example.quanlylichhoc}</p>
 *
 * Phụ trách: Nguyễn Thanh Tùng
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            ReminderScheduler.rescheduleAll(context);
        }
    }
}
