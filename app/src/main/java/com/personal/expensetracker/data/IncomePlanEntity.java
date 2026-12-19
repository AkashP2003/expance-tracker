package com.personal.expensetracker.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import java.util.UUID;

@Entity(tableName = "income_plans")
public class IncomePlanEntity {
    @PrimaryKey(autoGenerate = true) public long id;
    public String syncId;
    public String label;
    public long expectedAmountPaise;
    public long nextPayDateMillis;
    public int cycleDays;
    public boolean active;

    public IncomePlanEntity(String label, long expectedAmountPaise, long nextPayDateMillis, int cycleDays) {
        this.syncId = UUID.randomUUID().toString();
        this.label = label;
        this.expectedAmountPaise = expectedAmountPaise;
        this.nextPayDateMillis = nextPayDateMillis;
        this.cycleDays = cycleDays;
        this.active = true;
    }
}
