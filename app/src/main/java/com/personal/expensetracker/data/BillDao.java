package com.personal.expensetracker.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import androidx.lifecycle.LiveData;
import java.util.List;

@Dao public interface BillDao {
    @Query("SELECT * FROM bills WHERE active=1 ORDER BY dueDateMillis") LiveData<List<BillEntity>> observeActive();
    @Query("SELECT * FROM bills WHERE active=1 ORDER BY dueDateMillis") List<BillEntity> active();
    @Query("SELECT * FROM bills WHERE active=1 AND dueDateMillis>=:start AND dueDateMillis<:end ORDER BY dueDateMillis") List<BillEntity> dueBetween(long start,long end);
    @Insert long insert(BillEntity bill);
    @Update void update(BillEntity bill);
    @Query("DELETE FROM bills WHERE id=:id") void delete(long id);
}
