package ir.valedyar.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public final class Notifications {

    public static final String CHANNEL_SERVICE = "valedyar_service";
    public static final String CHANNEL_ALERTS = "valedyar_alerts";
    public static final String CHANNEL_LOCK = "valedyar_lock";
    public static final int ID_SERVICE = 1001;
    public static final int ID_ALERT = 1002;
    public static final int ID_LOCK = 1003;

    private Notifications() {
    }

    public static void ensureChannels(Context context) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        NotificationChannel service = new NotificationChannel(
                CHANNEL_SERVICE, "سرویس والدیار", NotificationManager.IMPORTANCE_LOW);
        service.setDescription("همگام‌سازی وضعیت دستگاه با پنل والدین");
        manager.createNotificationChannel(service);

        NotificationChannel alerts = new NotificationChannel(
                CHANNEL_ALERTS, "هشدارهای والدیار", NotificationManager.IMPORTANCE_HIGH);
        alerts.setDescription("پیام‌ها، هشدارها و درخواست‌های فرزند");
        manager.createNotificationChannel(alerts);

        NotificationChannel lock = new NotificationChannel(
                CHANNEL_LOCK, "قفل والدین", NotificationManager.IMPORTANCE_HIGH);
        lock.setDescription("نمایش صفحه قفل هنگام دستور والد");
        lock.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        manager.createNotificationChannel(lock);
    }

    public static Notification serviceNotification(Context context) {
        ensureChannels(context);
        PendingIntent content = PendingIntent.getActivity(context, 0,
                new Intent(context, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = new Notification.Builder(context, CHANNEL_SERVICE)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle("والدیار فعال است")
                .setContentText("دستگاه شما به پنل والدین متصل است")
                .setOngoing(true)
                .setContentIntent(content);
        if (Build.VERSION.SDK_INT >= 31) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        }
        return builder.build();
    }

    public static void showAlert(Context context, String title, String text) {
        ensureChannels(context);
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        PendingIntent content = PendingIntent.getActivity(context, ID_ALERT,
                new Intent(context, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = new Notification.Builder(context, CHANNEL_ALERTS)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(content);
        manager.notify(ID_ALERT, builder.build());
    }

    public static void showLock(Context context, String reason) {
        ensureChannels(context);
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        Intent intent = new Intent(context, LockActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra("reason", reason);
        PendingIntent fullScreen = PendingIntent.getActivity(context, ID_LOCK, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = new Notification.Builder(context, CHANNEL_LOCK)
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentTitle("دستگاه قفل است")
                .setContentText(reason == null ? "قفل از طرف والد" : reason)
                .setStyle(new Notification.BigTextStyle().bigText(reason == null ? "قفل از طرف والد" : reason))
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setAutoCancel(false)
                .setOngoing(true)
                .setContentIntent(fullScreen)
                .setFullScreenIntent(fullScreen, true);
        manager.notify(ID_LOCK, builder.build());
    }

    public static void clearLock(Context context) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.cancel(ID_LOCK);
    }
}
