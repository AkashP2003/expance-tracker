package com.personal.expensetracker.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;
import androidx.annotation.NonNull;
import java.util.UUID;

@Entity(tableName = "recurring_rules")
public class RecurringRuleEntity {
    @PrimaryKey(autoGenerate = true) public long id;
    public String syncId;
    public String title;
    public long amountPaise;
    public String type;
    public String category;
    public String paymentMethod;
    public String accountName;
    public String paidBy;
    public String notes;
    public int intervalDays;
    public long nextDateMillis;
    public boolean active;
    @NonNull @ColumnInfo(defaultValue = "'INTERVAL'") public String scheduleType;
    @ColumnInfo(defaultValue = "0") public int monthlyDay;
    @ColumnInfo(defaultValue = "1") public int intervalMonths;

    public RecurringRuleEntity(String title, long amountPaise, String type, String category,
                               String paymentMethod, String accountName, String paidBy,
                               String notes, int intervalDays, long nextDateMillis) {
        this.syncId = UUID.randomUUID().toString();
        this.title = title;
        this.amountPaise = amountPaise;
        this.type = type;
        this.category = category;
        this.paymentMethod = paymentMethod;
        this.accountName = accountName;
        this.paidBy = paidBy;
        this.notes = notes;
        this.intervalDays = intervalDays;
        this.nextDateMillis = nextDateMillis;
        this.active = true;
        this.scheduleType = "INTERVAL";
        this.monthlyDay = 0;
        this.intervalMonths = 1;
    }
}
