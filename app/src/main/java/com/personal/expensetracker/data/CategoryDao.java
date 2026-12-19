package com.personal.expensetracker.data;
import androidx.lifecycle.LiveData;
import androidx.room.*;
import java.util.List;
@Dao public interface CategoryDao {
 @Query("SELECT * FROM categories ORDER BY name") LiveData<List<CategoryEntity>> observeAll();
 @Query("SELECT * FROM categories WHERE type=:type ORDER BY name") List<CategoryEntity> byType(String type);
 @Query("SELECT COUNT(*) FROM transactions WHERE category=:name") int usageCount(String name);
 @Query("UPDATE transactions SET category=:newName WHERE category=:oldName") void renameTransactions(String oldName,String newName);
 @Insert long insert(CategoryEntity item); @Update void update(CategoryEntity item); @Delete void delete(CategoryEntity item);
}
