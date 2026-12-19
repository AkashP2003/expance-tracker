package com.personal.expensetracker.data;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import java.util.List;

@Dao public interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE deletedAtMillis IS NULL ORDER BY dateMillis DESC, id DESC") LiveData<List<TransactionEntity>> observeAll();
    @Query("SELECT * FROM transactions WHERE deletedAtMillis IS NULL AND (title LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR notes LIKE '%' || :query || '%') ORDER BY dateMillis DESC, id DESC") LiveData<List<TransactionEntity>> search(String query);
    @Query("SELECT * FROM transactions WHERE deletedAtMillis IS NULL AND dateMillis BETWEEN :start AND :end ORDER BY dateMillis DESC") List<TransactionEntity> between(long start,long end);
    @Query("SELECT COALESCE(SUM(amountPaise),0) FROM transactions WHERE deletedAtMillis IS NULL AND type='INCOME'") long income();
    @Query("SELECT COALESCE(SUM(amountPaise),0) FROM transactions WHERE deletedAtMillis IS NULL AND type='EXPENSE'") long expenses();
    @Query("SELECT COALESCE(SUM(amountPaise),0) FROM transactions WHERE deletedAtMillis IS NULL AND type='EXPENSE' AND dateMillis BETWEEN :start AND :end") long expensesBetween(long start,long end);
    @Query("SELECT COALESCE(SUM(amountPaise),0) FROM transactions WHERE deletedAtMillis IS NULL AND type='EXPENSE' AND dateMillis >= :start AND dateMillis < :endExclusive") long expensesInRange(long start,long endExclusive);
    @Query("SELECT * FROM transactions WHERE deletedAtMillis IS NULL AND dateMillis >= :start AND dateMillis < :endExclusive ORDER BY dateMillis DESC, id DESC") List<TransactionEntity> inRange(long start,long endExclusive);
    @Query("SELECT * FROM transactions WHERE deletedAtMillis IS NULL ORDER BY dateMillis DESC, id DESC LIMIT :limit") LiveData<List<TransactionEntity>> recent(int limit);
    @Query("SELECT COALESCE(SUM(amountPaise),0) FROM transactions WHERE deletedAtMillis IS NULL AND type='EXPENSE' AND category=:category AND dateMillis >= :start AND dateMillis < :endExclusive") long categoryExpenses(String category,long start,long endExclusive);
    @Query("SELECT COALESCE(SUM(amountPaise),0) FROM transactions WHERE deletedAtMillis IS NULL AND type='EXPENSE' AND dateMillis >= :start AND dateMillis < :endExclusive") long expensesInRangeAggregate(long start,long endExclusive);
    @Query("SELECT * FROM transactions WHERE id=:id AND deletedAtMillis IS NULL LIMIT 1") TransactionEntity byId(long id);
    @Insert long insert(TransactionEntity item);
    @Update void update(TransactionEntity item);
    @Delete void delete(TransactionEntity item);
    @Query("UPDATE transactions SET deletedAtMillis=:deletedAt, updatedAt=:deletedAt WHERE id=:id") void softDelete(long id,long deletedAt);
    @Query("UPDATE transactions SET deletedAtMillis=NULL, updatedAt=:restoredAt WHERE id=:id") void restore(long id,long restoredAt);
    @Query("DELETE FROM transactions WHERE id=:id") void hardDelete(long id);
    @Query("UPDATE transactions SET paidBy=:newName WHERE paidBy=:oldName") void renamePayer(String oldName,String newName);
    @Query("SELECT COUNT(*) FROM transactions WHERE paidBy=:name AND deletedAtMillis IS NULL") int payerUsage(String name);
}
