package com.personal.expensetracker.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao public interface TransactionShareDao {
    @Query("SELECT * FROM transaction_shares WHERE transactionId=:transactionId") List<TransactionShareEntity> forTransaction(long transactionId);
    @Query("SELECT COALESCE(SUM(owedPaise),0) FROM transaction_shares WHERE memberName=:member AND settled=0") long owedTo(String member);
    @Query("SELECT * FROM transaction_shares WHERE settled=0 ORDER BY memberName") List<TransactionShareEntity> allUnsettled();
    @Insert long insert(TransactionShareEntity share);
    @Insert void insertAll(List<TransactionShareEntity> shares);
    @Query("DELETE FROM transaction_shares WHERE transactionId=:transactionId") void deleteForTransaction(long transactionId);
    @Query("UPDATE transaction_shares SET settled=1 WHERE id=:shareId") void settle(long shareId);
    @Query("UPDATE transaction_shares SET settled=1 WHERE memberName=:memberName AND settled=0") void settleMember(String memberName);
    @Query("UPDATE transaction_shares SET memberName=:newName WHERE memberName=:oldName") void renameMember(String oldName,String newName);
    @Query("SELECT COUNT(*) FROM transaction_shares WHERE memberName=:name") int memberUsage(String name);
}
