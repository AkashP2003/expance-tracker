package com.personal.expensetracker.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao public interface DebtDao {
    @Query("SELECT * FROM debts ORDER BY settled ASC, dueDateMillis ASC, createdAtMillis DESC") LiveData<List<DebtEntity>> observeAll();
    @Query("SELECT COALESCE(SUM(CASE WHEN debtorName=:person THEN amountPaise ELSE -amountPaise END),0) FROM debts WHERE settled=0 AND (debtorName=:person OR creditorName=:person)") long netFor(String person);
    @Query("SELECT * FROM debts WHERE settled=0") List<DebtEntity> unsettled();
    @Insert long insert(DebtEntity debt);
    @Query("UPDATE debts SET settled=1, settledAtMillis=:whenMillis WHERE id=:id AND settled=0") int settle(long id, long whenMillis);
}
