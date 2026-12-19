package com.personal.expensetracker.ui;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.personal.expensetracker.data.*;
import com.personal.expensetracker.repository.ExpenseRepository;
import java.util.List;
import java.util.function.Consumer;

public class ExpenseViewModel extends AndroidViewModel {
    private final ExpenseRepository repo;
    public ExpenseViewModel(@NonNull Application app) { super(app); repo = new ExpenseRepository(app); repo.createDefaults(); repo.processDueRecurring(); }
    public LiveData<List<TransactionEntity>> transactions() { return repo.transactions(); }
    public LiveData<List<DebtEntity>> debts() { return repo.debts(); }
    public LiveData<List<TransactionEntity>> recent(int limit) { return repo.recent(limit); }
    public LiveData<List<TransactionEntity>> search(String query) { return repo.search(query); }
    public LiveData<List<CategoryEntity>> categories() { return repo.categories(); }
    public LiveData<List<HouseholdMemberEntity>> members() { return repo.members(); }
    public LiveData<List<BillEntity>> observeBills() { return repo.observeBills(); }
    public LiveData<List<BudgetEntity>> observeBudgets() { return repo.observeBudgets(); }
    public LiveData<IncomePlanEntity> observeIncomePlan() { return repo.observeIncomePlan(); }
    public List<CategoryEntity> categoryList(String type) { return repo.categoryList(type); }
    public List<HouseholdMemberEntity> memberList() { return repo.memberList(); }
    public List<BillEntity> bills() { return repo.bills(); }
    public List<RecurringRuleEntity> recurringRules() { return repo.recurringRules(); }
    public void recurringRules(java.util.function.Consumer<List<RecurringRuleEntity>> callback) { repo.recurringRules(callback); }
    public List<BudgetEntity> budgets(int year, int month) { return repo.budgets(year, month); }
    public IncomePlanEntity incomePlan() { return repo.incomePlan(); }
    public List<TransactionEntity> inRange(long start, long end) { return repo.inRange(start, end); }
    public long expenses(long start, long end) { return repo.expenses(start, end); }
    public long categoryExpenses(String category, long start, long end) { return repo.categoryExpenses(category, start, end); }
    public long unsettledAmount(String member) { return repo.unsettledAmount(member); }
    public void unsettledAmount(String member, java.util.function.Consumer<Long> callback) { repo.unsettledAmount(member, callback); }
    public List<TransactionShareEntity> shares(long transactionId) { return repo.shares(transactionId); }
    public List<TransactionShareEntity> unsettledShares() { return repo.unsettledShares(); }
    public List<BillEntity> dueBills(long start,long end) { return repo.dueBills(start,end); }
    public void exportTransactions(Consumer<List<TransactionEntity>> callback) { repo.exportTransactions(callback); }
    public void importTransactions(List<TransactionEntity> items,Consumer<Integer> callback) { repo.importTransactions(items,callback); }
    public void add(TransactionEntity t) { repo.add(t); }
    public void add(TransactionEntity t, Consumer<Long> callback) { repo.add(t, callback); }
    public void add(TransactionEntity t, List<TransactionShareEntity> shares, Consumer<Long> callback) { repo.add(t, shares, callback); }
    public void update(TransactionEntity t) { repo.update(t); }
    public void update(TransactionEntity t,List<TransactionShareEntity> shares) { repo.update(t,shares); }
    public void delete(TransactionEntity t) { repo.delete(t); }
    public void delete(TransactionEntity t, Consumer<Boolean> callback) { repo.delete(t, callback); }
    public void restore(long id) { repo.restoreTransaction(id); }
    public void addCategory(CategoryEntity c) { repo.addCategory(c); }
    public void saveCategory(CategoryEntity c,String oldName){repo.saveCategory(c,oldName);}
    public void deleteCategory(CategoryEntity c,java.util.function.Consumer<Boolean> result) { repo.deleteCategory(c, result); }
    public void addMember(String name) { repo.addMember(name); }
    public void updateMember(HouseholdMemberEntity member,String oldName){repo.updateMember(member,oldName);}
    public void deleteMember(HouseholdMemberEntity member,java.util.function.Consumer<Boolean> callback){repo.deleteMember(member,callback);}
    public void addBill(BillEntity bill) { repo.addBill(bill); }
    public void updateBill(BillEntity bill){repo.updateBill(bill);}
    public void deleteBill(long id) { repo.deleteBill(id); }
    public void payBill(BillEntity bill) { repo.payBill(bill); }
    public void addBudget(BudgetEntity budget) { repo.addBudget(budget); }
    public void deleteBudget(BudgetEntity budget){repo.deleteBudget(budget);}
    public void saveIncomePlan(IncomePlanEntity plan) { repo.saveIncomePlan(plan); }
    public void deleteIncomePlan(long id){repo.deleteIncomePlan(id);}
    public void addRecurring(RecurringRuleEntity rule) { repo.addRecurring(rule); }
    public void updateRecurring(RecurringRuleEntity rule){repo.updateRecurring(rule);}
    public void deleteRecurring(long id) { repo.deleteRecurring(id); }
    public void settleMember(String member) { repo.settleMember(member); }
    public long debtNet(String person) { return repo.debtNet(person); }
    public void addDebt(DebtEntity debt, java.util.function.Consumer<Long> callback) { repo.addDebt(debt, callback); }
    public void settleDebt(long id, java.util.function.Consumer<Boolean> callback) { repo.settleDebt(id, callback); }
    public void updateDebt(DebtEntity debt){repo.updateDebt(debt);}
    public void deleteDebt(long id){repo.deleteDebt(id);}
}
