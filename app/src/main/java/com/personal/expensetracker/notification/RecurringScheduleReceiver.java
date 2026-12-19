package com.personal.expensetracker.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.personal.expensetracker.data.AppDatabase;
import com.personal.expensetracker.data.RecurringRuleEntity;
import com.personal.expensetracker.data.TransactionEntity;
import com.personal.expensetracker.util.RecurringDates;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RecurringScheduleReceiver extends BroadcastReceiver {
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    @Override public void onReceive(Context context, Intent intent) {
        long id = intent.getLongExtra("rule_id", -1);
        if (id < 0) return;
        Context app = context.getApplicationContext();
        PendingResult pending = goAsync();
        IO.execute(() -> {
            try {
                AppDatabase db = AppDatabase.get(app);
                db.runInTransaction(() -> {
                    RecurringRuleEntity rule = db.recurringRules().byId(id);
                    if (rule == null || !rule.active) return;
                    long now = System.currentTimeMillis();
                    int guard = 0;
                    while (rule.nextDateMillis <= now && guard++ < 24) {
                        TransactionEntity transaction = new TransactionEntity(rule.title, rule.amountPaise,
                                rule.type, rule.category, rule.nextDateMillis, rule.notes);
                        transaction.paymentMethod = rule.paymentMethod;
                        transaction.accountName = rule.accountName;
                        transaction.paidBy = rule.paidBy;
                        transaction.scheduled = true;
                        transaction.scheduleLabel = RecurringDates.label(rule);
                        db.transactions().insert(transaction);
                        rule.nextDateMillis = RecurringDates.nextDate(rule);
                    }
                    db.recurringRules().update(rule);
                    RecurringScheduleScheduler.schedule(app, id, rule.nextDateMillis);
                });
            } finally {
                pending.finish();
            }
        });
    }
}
