package com.personal.expensetracker.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import androidx.lifecycle.LiveData;
import com.personal.expensetracker.data.*;
import com.personal.expensetracker.notification.RecurringScheduleScheduler;
import com.personal.expensetracker.util.RecurringDates;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class ExpenseRepository {
    private final AppDatabase db;
    private final Context app;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    public ExpenseRepository(Context context) { app=context.getApplicationContext(); db = AppDatabase.get(app); }

    public LiveData<List<TransactionEntity>> transactions() { return db.transactions().observeAll(); }
    public LiveData<List<DebtEntity>> debts() { return db.debts().observeAll(); }
    public LiveData<List<TransactionEntity>> recent(int limit) { return db.transactions().recent(limit); }
    public LiveData<List<TransactionEntity>> search(String query) { return db.transactions().search(query); }
    public List<TransactionEntity> inRange(long start, long end) { return db.transactions().inRange(start, end); }
    public LiveData<List<CategoryEntity>> categories() { return db.categories().observeAll(); }
    public List<CategoryEntity> categoryList(String type) { return db.categories().byType(type); }
    public LiveData<List<HouseholdMemberEntity>> members() { return db.householdMembers().observeActive(); }
    public LiveData<List<BillEntity>> observeBills() { return db.bills().observeActive(); }
    public LiveData<List<BudgetEntity>> observeBudgets() { return db.budgets().observeAll(); }
    public LiveData<IncomePlanEntity> observeIncomePlan() { return db.incomePlans().observeCurrent(); }
    public List<HouseholdMemberEntity> memberList() { return db.householdMembers().active(); }
    public List<BillEntity> bills() { return db.bills().active(); }
    public List<RecurringRuleEntity> recurringRules() { return db.recurringRules().active(); }
    public void recurringRules(Consumer<List<RecurringRuleEntity>> result) { io.execute(() -> { List<RecurringRuleEntity> rows=db.recurringRules().active(); main.post(() -> result.accept(rows)); }); }
    public List<BudgetEntity> budgets(int year, int month) { return db.budgets().forMonth(year, month); }
    public IncomePlanEntity incomePlan() { return db.incomePlans().current(); }
    public long expenses(long start, long endExclusive) { return db.transactions().expensesInRangeAggregate(start, endExclusive); }
    public long categoryExpenses(String category, long start, long endExclusive) { return db.transactions().categoryExpenses(category, start, endExclusive); }
    public long unsettledAmount(String member) { return db.transactionShares().owedTo(member); }
    public void unsettledAmount(String member, Consumer<Long> result) { io.execute(() -> { long amount=db.transactionShares().owedTo(member); main.post(() -> result.accept(amount)); }); }
    public List<TransactionShareEntity> shares(long transactionId) { return db.transactionShares().forTransaction(transactionId); }
    public List<TransactionShareEntity> unsettledShares() { return db.transactionShares().allUnsettled(); }
    public List<BillEntity> dueBills(long start, long end) { return db.bills().dueBetween(start, end); }
    public long debtNet(String person) { return db.debts().netFor(person); }
    public void addDebt(DebtEntity debt, Consumer<Long> result) { io.execute(() -> { long id=db.debts().insert(debt); if(result!=null)main.post(()->result.accept(id)); }); }
    public void settleDebt(long id, Consumer<Boolean> result) { io.execute(() -> { boolean done=db.debts().settle(id,System.currentTimeMillis())>0; if(result!=null)main.post(()->result.accept(done)); }); }
    public void updateDebt(DebtEntity debt){io.execute(()->db.debts().update(debt));}
    public void deleteDebt(long id){io.execute(()->db.debts().deleteOpen(id));}

    public void add(TransactionEntity transaction, Consumer<Long> result) {
        io.execute(() -> {
            long id = db.transactions().insert(transaction);
            if (result != null) main.post(() -> result.accept(id));
        });
    }
    public void add(TransactionEntity transaction) { add(transaction, null); }
    public void add(TransactionEntity transaction, List<TransactionShareEntity> shares, Consumer<Long> result) {
        io.execute(() -> {
            db.runInTransaction(() -> {
                long id = db.transactions().insert(transaction);
                if (shares != null && !shares.isEmpty()) {
                    for (TransactionShareEntity share : shares) share.transactionId = id;
                    db.transactionShares().insertAll(shares);
                }
                if (result != null) main.post(() -> result.accept(id));
            });
        });
    }

    public void update(TransactionEntity transaction) {
        io.execute(() -> {
            transaction.updatedAt = System.currentTimeMillis();
            db.transactions().update(transaction);
        });
    }
    public void update(TransactionEntity transaction, List<TransactionShareEntity> shares) {
        io.execute(() -> {
            transaction.updatedAt = System.currentTimeMillis();
            db.runInTransaction(() -> {
                db.transactions().update(transaction);
                db.transactionShares().deleteForTransaction(transaction.id);
                if (shares != null && !shares.isEmpty()) {
                    for (TransactionShareEntity share : shares) share.transactionId = transaction.id;
                    db.transactionShares().insertAll(shares);
                }
            });
        });
    }

    public void delete(TransactionEntity transaction, Consumer<Boolean> result) {
        io.execute(() -> {
            db.transactions().softDelete(transaction.id, System.currentTimeMillis());
            if (result != null) main.post(() -> result.accept(true));
        });
    }
    public void delete(TransactionEntity transaction) { delete(transaction, null); }
    public void restoreTransaction(long id) { io.execute(() -> db.transactions().restore(id, System.currentTimeMillis())); }

    public void addCategory(CategoryEntity category) { io.execute(() -> db.categories().insert(category)); }
    public void saveCategory(CategoryEntity category,String oldName) { io.execute(() -> db.runInTransaction(() -> {db.categories().update(category);if(oldName!=null&&!oldName.equals(category.name)){db.categories().renameTransactions(oldName,category.name);db.budgets().renameCategory(oldName,category.name);}})); }
    public void deleteCategory(CategoryEntity category, Consumer<Boolean> result) {
        io.execute(() -> {
            boolean removed=!"Other".equalsIgnoreCase(category.name);
            if(removed)db.runInTransaction(()->{if(db.categories().usageCount(category.name)>0)db.categories().renameTransactions(category.name,"Other");db.budgets().deleteForCategory(category.name);db.categories().delete(category);});
            if (result != null) main.post(() -> result.accept(removed));
        });
    }
    public void addMember(String name) { io.execute(() -> db.householdMembers().insert(new HouseholdMemberEntity(name))); }
    public void updateMember(HouseholdMemberEntity member,String oldName){io.execute(()->db.runInTransaction(()->{db.householdMembers().update(member);if(!oldName.equals(member.name)){db.debts().renameDebtor(oldName,member.name);db.debts().renameCreditor(oldName,member.name);db.transactions().renamePayer(oldName,member.name);db.recurringRules().renamePayer(oldName,member.name);db.transactionShares().renameMember(oldName,member.name);}}));}
    public void deleteMember(HouseholdMemberEntity member,Consumer<Boolean> result){io.execute(()->{boolean canRemove=!"Me".equals(member.name)&&db.debts().anyForPerson(member.name)==0&&db.transactions().payerUsage(member.name)==0&&db.transactionShares().memberUsage(member.name)==0&&db.recurringRules().payerUsage(member.name)==0;if(canRemove)db.householdMembers().archive(member.id);if(result!=null)main.post(()->result.accept(canRemove));});}
    public void addBill(BillEntity bill) { io.execute(() -> db.bills().insert(bill)); }
    public void updateBill(BillEntity bill){io.execute(()->db.bills().update(bill));}
    public void deleteBill(long id) { io.execute(() -> db.bills().delete(id)); }
    public void payBill(BillEntity bill) {
        io.execute(() -> db.runInTransaction(() -> {
            TransactionEntity transaction = new TransactionEntity(bill.title, bill.amountPaise, "EXPENSE",
                    bill.category, System.currentTimeMillis(), bill.notes);
            transaction.paymentMethod = "UPI";
            transaction.accountName = "UPI";
            db.transactions().insert(transaction);
            if (bill.repeatDays > 0) {
                do { bill.dueDateMillis += bill.repeatDays * 24L * 60L * 60L * 1000L; }
                while (bill.dueDateMillis <= System.currentTimeMillis());
                db.bills().update(bill);
            } else db.bills().delete(bill.id);
        }));
    }
    public void addBudget(BudgetEntity budget) {
        io.execute(() -> {
            BudgetEntity existing = db.budgets().forCategoryMonth(budget.category, budget.year, budget.month);
            if (existing == null) db.budgets().insert(budget);
            else { existing.amountPaise = budget.amountPaise; db.budgets().update(existing); }
        });
    }
    public void deleteBudget(BudgetEntity budget){io.execute(()->db.budgets().delete(budget));}
    public void deleteIncomePlan(long id){io.execute(()->db.incomePlans().delete(id));}
    public void saveIncomePlan(IncomePlanEntity plan) {
        io.execute(() -> {
            IncomePlanEntity existing = db.incomePlans().current();
            if (existing == null) db.incomePlans().insert(plan);
            else { plan.id = existing.id; db.incomePlans().update(plan); }
        });
    }
    public void addRecurring(RecurringRuleEntity rule) { io.execute(() -> {rule.id=db.recurringRules().insert(rule);RecurringScheduleScheduler.schedule(app,rule.id,rule.nextDateMillis);}); }
    public void updateRecurring(RecurringRuleEntity rule){io.execute(()->{db.recurringRules().update(rule);RecurringScheduleScheduler.schedule(app,rule.id,rule.nextDateMillis);});}
    public void deleteRecurring(long id) { io.execute(() -> {db.recurringRules().delete(id);RecurringScheduleScheduler.cancel(app,id);}); }
    public void settleMember(String memberName) {
        io.execute(() -> db.runInTransaction(() -> {
            long amount = db.transactionShares().owedTo(memberName);
            if (amount > 0) {
                TransactionEntity settlement = new TransactionEntity("Settlement from " + memberName,
                        amount, "INCOME", "Settlement", System.currentTimeMillis(), "Household reimbursement");
                settlement.paymentMethod = "UPI";
                settlement.accountName = "UPI";
                db.transactions().insert(settlement);
                db.transactionShares().settleMember(memberName);
            }
        }));
    }

    public void exportTransactions(Consumer<List<TransactionEntity>> result) {
        io.execute(() -> {
            List<TransactionEntity> items = db.transactions().inRange(0, Long.MAX_VALUE);
            if (result != null) main.post(() -> result.accept(items));
        });
    }

    public void importTransactions(List<TransactionEntity> items, Consumer<Integer> result) {
        io.execute(() -> {
            int count = 0;
            db.runInTransaction(() -> {
                for (TransactionEntity item : items) { db.transactions().insert(item); }
            });
            count = items.size();
            final int inserted = count;
            if (result != null) main.post(() -> result.accept(inserted));
        });
    }

    public void createDefaults() {
        io.execute(() -> {
            String[] expense = {"Food", "Transportation", "Shopping", "Entertainment", "Healthcare", "Education", "Bills", "Rent", "Groceries", "Travel", "Personal", "Other"};
            String[] income = {"Salary", "Freelancing", "Business", "Investment", "Interest", "Other"};
            seedCategories(expense, "EXPENSE");
            seedCategories(income, "INCOME");
            if (db.householdMembers().active().isEmpty()) db.householdMembers().insert(new HouseholdMemberEntity("Me"));
        });
    }

    private void seedCategories(String[] names, String type) {
        List<CategoryEntity> existing = db.categories().byType(type);
        for (String name : names) {
            boolean found = false;
            for (CategoryEntity category : existing) if (name.equalsIgnoreCase(category.name)) { found = true; break; }
            if (!found) db.categories().insert(new CategoryEntity(name, type, "category", true));
        }
    }

    public void processDueRecurring() {
        io.execute(() -> {
            db.runInTransaction(() -> {
                long now = System.currentTimeMillis();
                for (RecurringRuleEntity rule : db.recurringRules().due(now)) {
                    int guard = 0;
                    while (rule.nextDateMillis <= now && guard++ < 24) {
                        TransactionEntity transaction = new TransactionEntity(rule.title, rule.amountPaise,
                                rule.type, rule.category, rule.nextDateMillis, rule.notes);
                        transaction.paymentMethod = rule.paymentMethod;
                        transaction.accountName = rule.accountName;
                        transaction.paidBy = rule.paidBy;
                        transaction.scheduled = true;
                        transaction.scheduleLabel = RecurringDates.label(rule);
                        db.transactions().insert(transaction);
                        rule.nextDateMillis = RecurringDates.nextDate(rule);
                    }
                    db.recurringRules().update(rule);
                }
                for (RecurringRuleEntity rule : db.recurringRules().active())
                    RecurringScheduleScheduler.schedule(app, rule.id, rule.nextDateMillis);
            });
        });
    }

}
