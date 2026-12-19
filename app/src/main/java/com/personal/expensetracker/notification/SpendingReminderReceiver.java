package com.personal.expensetracker.notification;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.personal.expensetracker.R;
import com.personal.expensetracker.data.AppDatabase;
import com.personal.expensetracker.ui.MainActivity;

import java.text.NumberFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SpendingReminderReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "daily_spending";
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    @Override
    public void onReceive(Context context, Intent intent) {
        SpendingReminderScheduler.scheduleNextDay(context);
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;

        Context app = context.getApplicationContext();
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        long start = today.getTimeInMillis();
        today.add(Calendar.DAY_OF_YEAR, 1);
        long end = today.getTimeInMillis();

        PendingResult pendingResult = goAsync();
        IO.execute(() -> {
            try {
                long spent = AppDatabase.get(app).transactions().expensesInRange(start, end);
                showNotification(app, spent, false);
            } finally {
                pendingResult.finish();
            }
        });
    }

    public static void showTestNotification(Context context) {
        showNotification(context.getApplicationContext(), 0, true);
    }

    private static void showNotification(Context context, long spentPaise, boolean test) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    "Daily spending reminder", NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("A daily summary of today's recorded expenses.");
            manager.createNotificationChannel(channel);
        }

        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent contentIntent = PendingIntent.getActivity(context, 7315, open, flags);
        String amount = NumberFormat.getCurrencyInstance(new Locale("en", "IN")).format(spentPaise / 100.0);
        String title = test ? "Expance Tracker test" : "Today's spending";
        String body = test ? "Notifications are working on this device." : "You recorded " + amount + " in expenses today.";
        androidx.core.app.NotificationCompat.Builder notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        NotificationManagerCompat.from(context).notify(test ? 7317 : 7316, notification.build());
    }
}
