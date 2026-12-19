package com.personal.expensetracker.repository;

import android.content.Context;
import androidx.lifecycle.LiveData;
import com.personal.expensetracker.data.*;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ExpenseRepository {
 private final AppDatabase db; private final ExecutorService io=Executors.newSingleThreadExecutor();
 public ExpenseRepository(Context context){db=AppDatabase.get(context);}
 public LiveData<List<TransactionEntity>> transactions(){return db.transactions().observeAll();}
 public LiveData<List<TransactionEntity>> search(String q){return db.transactions().search(q);}
 public LiveData<List<CategoryEntity>> categories(){return db.categories().observeAll();}
 public void add(TransactionEntity t){io.execute(()->db.transactions().insert(t));}
 public void update(TransactionEntity t){io.execute(()->{t.updatedAt=System.currentTimeMillis();db.transactions().update(t);});}
 public void delete(TransactionEntity t){io.execute(()->db.transactions().delete(t));}
 public void addCategory(CategoryEntity c){io.execute(()->db.categories().insert(c));}
 public void createDefaults(){io.execute(()->{if(!db.categories().byType("EXPENSE").isEmpty())return;String[] e={"Food","Transportation","Shopping","Entertainment","Healthcare","Education","Bills","Rent","Groceries","Travel","Personal","Other"};String[] i={"Salary","Freelancing","Business","Investment","Interest","Other"};for(String n:e)db.categories().insert(new CategoryEntity(n,"EXPENSE","category",true));for(String n:i)db.categories().insert(new CategoryEntity(n,"INCOME","income",true));});}
 public void deleteCategory(CategoryEntity c, Runnable result){io.execute(()->{if(db.categories().usageCount(c.name)==0)db.categories().delete(c);if(result!=null)result.run();});}
}
