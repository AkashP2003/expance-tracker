package com.personal.expensetracker.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao public interface HouseholdMemberDao {
    @Query("SELECT * FROM household_members WHERE active=1 ORDER BY id") LiveData<List<HouseholdMemberEntity>> observeActive();
    @Query("SELECT * FROM household_members WHERE active=1 ORDER BY id") List<HouseholdMemberEntity> active();
    @Insert long insert(HouseholdMemberEntity member);
    @Update void update(HouseholdMemberEntity member);
    @Query("DELETE FROM household_members WHERE id=:id") void delete(long id);
    @Query("UPDATE household_members SET active=0 WHERE id=:id") void archive(long id);
}
