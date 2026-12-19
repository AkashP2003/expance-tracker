package com.personal.expensetracker.data;
import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities={TransactionEntity.class,CategoryEntity.class,BudgetEntity.class},version=1,exportSchema=true)
public abstract class AppDatabase extends RoomDatabase {
 public abstract TransactionDao transactions(); public abstract CategoryDao categories(); public abstract BudgetDao budgets();
 private static volatile AppDatabase INSTANCE;
 public static AppDatabase get(Context context){if(INSTANCE==null)synchronized(AppDatabase.class){if(INSTANCE==null)INSTANCE=Room.databaseBuilder(context.getApplicationContext(),AppDatabase.class,"expense-tracker.db").build();}return INSTANCE;}
}
