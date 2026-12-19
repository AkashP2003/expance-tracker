package com.personal.expensetracker.data;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "debts", indices = {@Index("dueDateMillis"), @Index("settled")})
public class DebtEntity {
    @PrimaryKey(autoGenerate = true) public long id;
    public String title;
    public String debtorName;
    public String creditorName;
    public long amountPaise;
    public long createdAtMillis;
    public long dueDateMillis;
    public Long settledAtMillis;
    public boolean settled;

    public DebtEntity(String title, String debtorName, String creditorName, long amountPaise, long dueDateMillis) {
        this.title = title; this.debtorName = debtorName; this.creditorName = creditorName;
        this.amountPaise = amountPaise; this.createdAtMillis = System.currentTimeMillis();
        this.dueDateMillis = dueDateMillis; this.settled = false; this.settledAtMillis = null;
    }
}
