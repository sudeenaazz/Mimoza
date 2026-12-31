package com.mimoza.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

public class ReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String message = intent.getStringExtra("message");
        if (message == null || message.trim().isEmpty()) message = "Mimoza hatırlatıcın 🌸";
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel("mimoza_reminders", "Mimoza hatırlatıcıları", NotificationManager.IMPORTANCE_DEFAULT);
            manager.createNotificationChannel(channel);
        }
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, "mimoza_reminders")
                : new Notification.Builder(context);
        builder.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Mimoza 🌸")
                .setContentText(message).setAutoCancel(true).setPriority(Notification.PRIORITY_DEFAULT);
        String key = intent.getStringExtra("key");
        manager.notify(key == null ? 1 : key.hashCode(), builder.build());
    }
}