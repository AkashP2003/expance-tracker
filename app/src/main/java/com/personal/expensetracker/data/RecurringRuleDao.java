package com.personal.expensetracker.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao public interface RecurringRuleDao {
    @Query("SELECT * FROM recurring_rules WHERE active=1 ORDER BY nextDateMillis") List<RecurringRuleEntity> active();
    @Query("SELECT * FROM recurring_rules WHERE active=1 AND nextDateMillis<=:now ORDER BY nextDateMillis") List<RecurringRuleEntity> due(long now);
    @Query("SELECT * FROM recurring_rules WHERE id=:id LIMIT 1") RecurringRuleEntity byId(long id);
    @Insert long insert(RecurringRuleEntity rule);
    @Update void update(RecurringRuleEntity rule);
    @Query("DELETE FROM recurring_rules WHERE id=:id") void delete(long id);
    @Query("UPDATE recurring_rules SET paidBy=:newName WHERE paidBy=:oldName") void renamePayer(String oldName,String newName);
    @Query("SELECT COUNT(*) FROM recurring_rules WHERE paidBy=:name") int payerUsage(String name);
}
