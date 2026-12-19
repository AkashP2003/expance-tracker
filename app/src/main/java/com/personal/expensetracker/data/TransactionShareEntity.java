package com.personal.expensetracker.data;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "transaction_shares", indices = {@Index("transactionId"), @Index("memberName")})
public class TransactionShareEntity {
    @PrimaryKey(autoGenerate = true) public long id;
    public long transactionId;
    public String memberName;
    public long owedPaise;
    public boolean settled;

    public TransactionShareEntity(long transactionId, String memberName, long owedPaise) {
        this.transactionId = transactionId;
        this.memberName = memberName;
        this.owedPaise = owedPaise;
        this.settled = false;
    }
}
