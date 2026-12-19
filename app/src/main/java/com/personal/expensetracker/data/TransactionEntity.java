package com.personal.expensetracker.data;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "transactions", indices = {@Index("dateMillis"), @Index("category")})
public class TransactionEntity {
    @PrimaryKey(autoGenerate = true) public long id;
    public String title;
    public long amountPaise;
    public String type;
    public String category;
    public long dateMillis;
    public String notes;
    public long createdAt;
    public long updatedAt;
    public TransactionEntity(String title, long amountPaise, String type, String category, long dateMillis, String notes) {
        this.title=title; this.amountPaise=amountPaise; this.type=type; this.category=category; this.dateMillis=dateMillis; this.notes=notes;
        this.createdAt=System.currentTimeMillis(); this.updatedAt=createdAt;
    }
}
