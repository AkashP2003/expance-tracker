package com.personal.expensetracker.data;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(entities = {TransactionEntity.class, CategoryEntity.class, BudgetEntity.class,
        RecurringRuleEntity.class, BillEntity.class, IncomePlanEntity.class,
        HouseholdMemberEntity.class, TransactionShareEntity.class, DebtEntity.class}, version = 5, exportSchema = true)
public abstract class AppDatabase extends RoomDatabase {
    public abstract TransactionDao transactions();
    public abstract CategoryDao categories();
    public abstract BudgetDao budgets();
    public abstract RecurringRuleDao recurringRules();
    public abstract BillDao bills();
    public abstract IncomePlanDao incomePlans();
    public abstract HouseholdMemberDao householdMembers();
    public abstract TransactionShareDao transactionShares();
    public abstract DebtDao debts();

    private static volatile AppDatabase INSTANCE;

    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN syncId TEXT NOT NULL DEFAULT ''");
            db.execSQL("UPDATE transactions SET syncId='legacy-' || id WHERE syncId=''");
            db.execSQL("ALTER TABLE transactions ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'Cash'");
            db.execSQL("ALTER TABLE transactions ADD COLUMN accountName TEXT NOT NULL DEFAULT 'Cash'");
            db.execSQL("ALTER TABLE transactions ADD COLUMN paidBy TEXT NOT NULL DEFAULT 'Me'");
            db.execSQL("ALTER TABLE transactions ADD COLUMN shared INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE transactions ADD COLUMN deletedAtMillis INTEGER");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_transactions_syncId ON transactions(syncId)");
            db.execSQL("CREATE TABLE IF NOT EXISTS recurring_rules (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, syncId TEXT, title TEXT, amountPaise INTEGER NOT NULL, type TEXT, category TEXT, paymentMethod TEXT, accountName TEXT, paidBy TEXT, notes TEXT, intervalDays INTEGER NOT NULL, nextDateMillis INTEGER NOT NULL, active INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE IF NOT EXISTS bills (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, syncId TEXT, title TEXT, amountPaise INTEGER NOT NULL, category TEXT, dueDateMillis INTEGER NOT NULL, repeatDays INTEGER NOT NULL, active INTEGER NOT NULL, notes TEXT)");
            db.execSQL("CREATE TABLE IF NOT EXISTS income_plans (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, syncId TEXT, label TEXT, expectedAmountPaise INTEGER NOT NULL, nextPayDateMillis INTEGER NOT NULL, cycleDays INTEGER NOT NULL, active INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE IF NOT EXISTS household_members (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, syncId TEXT, name TEXT, active INTEGER NOT NULL)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_household_members_name ON household_members(name)");
            db.execSQL("CREATE TABLE IF NOT EXISTS transaction_shares (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, transactionId INTEGER NOT NULL, memberName TEXT, owedPaise INTEGER NOT NULL, settled INTEGER NOT NULL)");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_shares_transactionId ON transaction_shares(transactionId)");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_shares_memberName ON transaction_shares(memberName)");
            db.execSQL("INSERT OR IGNORE INTO household_members(id, syncId, name, active) VALUES (1, 'local-me', 'Me', 1)");
        }
    };
    public static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS debts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT, debtorName TEXT, creditorName TEXT, amountPaise INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL, dueDateMillis INTEGER NOT NULL, settledAtMillis INTEGER, settled INTEGER NOT NULL)");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_debts_dueDateMillis ON debts(dueDateMillis)");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_debts_settled ON debts(settled)");
        }
    };
    public static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN sharedWith TEXT NOT NULL DEFAULT ''");
            db.execSQL("ALTER TABLE recurring_rules ADD COLUMN scheduleType TEXT NOT NULL DEFAULT 'INTERVAL'");
            db.execSQL("ALTER TABLE recurring_rules ADD COLUMN monthlyDay INTEGER NOT NULL DEFAULT 0");
        }
    };
    public static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE recurring_rules ADD COLUMN intervalMonths INTEGER NOT NULL DEFAULT 1");
            db.execSQL("ALTER TABLE transactions ADD COLUMN scheduled INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE transactions ADD COLUMN scheduleLabel TEXT NOT NULL DEFAULT ''");
        }
    };

    public static AppDatabase get(Context context) {
        if (INSTANCE == null) synchronized (AppDatabase.class) {
            if (INSTANCE == null) INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                    AppDatabase.class, "expense-tracker.db").addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build();
        }
        return INSTANCE;
    }
}
