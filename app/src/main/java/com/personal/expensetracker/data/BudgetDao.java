package com.personal.expensetracker.data;
import androidx.room.*;
import java.util.List;
@Dao public interface BudgetDao {
 @Query("SELECT * FROM budgets WHERE year=:year AND month=:month") List<BudgetEntity> forMonth(int year,int month);
 @Insert long insert(BudgetEntity item); @Update void update(BudgetEntity item); @Delete void delete(BudgetEntity item);
}
