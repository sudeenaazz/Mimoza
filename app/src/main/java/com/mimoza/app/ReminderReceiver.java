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
        String key = intent.getStringExtra("key");
        String title = "Duman 🐈";
        if (key != null && key.contains("meal")) message = "Acıktım! Seninle yemek molası verelim mi? 🍓";
        else if (key != null && key.contains("water")) message = "Birlikte biraz su içelim mi? Benim de su molam geldi. 💧";
        else if (key != null && key.contains("medicine")) message = "Kendine iyi bakmayı unutma; Duman seni bekliyor. 💗";
        builder.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title)
                .setContentText(message).setAutoCancel(true).setPriority(Notification.PRIORITY_DEFAULT);
        manager.notify(key == null ? 1 : key.hashCode(), builder.build());

        if ("journal_reminder".equals(key)) {
            java.util.Calendar next = java.util.Calendar.getInstance();
            next.add(java.util.Calendar.DAY_OF_YEAR, 1);
            java.util.Random random = new java.util.Random();
            next.set(java.util.Calendar.HOUR_OF_DAY, 9 + random.nextInt(12));
            next.set(java.util.Calendar.MINUTE, random.nextInt(60));
            next.set(java.util.Calendar.SECOND, 0);
            next.set(java.util.Calendar.MILLISECOND, 0);
            Intent nextIntent = new Intent(context, ReminderReceiver.class);
            nextIntent.putExtra("message", "Bugünkü yemek, su ve günlük notlarını eklemeyi unutma 🌸");
            nextIntent.putExtra("key", "journal_reminder");
            int flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT
                    | (Build.VERSION.SDK_INT >= 23 ? android.app.PendingIntent.FLAG_IMMUTABLE : 0);
            android.app.PendingIntent pending = android.app.PendingIntent.getBroadcast(
                    context, "journal_reminder".hashCode(), nextIntent, flags);
            android.app.AlarmManager alarm = (android.app.AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
            if (alarm != null) alarm.setInexact(android.app.AlarmManager.RTC_WAKEUP, next.getTimeInMillis(), pending);
        }
    }
}