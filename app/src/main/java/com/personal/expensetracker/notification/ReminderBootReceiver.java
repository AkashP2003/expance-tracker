package com.personal.expensetracker.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.personal.expensetracker.data.AppDatabase;
import com.personal.expensetracker.data.DebtEntity;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ReminderBootReceiver extends BroadcastReceiver {
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())
                || "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED".equals(intent.getAction())) {
            SpendingReminderScheduler.restore(context);
            PendingResult pending=goAsync();
            IO.execute(()->{try{for(DebtEntity debt:AppDatabase.get(context).debts().unsettled())DebtReminderReceiver.schedule(context,debt.id,debt.title,debt.debtorName,debt.creditorName,debt.dueDateMillis);}finally{pending.finish();}});
        }
    }
}
