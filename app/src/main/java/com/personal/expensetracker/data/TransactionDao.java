package com.personal.expensetracker.data;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import java.util.List;

@Dao public interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC") LiveData<List<TransactionEntity>> observeAll();
    @Query("SELECT * FROM transactions WHERE title LIKE '%' || :query || '%' ORDER BY dateMillis DESC") LiveData<List<TransactionEntity>> search(String query);
    @Query("SELECT * FROM transactions WHERE dateMillis BETWEEN :start AND :end ORDER BY dateMillis DESC") List<TransactionEntity> between(long start,long end);
    @Query("SELECT COALESCE(SUM(amountPaise),0) FROM transactions WHERE type='INCOME'") long income();
    @Query("SELECT COALESCE(SUM(amountPaise),0) FROM transactions WHERE type='EXPENSE'") long expenses();
    @Query("SELECT COALESCE(SUM(amountPaise),0) FROM transactions WHERE type='EXPENSE' AND dateMillis BETWEEN :start AND :end") long expensesBetween(long start,long end);
    @Query("SELECT COALESCE(SUM(amountPaise),0) FROM transactions WHERE type='EXPENSE' AND dateMillis >= :start AND dateMillis < :endExclusive") long expensesInRange(long start,long endExclusive);
    @Query("SELECT * FROM transactions WHERE id=:id LIMIT 1") TransactionEntity byId(long id);
    @Insert long insert(TransactionEntity item);
    @Update void update(TransactionEntity item);
    @Delete void delete(TransactionEntity item);
}
