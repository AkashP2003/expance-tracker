package com.personal.expensetracker.data;
import androidx.room.*;
import androidx.lifecycle.LiveData;
import java.util.List;
@Dao public interface BudgetDao {
 @Query("SELECT * FROM budgets ORDER BY year DESC, month DESC, category") LiveData<List<BudgetEntity>> observeAll();
 @Query("SELECT * FROM budgets WHERE year=:year AND month=:month") List<BudgetEntity> forMonth(int year,int month);
 @Query("SELECT * FROM budgets WHERE category=:category AND year=:year AND month=:month LIMIT 1") BudgetEntity forCategoryMonth(String category,int year,int month);
 @Insert long insert(BudgetEntity item); @Update void update(BudgetEntity item); @Delete void delete(BudgetEntity item);
}
