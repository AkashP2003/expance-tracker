package com.personal.expensetracker.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import androidx.lifecycle.LiveData;

@Dao public interface IncomePlanDao {
    @Query("SELECT * FROM income_plans WHERE active=1 ORDER BY nextPayDateMillis LIMIT 1") LiveData<IncomePlanEntity> observeCurrent();
    @Query("SELECT * FROM income_plans WHERE active=1 ORDER BY nextPayDateMillis LIMIT 1") IncomePlanEntity current();
    @Insert long insert(IncomePlanEntity plan);
    @Update void update(IncomePlanEntity plan);
    @Query("DELETE FROM income_plans WHERE id=:id") void delete(long id);
}
