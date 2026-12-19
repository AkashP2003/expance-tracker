package com.personal.expensetracker.notification;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

public final class SpendingReminderScheduler {
    private static final String PREFS = "spending_reminder";
    private static final int REQUEST_CODE = 7314;

    private SpendingReminderScheduler() { }

    public static void schedule(Context context, int hour, int minute) {
        Context appContext = context.getApplicationContext();
        appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean("enabled", true)
                .putBoolean("pending", false)
                .putInt("hour", hour)
                .putInt("minute", minute)
                .apply();

        AlarmManager alarms = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;
        Calendar first = nextOccurrence(hour, minute);
        scheduleOnce(appContext, alarms, first.getTimeInMillis());
    }

    public static boolean canSchedulePrecisely(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true;
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        return alarms != null && alarms.canScheduleExactAlarms();
    }

    public static void scheduleNextDay(Context context) {
        Context appContext = context.getApplicationContext();
        if (!isEnabled(appContext)) return;
        AlarmManager alarms = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;
        Calendar next = nextOccurrence(getHour(appContext), getMinute(appContext));
        if (next.getTimeInMillis() <= System.currentTimeMillis()) next.add(Calendar.DAY_OF_YEAR, 1);
        scheduleOnce(appContext, alarms, next.getTimeInMillis());
    }

    private static Calendar nextOccurrence(int hour, int minute) {
        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, hour);
        next.set(Calendar.MINUTE, minute);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (next.getTimeInMillis() <= System.currentTimeMillis()) next.add(Calendar.DAY_OF_YEAR, 1);
        return next;
    }

    private static void scheduleOnce(Context context, AlarmManager alarms, long triggerAtMillis) {
        PendingIntent pendingIntent = reminderIntent(context);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canSchedulePrecisely(context)) {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            } else {
                alarms.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            }
        } catch (SecurityException permissionRevoked) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        }
    }

    public static void cancel(Context context) {
        Context appContext = context.getApplicationContext();
        AlarmManager alarms = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (alarms != null) alarms.cancel(reminderIntent(appContext));
        appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean("enabled", false)
                .putBoolean("pending", false)
                .apply();
    }

    public static boolean isEnabled(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean("enabled", false);
    }

    public static void rememberPendingTime(Context context, int hour, int minute) {
        context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean("enabled", false)
                .putBoolean("pending", true)
                .putInt("hour", hour)
                .putInt("minute", minute)
                .apply();
    }

    public static boolean isPending(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean("pending", false);
    }

    public static int getHour(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt("hour", 20);
    }

    public static int getMinute(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt("minute", 0);
    }

    public static void restore(Context context) {
        if (isPending(context) && canSchedulePrecisely(context)) {
            schedule(context, getHour(context), getMinute(context));
        } else if (isEnabled(context)) {
            schedule(context, getHour(context), getMinute(context));
        }
    }

    private static PendingIntent reminderIntent(Context context) {
        Intent intent = new Intent(context, SpendingReminderReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent, flags);
    }
}
