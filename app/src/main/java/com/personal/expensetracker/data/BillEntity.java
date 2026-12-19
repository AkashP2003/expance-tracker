package com.personal.expensetracker.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import java.util.UUID;

@Entity(tableName = "bills")
public class BillEntity {
    @PrimaryKey(autoGenerate = true) public long id;
    public String syncId;
    public String title;
    public long amountPaise;
    public String category;
    public long dueDateMillis;
    public int repeatDays;
    public boolean active;
    public String notes;

    public BillEntity(String title, long amountPaise, String category, long dueDateMillis,
                      int repeatDays, String notes) {
        this.syncId = UUID.randomUUID().toString();
        this.title = title;
        this.amountPaise = amountPaise;
        this.category = category;
        this.dueDateMillis = dueDateMillis;
        this.repeatDays = repeatDays;
        this.active = true;
        this.notes = notes;
    }
}
