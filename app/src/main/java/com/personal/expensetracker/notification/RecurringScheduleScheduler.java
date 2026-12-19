package com.personal.expensetracker.notification;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.personal.expensetracker.data.RecurringRuleEntity;

public final class RecurringScheduleScheduler {
    private RecurringScheduleScheduler() { }

    public static void schedule(Context context, long id, long when) {
        Intent intent = new Intent(context, RecurringScheduleReceiver.class).putExtra("rule_id", id);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pending = PendingIntent.getBroadcast(context, requestCode(id), intent, flags);
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarms.canScheduleExactAlarms()) {
                try { alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending); }
                catch (SecurityException ignored) { alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending); }
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending);
            }
        }
    }

    public static void cancel(Context context, long id) {
        Intent intent = new Intent(context, RecurringScheduleReceiver.class);
        int flags = PendingIntent.FLAG_NO_CREATE;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pending = PendingIntent.getBroadcast(context, requestCode(id), intent, flags);
        if (pending != null) {
            AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (alarms != null) alarms.cancel(pending);
            pending.cancel();
        }
    }

    private static int requestCode(long id) { return (int) (200000 + id); }
}
