package com.personal.expensetracker.data;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;
import androidx.annotation.NonNull;
import java.util.UUID;

@Entity(tableName = "transactions", indices = {@Index("dateMillis"), @Index("category"), @Index(value = {"syncId"}, unique = true)})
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
    @NonNull @ColumnInfo(defaultValue = "''") public String syncId;
    @NonNull @ColumnInfo(defaultValue = "'Cash'") public String paymentMethod;
    @NonNull @ColumnInfo(defaultValue = "'Cash'") public String accountName;
    @NonNull @ColumnInfo(defaultValue = "'Me'") public String paidBy;
    @ColumnInfo(defaultValue = "0") public boolean shared;
    @NonNull @ColumnInfo(defaultValue = "''") public String sharedWith;
    @ColumnInfo(defaultValue = "0") public boolean scheduled;
    @NonNull @ColumnInfo(defaultValue = "''") public String scheduleLabel;
    public Long deletedAtMillis;
    public TransactionEntity(String title, long amountPaise, String type, String category, long dateMillis, String notes) {
        this.title=title; this.amountPaise=amountPaise; this.type=type; this.category=category; this.dateMillis=dateMillis; this.notes=notes;
        this.createdAt=System.currentTimeMillis(); this.updatedAt=createdAt;
        this.syncId=UUID.randomUUID().toString();
        this.paymentMethod="Cash"; this.accountName="Cash"; this.paidBy="Me"; this.shared=false; this.sharedWith=""; this.scheduled=false; this.scheduleLabel=""; this.deletedAtMillis=null;
    }
}
