package com.example.quanlylichhoc.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.ui.activity.MainActivity;

/**
 * Tạo kênh thông báo và hiển thị thông báo nhắc lịch.
 *
 * <p>Kênh thông báo đã được tạo sẵn khi mở app (xem QuanLyLichHocApp).
 * Muốn hiện thông báo chỉ cần gọi:</p>
 * <pre>
 *     NotificationHelper.showReminder(context, (int) scheduleId,
 *             "Sắp đến giờ học", "Lập trình di động · 07:00 · Phòng A2.301");
 * </pre>
 */
public final class NotificationHelper {

    private static final String TAG = "NotificationHelper";

    /** Id kênh thông báo nhắc lịch, dùng khi tạo NotificationCompat.Builder. */
    public static final String CHANNEL_REMINDER = "reminder_channel";

    private NotificationHelper() {
    }

    /** Tạo kênh thông báo (bắt buộc từ Android 8.0). Gọi nhiều lần cũng không sao. */
    public static void createChannels(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_REMINDER,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription(context.getString(R.string.notification_channel_desc));
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    /** Kiểm tra app đã được phép hiện thông báo chưa (Android 13+ cần người dùng đồng ý). */
    public static boolean canPostNotifications(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    /**
     * Hiện một thông báo nhắc lịch. Bấm vào thông báo sẽ mở app.
     *
     * @param notificationId id thông báo (dùng id buổi học để mỗi buổi có 1 thông báo riêng)
     */
    public static void showReminder(Context context, int notificationId, String title, String message) {
        showReminder(context, null, notificationId, null, title, message);
    }

    /**
     * Hiện thông báo trong một namespace riêng; tag và URI giúp reminder mới không đè
     * thông báo hoặc PendingIntent của buổi học.
     */
    public static void showReminder(Context context, String notificationTag, int notificationId,
                                    String contentKey, String title, String message) {
        if (!canPostNotifications(context)) {
            return; // Người dùng chưa cho phép thông báo
        }

        Intent openApp = new Intent(context, MainActivity.class);
        openApp.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (notificationTag != null) {
            openApp.setData(Uri.parse("quanlylichhoc://reminder/"
                    + Uri.encode(notificationTag) + "/" + Uri.encode(contentKey)));
        }
        PendingIntent contentIntent = PendingIntent.getActivity(context, notificationId, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_REMINDER)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(contentIntent)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat manager = NotificationManagerCompat.from(context);
            if (notificationTag == null) {
                manager.notify(notificationId, builder.build());
            } else {
                manager.notify(notificationTag, notificationId, builder.build());
            }
        } catch (SecurityException e) {
            // Quyền có thể bị thu hồi sau lần kiểm tra; ghi log để lỗi không bị ẩn.
            Log.w(TAG, "Notification permission was revoked before posting.", e);
        }
    }
}
