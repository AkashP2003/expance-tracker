package com.personal.expensetracker.notification;

import android.Manifest;
import android.app.AlarmManager;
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
import com.personal.expensetracker.ui.MainActivity;

public class DebtReminderReceiver extends BroadcastReceiver {
    private static final String CHANNEL = "debt_reminders";
    public static void schedule(Context context, long debtId, String title, String debtor, String creditor, long when) {
        Intent intent = new Intent(context, DebtReminderReceiver.class).putExtra("id", (int) debtId)
                .putExtra("title", title).putExtra("debtor", debtor).putExtra("creditor", creditor);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pending = PendingIntent.getBroadcast(context, (int) (100000 + debtId), intent, flags);
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms != null) alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending);
    }
    public static void cancel(Context context, long id) {
        Intent intent = new Intent(context, DebtReminderReceiver.class);
        int flags = PendingIntent.FLAG_NO_CREATE;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pending = PendingIntent.getBroadcast(context, (int) (100000 + id), intent, flags);
        if (pending != null) { AlarmManager alarms=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE); if(alarms!=null)alarms.cancel(pending); pending.cancel(); }
    }
    @Override public void onReceive(Context context, Intent intent) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager manager=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
        if(manager==null)return;
        if(Build.VERSION.SDK_INT>=26)manager.createNotificationChannel(new NotificationChannel(CHANNEL,"People and settlement reminders",NotificationManager.IMPORTANCE_DEFAULT));
        Intent open=new Intent(context, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags=PendingIntent.FLAG_UPDATE_CURRENT; if(Build.VERSION.SDK_INT>=23)flags|=PendingIntent.FLAG_IMMUTABLE;
        PendingIntent content=PendingIntent.getActivity(context,7318,open,flags);
        String title=intent.getStringExtra("title"); String debtor=intent.getStringExtra("debtor"); String creditor=intent.getStringExtra("creditor");
        String body=debtor+" owes "+creditor+". Open Expance Tracker to review or mark it settled.";
        NotificationCompat.Builder notification=new NotificationCompat.Builder(context,CHANNEL).setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Payment reminder: "+title).setContentText(body).setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(content).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_DEFAULT);
        try { NotificationManagerCompat.from(context).notify(intent.getIntExtra("id",0),notification.build()); } catch(SecurityException ignored) { }
    }
}
