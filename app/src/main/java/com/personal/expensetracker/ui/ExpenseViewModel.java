package com.personal.expensetracker.ui;
import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.personal.expensetracker.data.*;
import com.personal.expensetracker.repository.ExpenseRepository;
import java.util.List;
public class ExpenseViewModel extends AndroidViewModel {
 private final ExpenseRepository repo;
 public ExpenseViewModel(@NonNull Application app){super(app);repo=new ExpenseRepository(app);repo.createDefaults();}
 public LiveData<List<TransactionEntity>> transactions(){return repo.transactions();}
 public LiveData<List<TransactionEntity>> search(String query){return repo.search(query);}
 public LiveData<List<CategoryEntity>> categories(){return repo.categories();}
 public void add(TransactionEntity t){repo.add(t);} public void update(TransactionEntity t){repo.update(t);} public void delete(TransactionEntity t){repo.delete(t);} public void addCategory(CategoryEntity c){repo.addCategory(c);}
}
