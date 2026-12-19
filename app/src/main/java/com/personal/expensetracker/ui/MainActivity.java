package com.personal.expensetracker.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.CheckBox;
import android.text.Editable;
import android.text.TextWatcher;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.personal.expensetracker.R;
import com.personal.expensetracker.data.TransactionEntity;
import com.personal.expensetracker.data.DebtEntity;
import com.personal.expensetracker.data.TransactionShareEntity;
import com.personal.expensetracker.data.RecurringRuleEntity;
import com.personal.expensetracker.data.BillEntity;
import com.personal.expensetracker.data.IncomePlanEntity;
import com.personal.expensetracker.data.BudgetEntity;
import com.personal.expensetracker.data.HouseholdMemberEntity;
import com.personal.expensetracker.data.CategoryEntity;
import com.personal.expensetracker.notification.SpendingReminderScheduler;
import com.personal.expensetracker.notification.SpendingReminderReceiver;
import com.personal.expensetracker.notification.DebtReminderReceiver;
import com.personal.expensetracker.util.Money;
import com.personal.expensetracker.util.DebtLedgerMath;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.text.DateFormatSymbols;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.TreeSet;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.function.Consumer;

public class MainActivity extends AppCompatActivity {
    private ExpenseViewModel model;
    private final ArrayList<TransactionEntity> allRows = new ArrayList<>();
    private final ArrayList<TransactionEntity> homeRows = new ArrayList<>();
    private final ArrayList<TransactionEntity> filteredRows = new ArrayList<>();
    private final ArrayList<CategoryEntity> categoryRows = new ArrayList<>();
    private final ArrayList<HouseholdMemberEntity> memberRows = new ArrayList<>();
    private final ArrayList<BillEntity> billRows = new ArrayList<>();
    private final ArrayList<BudgetEntity> budgetRows = new ArrayList<>();
    private final LinkedHashSet<String> selectedSplitMembers = new LinkedHashSet<>();
    private Adapter homeAdapter;
    private Adapter historyAdapter;
    private DebtAdapter debtAdapter;
    private final ArrayList<DebtEntity> debtRows = new ArrayList<>();
    private TextView debtSummary;
    private Spinner monthFilter;
    private Spinner yearFilter;
    private Spinner insightsMonthFilter;
    private Spinner insightsYearFilter;
    private MaterialButton historyFromButton;
    private MaterialButton historyToButton;
    private MaterialButton insightsFromButton;
    private MaterialButton insightsToButton;
    private MaterialButton reminderButton;
    private TextView reminderStatus;
    private TextView cancelReminder;
    private TextView historyEmptyState;
    private TextView homeEmptyState;
    private TextView filterTotal;
    private TextView insightsTotal;
    private TextView insightsPeriod;
    private TextView insightsEmptyState;
    private TextView safeToSpend;
    private TextView safeToSpendHint;
    private TextView budgetStatus;
    private LinearLayout categoryBreakdown;
    private IncomePlanEntity incomePlan;
    private String historySearch = "";
    private long selectedTransactionDate = System.currentTimeMillis();
    private Long historyFromStart;
    private Long historyToExclusive;
    private Long insightsFromStart;
    private Long insightsToExclusive;
    private int pendingReminderHour;
    private int pendingReminderMinute;
    private static final int REQUEST_POST_NOTIFICATIONS = 8142;
    private static final int REQUEST_EXACT_ALARM = 8143;
    private static final int REQUEST_TEST_NOTIFICATIONS = 8144;
    private static final int REQUEST_EXPORT_CSV = 8150;
    private static final int REQUEST_IMPORT_CSV = 8151;
    private static final int REQUEST_DEBT_NOTIFICATIONS = 8152;
    private boolean filtersReady;
    private String[] years = {"All years"};

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        View root = findViewById(R.id.main_container);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(view.getPaddingLeft(), bars.top, view.getPaddingRight(), bars.bottom);
            return windowInsets;
        });
        model = new ViewModelProvider(this).get(ExpenseViewModel.class);

        RecyclerView homeList = findViewById(R.id.home_transaction_list);
        homeList.setLayoutManager(new LinearLayoutManager(this));
        homeAdapter = new Adapter(homeRows);
        homeList.setAdapter(homeAdapter);

        RecyclerView historyList = findViewById(R.id.history_transaction_list);
        historyList.setLayoutManager(new LinearLayoutManager(this));
        historyAdapter = new Adapter(filteredRows);
        historyList.setAdapter(historyAdapter);

        RecyclerView debtList = findViewById(R.id.debt_list);
        debtList.setLayoutManager(new LinearLayoutManager(this));
        debtAdapter = new DebtAdapter();
        debtList.setAdapter(debtAdapter);
        debtSummary = findViewById(R.id.debt_summary);
        findViewById(R.id.add_debt_button).setOnClickListener(v -> showAddDebtDialog());

        homeEmptyState = findViewById(R.id.home_empty_state);
        historyEmptyState = findViewById(R.id.history_empty_state);
        filterTotal = findViewById(R.id.filter_total);
        insightsTotal = findViewById(R.id.insights_total);
        insightsPeriod = findViewById(R.id.insights_period);
        insightsEmptyState = findViewById(R.id.insights_empty_state);
        safeToSpend = findViewById(R.id.safe_to_spend);
        safeToSpendHint = findViewById(R.id.safe_to_spend_hint);
        budgetStatus = findViewById(R.id.budget_status);
        categoryBreakdown = findViewById(R.id.category_breakdown);
        monthFilter = findViewById(R.id.month_filter);
        yearFilter = findViewById(R.id.year_filter);
        insightsMonthFilter = findViewById(R.id.insights_month_filter);
        insightsYearFilter = findViewById(R.id.insights_year_filter);
        historyFromButton = findViewById(R.id.history_from_button);
        historyToButton = findViewById(R.id.history_to_button);
        insightsFromButton = findViewById(R.id.insights_from_button);
        insightsToButton = findViewById(R.id.insights_to_button);
        reminderButton = findViewById(R.id.reminder_button);
        reminderStatus = findViewById(R.id.reminder_status);
        cancelReminder = findViewById(R.id.cancel_reminder);

        ((TextView) findViewById(R.id.month_label)).setText(
                new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(new Date()));
        findViewById(R.id.add_button).setOnClickListener(view -> showAdd());
        findViewById(R.id.clear_filters).setOnClickListener(view -> clearFilters());
        findViewById(R.id.history_filter_toggle).setOnClickListener(view -> toggleFilters(R.id.history_filter_content, R.id.history_filter_toggle));
        findViewById(R.id.insights_filter_toggle).setOnClickListener(view -> toggleFilters(R.id.insights_filter_content, R.id.insights_filter_toggle));
        historyFromButton.setOnClickListener(view -> showDatePicker(false, true));
        historyToButton.setOnClickListener(view -> showDatePicker(false, false));
        insightsFromButton.setOnClickListener(view -> showDatePicker(true, true));
        insightsToButton.setOnClickListener(view -> showDatePicker(true, false));
        findViewById(R.id.clear_insights_filters).setOnClickListener(view -> clearInsightsFilters());
        findViewById(R.id.manage_income).setOnClickListener(view -> showIncomePlanDialog());
        findViewById(R.id.manage_bills).setOnClickListener(view -> showBillsDialog());
        findViewById(R.id.manage_budgets).setOnClickListener(view -> showBudgetsDialog());
        findViewById(R.id.manage_household).setOnClickListener(view -> showHouseholdDialog());
        findViewById(R.id.manage_categories).setOnClickListener(view -> showCategoriesDialog());
        findViewById(R.id.manage_recurring).setOnClickListener(view -> showRecurringDialog());
        findViewById(R.id.export_csv).setOnClickListener(view -> chooseCsvExport());
        findViewById(R.id.import_csv).setOnClickListener(view -> chooseCsvImport());
        TextInputEditText historySearchInput = findViewById(R.id.history_search);
        historySearchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                historySearch = s == null ? "" : s.toString().trim().toLowerCase(Locale.ROOT);
                applyHistoryFilters();
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        reminderButton.setOnClickListener(view -> {
            if (SpendingReminderScheduler.isPending(this)) {
                pendingReminderHour = SpendingReminderScheduler.getHour(this);
                pendingReminderMinute = SpendingReminderScheduler.getMinute(this);
                if (!notificationsAllowed() && Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                        Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this,
                            new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_POST_NOTIFICATIONS);
                } else if (!notificationsAllowed()) openNotificationSettingsIfDisabled();
                else requestExactAlarmAccess();
            } else showReminderTimePicker();
        });
        reminderStatus.setOnClickListener(view -> openNotificationSettingsIfDisabled());
        findViewById(R.id.test_notification).setOnClickListener(view -> sendTestNotification());
        cancelReminder.setOnClickListener(view -> {
            SpendingReminderScheduler.cancel(this);
            updateReminderUi();
            Toast.makeText(this, "Daily reminder turned off", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.see_history).setOnClickListener(view ->
                ((BottomNavigationView) findViewById(R.id.bottom_navigation)).setSelectedItemId(R.id.nav_history));

        setupFilters();
        BottomNavigationView navigation = findViewById(R.id.bottom_navigation);
        navigation.setOnItemSelectedListener(item -> {
            showPage(item.getItemId());
            return true;
        });

        model.transactions().observe(this, items -> {
            allRows.clear();
            if (items != null) allRows.addAll(items);
            refreshYearOptions();
            renderHome();
            applyHistoryFilters();
            applyInsightsFilters();
            updateSafeToSpend();
        });
        model.debts().observe(this, items -> {
            debtRows.clear(); if(items!=null)debtRows.addAll(items);
            if(debtAdapter!=null)debtAdapter.notifyDataSetChanged();
            renderDebtSummary();
        });
        model.categories().observe(this, items -> {
            categoryRows.clear(); if (items != null) categoryRows.addAll(items);
        });
        model.members().observe(this, items -> {
            memberRows.clear(); if (items != null) memberRows.addAll(items);
        });
        model.observeBills().observe(this, items -> {
            billRows.clear(); if (items != null) billRows.addAll(items);
            updateSafeToSpend();
        });
        model.observeBudgets().observe(this, items -> {
            budgetRows.clear(); if (items != null) budgetRows.addAll(items);
            renderBudgetStatus();
        });
        model.observeIncomePlan().observe(this, plan -> { incomePlan = plan; updateSafeToSpend(); });
        updateReminderUi();
        if (SpendingReminderScheduler.isEnabled(this) && notificationsAllowed()) {
            SpendingReminderScheduler.restore(this);
        }
        handleSharedIntent(getIntent());
    }

    private void setupFilters() {
        String[] months = new String[13];
        months[0] = "All months";
        String[] monthNames = new DateFormatSymbols(Locale.getDefault()).getShortMonths();
        for (int i = 0; i < 12; i++) months[i + 1] = monthNames[i];
        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!filtersReady) return;
                if (parent == monthFilter || parent == yearFilter) {
                    if (position > 0) clearHistoryRange();
                    applyHistoryFilters();
                } else {
                    if (position > 0) clearInsightsRange();
                    applyInsightsFilters();
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        };
        setMonthAdapter(monthFilter, months);
        setMonthAdapter(insightsMonthFilter, months);
        setYearAdapter(yearFilter);
        setYearAdapter(insightsYearFilter);
        monthFilter.setOnItemSelectedListener(listener);
        yearFilter.setOnItemSelectedListener(listener);
        insightsMonthFilter.setOnItemSelectedListener(listener);
        insightsYearFilter.setOnItemSelectedListener(listener);
        Calendar now = Calendar.getInstance();
        insightsMonthFilter.setSelection(now.get(Calendar.MONTH) + 1);
        selectYear(insightsYearFilter, now.get(Calendar.YEAR));
        filtersReady = true;
    }

    private void setMonthAdapter(Spinner spinner, String[] months) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, months);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void refreshYearOptions() {
        int previousHistoryYear = selectedYear(yearFilter);
        int previousInsightsYear = selectedYear(insightsYearFilter);
        TreeSet<Integer> values = new TreeSet<>(Collections.reverseOrder());
        values.add(Calendar.getInstance().get(Calendar.YEAR));
        for (TransactionEntity row : allRows) {
            Calendar date = Calendar.getInstance();
            date.setTimeInMillis(row.dateMillis);
            values.add(date.get(Calendar.YEAR));
        }
        ArrayList<String> options = new ArrayList<>();
        options.add("All years");
        for (Integer value : values) options.add(String.valueOf(value));
        years = options.toArray(new String[0]);
        setYearAdapter(yearFilter);
        setYearAdapter(insightsYearFilter);
        selectYear(yearFilter, previousHistoryYear);
        selectYear(insightsYearFilter, previousInsightsYear);
    }

    private void setYearAdapter(Spinner spinner) {
        if (spinner == null) return;
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, years);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private int selectedYear(Spinner spinner) {
        if (spinner == null || spinner.getSelectedItemPosition() <= 0) return 0;
        try { return Integer.parseInt(String.valueOf(spinner.getSelectedItem())); }
        catch (NumberFormatException ignored) { return 0; }
    }

    private void selectYear(Spinner spinner, int year) {
        if (spinner == null || year == 0) return;
        for (int i = 1; i < years.length; i++) {
            if (Integer.parseInt(years[i]) == year) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private void showDatePicker(boolean insights, boolean from) {
        Long selected = insights ? (from ? insightsFromStart : insightsToExclusive)
                : (from ? historyFromStart : historyToExclusive);
        Calendar initial = Calendar.getInstance();
        if (selected != null) {
            initial.setTimeInMillis(selected);
            if (!from) initial.add(Calendar.DAY_OF_YEAR, -1);
        }
        DatePickerDialog picker = new DatePickerDialog(this, (view, year, month, day) -> {
            Calendar chosen = Calendar.getInstance();
            chosen.clear();
            chosen.set(year, month, day);
            long dayStart = chosen.getTimeInMillis();
            if (insights) {
                if (!from && insightsFromStart != null && dayStart < insightsFromStart) {
                    Toast.makeText(this, "End date must be on or after the start date", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (from) {
                    insightsFromStart = dayStart;
                    if (insightsToExclusive != null && insightsToExclusive <= dayStart) insightsToExclusive = null;
                } else { chosen.add(Calendar.DAY_OF_YEAR, 1); insightsToExclusive = chosen.getTimeInMillis(); }
                insightsMonthFilter.setSelection(0);
                insightsYearFilter.setSelection(0);
                updateRangeButton(insightsFromButton, insightsFromStart, false);
                updateRangeButton(insightsToButton, insightsToExclusive, true);
                applyInsightsFilters();
            } else {
                if (!from && historyFromStart != null && dayStart < historyFromStart) {
                    Toast.makeText(this, "End date must be on or after the start date", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (from) {
                    historyFromStart = dayStart;
                    if (historyToExclusive != null && historyToExclusive <= dayStart) historyToExclusive = null;
                } else { chosen.add(Calendar.DAY_OF_YEAR, 1); historyToExclusive = chosen.getTimeInMillis(); }
                monthFilter.setSelection(0);
                yearFilter.setSelection(0);
                updateRangeButton(historyFromButton, historyFromStart, false);
                updateRangeButton(historyToButton, historyToExclusive, true);
                applyHistoryFilters();
            }
        }, initial.get(Calendar.YEAR), initial.get(Calendar.MONTH), initial.get(Calendar.DAY_OF_MONTH));
        picker.show();
    }

    private void updateRangeButton(MaterialButton button, Long millis, boolean exclusiveEnd) {
        if (millis == null) {
            button.setText(exclusiveEnd ? "To date" : "From date");
            return;
        }
        Calendar shown = Calendar.getInstance();
        shown.setTimeInMillis(millis);
        if (exclusiveEnd) shown.add(Calendar.DAY_OF_YEAR, -1);
        button.setText(new SimpleDateFormat("d MMM yy", Locale.getDefault()).format(shown.getTime()));
    }

    private void clearFilters() {
        clearHistoryRange();
        monthFilter.setSelection(0);
        yearFilter.setSelection(0);
        TextInputEditText query=findViewById(R.id.history_search);
        if(query!=null)query.setText("");
        historySearch="";
        applyHistoryFilters();
    }

    private void clearHistoryRange() {
        historyFromStart = null;
        historyToExclusive = null;
        if (historyFromButton != null) updateRangeButton(historyFromButton, null, false);
        if (historyToButton != null) updateRangeButton(historyToButton, null, true);
    }

    private void clearInsightsRange() {
        insightsFromStart = null;
        insightsToExclusive = null;
        if (insightsFromButton != null) updateRangeButton(insightsFromButton, null, false);
        if (insightsToButton != null) updateRangeButton(insightsToButton, null, true);
    }

    private void clearInsightsFilters() {
        clearInsightsRange();
        Calendar now = Calendar.getInstance();
        insightsMonthFilter.setSelection(now.get(Calendar.MONTH) + 1);
        selectYear(insightsYearFilter, now.get(Calendar.YEAR));
        applyInsightsFilters();
    }

    private void applyHistoryFilters() {
        if (!filtersReady) return;
        int selectedMonth = monthFilter.getSelectedItemPosition() - 1;
        int selectedYear = selectedYear(yearFilter);
        filteredRows.clear();
        long expenseTotal = 0;
        for (TransactionEntity row : allRows) {
            Calendar date = Calendar.getInstance();
            date.setTimeInMillis(row.dateMillis);
            boolean hasRange = historyFromStart != null || historyToExclusive != null;
            boolean matchesRange = (!hasRange || ((historyFromStart == null || row.dateMillis >= historyFromStart)
                    && (historyToExclusive == null || row.dateMillis < historyToExclusive)));
            boolean matchesPeriod = (selectedMonth < 0 || date.get(Calendar.MONTH) == selectedMonth)
                    && (selectedYear == 0 || date.get(Calendar.YEAR) == selectedYear);
            boolean matches = hasRange ? matchesRange : matchesPeriod;
            if (matches && !historySearch.isEmpty()) {
                String haystack = ((row.title == null ? "" : row.title) + " "
                        + (row.category == null ? "" : row.category) + " "
                        + (row.notes == null ? "" : row.notes)).toLowerCase(Locale.ROOT);
                matches = haystack.contains(historySearch);
            }
            if (matches) {
                filteredRows.add(row);
                if ("EXPENSE".equals(row.type)) expenseTotal += row.amountPaise;
            }
        }
        historyAdapter.notifyDataSetChanged();
        historyEmptyState.setVisibility(filteredRows.isEmpty() ? View.VISIBLE : View.GONE);
        filterTotal.setText("Expenses in selection   " + money(expenseTotal));
    }

    private void applyInsightsFilters() {
        if (!filtersReady) return;
        int selectedMonth = insightsMonthFilter.getSelectedItemPosition() - 1;
        int selectedYear = selectedYear(insightsYearFilter);
        boolean hasRange = insightsFromStart != null || insightsToExclusive != null;
        ArrayList<TransactionEntity> insightsRows = new ArrayList<>();
        long expenseTotal = 0;
        for (TransactionEntity row : allRows) {
            Calendar date = Calendar.getInstance();
            date.setTimeInMillis(row.dateMillis);
            boolean matches;
            if (hasRange) {
                matches = (insightsFromStart == null || row.dateMillis >= insightsFromStart)
                        && (insightsToExclusive == null || row.dateMillis < insightsToExclusive);
            } else {
                matches = (selectedMonth < 0 || date.get(Calendar.MONTH) == selectedMonth)
                        && (selectedYear == 0 || date.get(Calendar.YEAR) == selectedYear);
            }
            if (matches) {
                insightsRows.add(row);
                if ("EXPENSE".equals(row.type)) expenseTotal += row.amountPaise;
            }
        }
        String period = insightsPeriodLabel(hasRange, selectedMonth, selectedYear);
        renderInsights(expenseTotal, insightsRows, period);
    }

    private void renderHome() {
        homeRows.clear();
        long income = 0;
        long expenses = 0;
        for (int i = 0; i < allRows.size(); i++) {
            TransactionEntity transaction = allRows.get(i);
            if (i < 5) homeRows.add(transaction);
            if ("INCOME".equals(transaction.type)) income += transaction.amountPaise;
            else expenses += transaction.amountPaise;
        }
        homeAdapter.notifyDataSetChanged();
        homeEmptyState.setVisibility(allRows.isEmpty() ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.income)).setText(money(income));
        ((TextView) findViewById(R.id.expenses)).setText(money(expenses));
        ((TextView) findViewById(R.id.balance)).setText(money(income - expenses));
    }

    private void updateSafeToSpend() {
        if (safeToSpend == null) return;
        if (incomePlan == null || incomePlan.expectedAmountPaise <= 0) {
            safeToSpend.setText("Set your next pay date");
            safeToSpendHint.setText("Add your pay schedule and upcoming bills in Insights.");
            return;
        }
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0); today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0); today.set(Calendar.MILLISECOND, 0);
        Calendar payday = Calendar.getInstance();
        payday.setTimeInMillis(incomePlan.nextPayDateMillis);
        payday.set(Calendar.HOUR_OF_DAY, 0); payday.set(Calendar.MINUTE, 0);
        payday.set(Calendar.SECOND, 0); payday.set(Calendar.MILLISECOND, 0);
        int cycleDays = Math.max(1, incomePlan.cycleDays);
        while (payday.before(today)) payday.add(Calendar.DAY_OF_YEAR, cycleDays);
        long cycleStart = payday.getTimeInMillis() - cycleDays * 24L * 60L * 60L * 1000L;
        long spent = 0;
        for (TransactionEntity row : allRows) {
            if ("EXPENSE".equals(row.type) && row.dateMillis >= cycleStart && row.dateMillis < today.getTimeInMillis()) spent += row.amountPaise;
        }
        long upcomingBills = 0;
        for (BillEntity bill : billRows) {
            if (bill.active && bill.dueDateMillis >= today.getTimeInMillis() && bill.dueDateMillis < payday.getTimeInMillis()) upcomingBills += bill.amountPaise;
        }
        long remaining = Math.max(0, incomePlan.expectedAmountPaise - spent - upcomingBills);
        long days = Math.max(1, (payday.getTimeInMillis() - today.getTimeInMillis() + 86_399_999L) / 86_400_000L);
        safeToSpend.setText(money(remaining));
        String paydayText = new SimpleDateFormat("d MMM", Locale.getDefault()).format(payday.getTime());
        safeToSpendHint.setText(money(remaining / days) + " per day until " + paydayText
                + " · based only on entries and bills in this app");
    }

    private void renderBudgetStatus() {
        if (budgetStatus == null) return;
        Calendar now = Calendar.getInstance();
        ArrayList<String> summaries = new ArrayList<>();
        for (BudgetEntity budget : budgetRows) {
            if (budget.year != now.get(Calendar.YEAR) || budget.month != now.get(Calendar.MONTH) + 1) continue;
            Calendar first = Calendar.getInstance();
            first.set(now.get(Calendar.YEAR), now.get(Calendar.MONTH), 1, 0, 0, 0);
            first.set(Calendar.MILLISECOND, 0);
            Calendar next = (Calendar) first.clone(); next.add(Calendar.MONTH, 1);
            long spent = 0;
            for (TransactionEntity row : allRows) {
                if ("EXPENSE".equals(row.type) && budget.category.equals(row.category)
                        && row.dateMillis >= first.getTimeInMillis() && row.dateMillis < next.getTimeInMillis()) spent += row.amountPaise;
            }
            int percent = budget.amountPaise <= 0 ? 0 : (int) Math.min(100, spent * 100 / budget.amountPaise);
            summaries.add(budget.category + ": " + money(spent) + " / " + money(budget.amountPaise) + " (" + percent + "%)");
        }
        budgetStatus.setText(summaries.isEmpty() ? "No budgets set for this month." : "This month's budgets\n" + android.text.TextUtils.join("\n", summaries));
    }

    private String insightsPeriodLabel(boolean hasRange, int selectedMonth, int selectedYear) {
        if (hasRange) {
            String from = insightsFromStart == null ? null : new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(new Date(insightsFromStart));
            String to = null;
            if (insightsToExclusive != null) {
                Calendar end = Calendar.getInstance();
                end.setTimeInMillis(insightsToExclusive);
                end.add(Calendar.DAY_OF_YEAR, -1);
                to = new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(end.getTime());
            }
            if (from == null) return "Through " + to;
            if (to == null) return "From " + from + " onward";
            return "From " + from + " to " + to;
        }
        if (selectedMonth < 0 && selectedYear == 0) return "Across all transactions";
        StringBuilder label = new StringBuilder();
        if (selectedMonth >= 0) {
            String month = new DateFormatSymbols(Locale.getDefault()).getMonths()[selectedMonth];
            label.append(month);
        }
        if (selectedYear != 0) {
            if (label.length() > 0) label.append(' ');
            label.append(selectedYear);
        }
        return "For " + label;
    }

    private void renderInsights(long expenseTotal, List<TransactionEntity> rows, String period) {
        insightsTotal.setText(money(expenseTotal));
        insightsPeriod.setText(period);

        Map<String, Long> totalsByCategory = new LinkedHashMap<>();
        for (TransactionEntity row : rows) {
            if ("EXPENSE".equals(row.type)) {
                String category = row.category == null ? "Other" : row.category;
                Long old = totalsByCategory.get(category);
                totalsByCategory.put(category, (old == null ? 0 : old) + row.amountPaise);
            }
        }
        ArrayList<Map.Entry<String, Long>> sorted = new ArrayList<>(totalsByCategory.entrySet());
        sorted.sort((left, right) -> Long.compare(right.getValue(), left.getValue()));
        categoryBreakdown.removeAllViews();
        insightsEmptyState.setVisibility(sorted.isEmpty() ? View.VISIBLE : View.GONE);
        for (Map.Entry<String, Long> entry : sorted) {
            View row = getLayoutInflater().inflate(R.layout.item_category_breakdown, categoryBreakdown, false);
            ((TextView) row.findViewById(R.id.category_name)).setText(entry.getKey());
            ((TextView) row.findViewById(R.id.category_amount)).setText(money(entry.getValue()));
            ProgressBar bar = row.findViewById(R.id.category_progress);
            int progress = expenseTotal == 0 ? 0 : (int) Math.min(100, entry.getValue() * 100 / expenseTotal);
            bar.setProgress(progress);
            categoryBreakdown.addView(row);
        }
    }

    private void showPage(int id) {
        findViewById(R.id.home_page).setVisibility(id == R.id.nav_home ? View.VISIBLE : View.GONE);
        findViewById(R.id.history_page).setVisibility(id == R.id.nav_history ? View.VISIBLE : View.GONE);
        findViewById(R.id.insights_page).setVisibility(id == R.id.nav_insights ? View.VISIBLE : View.GONE);
        findViewById(R.id.people_page).setVisibility(id == R.id.nav_people ? View.VISIBLE : View.GONE);
        findViewById(R.id.settings_page).setVisibility(id == R.id.nav_settings ? View.VISIBLE : View.GONE);
    }

    private void toggleFilters(int contentId,int buttonId){View content=findViewById(contentId);boolean show=content.getVisibility()!=View.VISIBLE;content.setVisibility(show?View.VISIBLE:View.GONE);((MaterialButton)findViewById(buttonId)).setText(show?"Hide filters":"Show filters");}

    private void showReminderTimePicker() {
        new TimePickerDialog(this, (picker, hourOfDay, minute) -> {
            pendingReminderHour = hourOfDay;
            pendingReminderMinute = minute;
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                SpendingReminderScheduler.rememberPendingTime(this, hourOfDay, minute);
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_POST_NOTIFICATIONS);
            } else if (!notificationsAllowed()) {
                SpendingReminderScheduler.rememberPendingTime(this, hourOfDay, minute);
                updateReminderUi();
                openNotificationSettingsIfDisabled();
            } else {
                requestExactAlarmAccess();
            }
        }, SpendingReminderScheduler.getHour(this), SpendingReminderScheduler.getMinute(this), false).show();
    }

    private void requestExactAlarmAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && !SpendingReminderScheduler.canSchedulePrecisely(this)) {
            SpendingReminderScheduler.rememberPendingTime(this, pendingReminderHour, pendingReminderMinute);
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Allow precise reminders")
                    .setMessage("Android needs Alarms & reminders access to deliver this notification close to the time you choose.")
                    .setNegativeButton("Not now", (dialog, which) -> updateReminderUi())
                    .setNeutralButton("Use flexible time", (dialog, which) -> saveReminderSchedule())
                    .setPositiveButton("Open settings", (dialog, which) -> {
                        Intent settings = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:" + getPackageName()));
                        startActivityForResult(settings, REQUEST_EXACT_ALARM);
                    })
                    .show();
            updateReminderUi();
            return;
        }
        saveReminderSchedule();
    }

    private void saveReminderSchedule() {
        SpendingReminderScheduler.schedule(this, pendingReminderHour, pendingReminderMinute);
        updateReminderUi();
        Toast.makeText(this, "Daily spending reminder scheduled", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_TEST_NOTIFICATIONS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                SpendingReminderReceiver.showTestNotification(this);
                Toast.makeText(this, "Test notification sent", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Allow notifications to see the test alert", Toast.LENGTH_LONG).show();
            }
            return;
        }
        if(requestCode==REQUEST_DEBT_NOTIFICATIONS){if(grantResults.length>0&&grantResults[0]==PackageManager.PERMISSION_GRANTED)Toast.makeText(this,"Payment reminders are enabled",Toast.LENGTH_SHORT).show();else Toast.makeText(this,"Allow notifications to receive payment reminders",Toast.LENGTH_LONG).show();return;}
        if (requestCode != REQUEST_POST_NOTIFICATIONS) return;
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            requestExactAlarmAccess();
        } else {
            SpendingReminderScheduler.cancel(this);
            updateReminderUi();
            Toast.makeText(this, "Allow notifications to receive the daily reminder", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_EXACT_ALARM) {
            if (SpendingReminderScheduler.canSchedulePrecisely(this)
                    && SpendingReminderScheduler.isPending(this)) {
                pendingReminderHour = SpendingReminderScheduler.getHour(this);
                pendingReminderMinute = SpendingReminderScheduler.getMinute(this);
                saveReminderSchedule();
            } else {
                updateReminderUi();
                Toast.makeText(this, "Reminder setup is waiting for Alarms & reminders access", Toast.LENGTH_LONG).show();
            }
            return;
        }
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQUEST_EXPORT_CSV) {
            model.exportTransactions(items -> {
                try (Writer writer = new OutputStreamWriter(getContentResolver().openOutputStream(uri), java.nio.charset.StandardCharsets.UTF_8)) {
                    writer.write("title,amount,type,category,date,payment_method,account,paid_by,notes\n");
                    for (TransactionEntity t : items) writer.write(csv(t.title)+","+(t.amountPaise/100.0)+","+csv(t.type)+","+csv(t.category)+","+t.dateMillis+","+csv(t.paymentMethod)+","+csv(t.accountName)+","+csv(t.paidBy)+","+csv(t.notes)+"\n");
                    Toast.makeText(this, "Exported " + items.size() + " transactions", Toast.LENGTH_LONG).show();
                } catch (Exception e) { Toast.makeText(this, "Could not write CSV: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
            });
        } else if (requestCode == REQUEST_IMPORT_CSV) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(getContentResolver().openInputStream(uri), java.nio.charset.StandardCharsets.UTF_8))) {
                String line; boolean header = true; ArrayList<TransactionEntity> imported = new ArrayList<>();
                while ((line = reader.readLine()) != null) {
                    if (header) { header = false; continue; }
                    List<String> cells = parseCsv(line); if (cells.size() < 9) continue;
                    try {
                        TransactionEntity t = new TransactionEntity(cells.get(0), Money.toPaise(cells.get(1)), cells.get(2), cells.get(3), Long.parseLong(cells.get(4)), cells.get(8));
                        t.paymentMethod=cells.get(5); t.accountName=cells.get(6); t.paidBy=cells.get(7); imported.add(t);
                    } catch (Exception ignored) { }
                }
                model.importTransactions(imported, count -> Toast.makeText(this, "Imported " + count + " transactions", Toast.LENGTH_LONG).show());
            } catch (Exception e) { Toast.makeText(this, "Could not read CSV: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
        }
    }

    private String csv(String value) { String s = value == null ? "" : value; return "\"" + s.replace("\"", "\"\"") + "\""; }
    private List<String> parseCsv(String line) {
        ArrayList<String> out=new ArrayList<>(); StringBuilder cell=new StringBuilder(); boolean quoted=false;
        for(int i=0;i<line.length();i++){ char c=line.charAt(i); if(c=='"'){ if(quoted && i+1<line.length() && line.charAt(i+1)=='"'){cell.append('"');i++;}else quoted=!quoted; } else if(c==','&&!quoted){out.add(cell.toString());cell.setLength(0);}else cell.append(c); }
        out.add(cell.toString()); return out;
    }

    private void chooseCsvExport() { Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("text/csv"); i.putExtra(Intent.EXTRA_TITLE,"expance-tracker.csv"); startActivityForResult(i,REQUEST_EXPORT_CSV); }
    private void chooseCsvImport() { Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("text/*"); startActivityForResult(i,REQUEST_IMPORT_CSV); }

    private void handleSharedIntent(Intent intent) {
        if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) return;
        String sharedText=intent.getStringExtra(Intent.EXTRA_TEXT);
        if (sharedText != null) { showAdd(sharedText.trim(), extractAmount(sharedText)); return; }
        Uri image=intent.getParcelableExtra(Intent.EXTRA_STREAM);
        if(image==null || !"image".equals(getContentResolver().getType(image)==null?"":getContentResolver().getType(image).split("/")[0])) return;
        try {
            InputImage input=InputImage.fromFilePath(this,image);
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(input)
                    .addOnSuccessListener(result -> showAdd(result.getText(), extractAmount(result.getText())))
                    .addOnFailureListener(e -> Toast.makeText(this,"Receipt text is not ready. The first scan may need internet and Google Play services to download the text model. Try again or enter details manually.",Toast.LENGTH_LONG).show());
        } catch(Exception e) { Toast.makeText(this,"Could not open shared image",Toast.LENGTH_LONG).show(); }
    }
    private String extractAmount(String text) {
        if(text==null)return "";
        Matcher m=Pattern.compile("(?i)(?:₹|INR\\s*|Rs\\.?\\s*)?([0-9][0-9,]*(?:\\.[0-9]{1,2})?)").matcher(text);
        String found=""; while(m.find()) found=m.group(1).replace(",",""); return found;
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateReminderUi();
    }

    private void updateReminderUi() {
        if (reminderButton == null) return;
        boolean enabled = SpendingReminderScheduler.isEnabled(this);
        boolean pending = SpendingReminderScheduler.isPending(this);
        if (pending) {
            reminderStatus.setText("Finish setup by allowing notifications and Alarms & reminders access.");
            reminderButton.setText("Continue setup");
            cancelReminder.setVisibility(View.VISIBLE);
            return;
        }
        if (enabled) {
            Calendar time = Calendar.getInstance();
            time.set(Calendar.HOUR_OF_DAY, SpendingReminderScheduler.getHour(this));
            time.set(Calendar.MINUTE, SpendingReminderScheduler.getMinute(this));
            String timing = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    && !SpendingReminderScheduler.canSchedulePrecisely(this)
                    ? " (Android may delay it)" : "";
            if (!notificationsAllowed()) {
                reminderStatus.setText("Notifications are off. Tap here to enable them in Settings.");
            } else {
                reminderStatus.setText("Daily expense summary around "
                        + new SimpleDateFormat("h:mm a", Locale.getDefault()).format(time.getTime()) + timing + ".");
            }
            reminderButton.setText("Change time");
            cancelReminder.setVisibility(View.VISIBLE);
        } else {
            reminderStatus.setText("Get a notification with today's expense total.");
            reminderButton.setText("Schedule reminder");
            cancelReminder.setVisibility(View.GONE);
        }
    }

    private boolean notificationsAllowed() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false;
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.NotificationManager manager = getSystemService(android.app.NotificationManager.class);
            android.app.NotificationChannel channel = manager == null ? null : manager.getNotificationChannel("daily_spending");
            return channel == null || channel.getImportance() != android.app.NotificationManager.IMPORTANCE_NONE;
        }
        return true;
    }

    private void openNotificationSettingsIfDisabled() {
        if (notificationsAllowed()) return;
        Intent settings = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        startActivity(settings);
    }

    private void sendTestNotification() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_TEST_NOTIFICATIONS);
        } else if (!notificationsAllowed()) {
            openNotificationSettingsIfDisabled();
        } else {
            SpendingReminderReceiver.showTestNotification(this);
            Toast.makeText(this, "Test notification sent", Toast.LENGTH_SHORT).show();
        }
    }

    private String money(long paise) {
        return NumberFormat.getCurrencyInstance(new Locale("en", "IN")).format(paise / 100.0);
    }

    private void showAdd() { showAdd("", "", null); }

    private void showAdd(String prefillTitle, String prefillAmount) { showAdd(prefillTitle, prefillAmount, null); }

    private void showAdd(String prefillTitle, String prefillAmount, TransactionEntity existing) {
        View form = getLayoutInflater().inflate(R.layout.dialog_transaction, null);
        TextInputLayout amountLayout = form.findViewById(R.id.amount_layout);
        TextInputEditText titleInput = form.findViewById(R.id.title_input);
        TextInputEditText amountInput = form.findViewById(R.id.amount_input);
        TextInputEditText notesInput = form.findViewById(R.id.notes_input);
        Spinner type = form.findViewById(R.id.type_input);
        Spinner category = form.findViewById(R.id.category_input);
        Spinner payment = form.findViewById(R.id.payment_method_input);
        Spinner paidBy = form.findViewById(R.id.paid_by_input);
        CheckBox shared = form.findViewById(R.id.shared_input);
        CheckBox recurring = form.findViewById(R.id.recurring_input);
        Spinner interval = form.findViewById(R.id.recurring_interval_input);
        LinearLayout customSchedulePanel = form.findViewById(R.id.custom_schedule_panel);
        TextInputEditText customScheduleValue = form.findViewById(R.id.custom_schedule_value);
        Spinner customScheduleUnit = form.findViewById(R.id.custom_schedule_unit);
        MaterialButton dateButton = form.findViewById(R.id.transaction_date_button);
        TextInputEditText accountInput = form.findViewById(R.id.account_input);
        MaterialButton splitButton = form.findViewById(R.id.select_split_button);
        long[] date = {existing == null ? selectedTransactionDate : existing.dateMillis};
        selectedSplitMembers.clear();
        if (prefillTitle != null && !prefillTitle.isEmpty()) titleInput.setText(prefillTitle.length() > 70 ? prefillTitle.substring(0,70) : prefillTitle);
        if (prefillAmount != null && !prefillAmount.isEmpty()) amountInput.setText(prefillAmount);
        dateButton.setText("Date: " + new SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(new Date(date[0])));
        dateButton.setOnClickListener(v -> { Calendar c=Calendar.getInstance(); c.setTimeInMillis(date[0]); new DatePickerDialog(this,(picker,y,m,d)->{Calendar x=Calendar.getInstance();x.set(y,m,d,12,0,0);date[0]=x.getTimeInMillis();dateButton.setText("Date: "+new SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(x.getTime()));},c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show(); });
        String[] paymentOptions={"Cash","UPI","Debit Card","Credit Card","Bank Transfer","Wallet","Other"};
        payment.setAdapter(spinnerAdapter(paymentOptions));
        ArrayList<String> members=new ArrayList<>(); for(HouseholdMemberEntity m:memberRows)members.add(m.name); if(members.isEmpty())members.add("Me");
        paidBy.setAdapter(spinnerAdapter(members.toArray(new String[0])));
        String[] recurrenceOptions={"Daily","Weekly","Every 2 weeks","Monthly on this date","Monthly on the 1st","Monthly on the last day","Every 3 months","Yearly","Custom interval…"};
        interval.setAdapter(spinnerAdapter(recurrenceOptions));
        customScheduleUnit.setAdapter(spinnerAdapter(new String[]{"Days","Weeks","Months"}));
        interval.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){@Override public void onItemSelected(AdapterView<?> p,View v,int pos,long id){customSchedulePanel.setVisibility(recurring.isChecked()&&pos==8?View.VISIBLE:View.GONE);}@Override public void onNothingSelected(AdapterView<?> p){}});
        recurring.setOnCheckedChangeListener((button,checked)->{interval.setVisibility(checked?View.VISIBLE:View.GONE);customSchedulePanel.setVisibility(checked&&interval.getSelectedItemPosition()==8?View.VISIBLE:View.GONE);});
        shared.setOnCheckedChangeListener((button,checked)->splitButton.setVisibility(checked?View.VISIBLE:View.GONE));
        splitButton.setOnClickListener(v -> {
            ArrayList<String> choices=new ArrayList<>(); for(String member:members)if(!member.equals(String.valueOf(paidBy.getSelectedItem())))choices.add(member);
            if(choices.isEmpty()){Toast.makeText(this,"Add people in Settings first",Toast.LENGTH_SHORT).show();return;}
            String[] names=choices.toArray(new String[0]); boolean[] checked=new boolean[names.length];
            for(int i=0;i<names.length;i++)checked[i]=selectedSplitMembers.contains(names[i]);
            new MaterialAlertDialogBuilder(this).setTitle("Who shares this expense?").setMultiChoiceItems(names,checked,(d,which,on)->{if(on)selectedSplitMembers.add(names[which]);else selectedSplitMembers.remove(names[which]);})
                    .setPositiveButton("Done",(d,w)->splitButton.setText(selectedSplitMembers.isEmpty()?"Choose who shares this cost":"Shared with "+android.text.TextUtils.join(", ",selectedSplitMembers))).setNegativeButton("Cancel",null).show();
        });

        String[] types = {"EXPENSE", "INCOME"};
        type.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, types));
        ((ArrayAdapter<?>) type.getAdapter()).setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        Runnable updateCategories = () -> {
            String selected=category.getSelectedItem()==null?null:String.valueOf(category.getSelectedItem());
            ArrayList<String> options=new ArrayList<>(); for(CategoryEntity c:categoryRows)if(c.type.equals(String.valueOf(type.getSelectedItem())))options.add(c.name);
            if(options.isEmpty())options.add("Other");
            ArrayAdapter<String> categoryAdapter = spinnerAdapter(options.toArray(new String[0])); category.setAdapter(categoryAdapter);
            if(selected!=null){int at=options.indexOf(selected);if(at>=0)category.setSelection(at);}
        };
        updateCategories.run();
        type.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { updateCategories.run(); boolean expense=position==0; shared.setVisibility(expense?View.VISIBLE:View.GONE); if(!expense)shared.setChecked(false); }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });

        if(existing!=null){ titleInput.setText(existing.title); amountInput.setText(String.format(Locale.US,"%.2f",existing.amountPaise/100.0)); notesInput.setText(existing.notes); accountInput.setText(existing.accountName); type.setSelection("INCOME".equals(existing.type)?1:0); updateCategories.run(); payment.setSelection(Math.max(0,java.util.Arrays.asList(paymentOptions).indexOf(existing.paymentMethod))); int pi=members.indexOf(existing.paidBy);paidBy.setSelection(Math.max(0,pi)); shared.setChecked(existing.shared); if(existing.sharedWith!=null&&!existing.sharedWith.trim().isEmpty()){selectedSplitMembers.addAll(java.util.Arrays.asList(existing.sharedWith.split(",\\s*")));splitButton.setText("Shared with "+android.text.TextUtils.join(", ",selectedSplitMembers));} if(existing.scheduled){recurring.setChecked(true);recurring.setText("Scheduled · "+(existing.scheduleLabel==null||existing.scheduleLabel.isEmpty()?"manage in Settings → Recurring":existing.scheduleLabel+" · manage in Settings → Recurring"));recurring.setEnabled(false);interval.setVisibility(View.GONE);customSchedulePanel.setVisibility(View.GONE);} }
        android.widget.ScrollView formScroll = new android.widget.ScrollView(this);
        formScroll.setFillViewport(true);
        formScroll.addView(form);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existing==null?"Add transaction":"Edit transaction")
                .setView(formScroll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            amountLayout.setError(null);
            String rawAmount = amountInput.getText() == null ? "" : amountInput.getText().toString();
            long paise;
            try { paise = Money.toPaise(rawAmount); }
            catch (IllegalArgumentException error) {
                amountLayout.setError("Enter an amount greater than ₹0");
                amountInput.requestFocus();
                return;
            }
            String selectedCategory = String.valueOf(category.getSelectedItem());
            String title = titleInput.getText() == null ? "" : titleInput.getText().toString().trim();
            if (title.isEmpty()) title = selectedCategory;
            String notes = notesInput.getText() == null ? "" : notesInput.getText().toString().trim();
            RecurringRuleEntity scheduleRule=null;
            if(recurring.isChecked()&&existing==null){
                try {int choice=interval.getSelectedItemPosition();int count=choice==8?Integer.parseInt(customScheduleValue.getText().toString()):1;scheduleRule=buildRecurringRule(title,paise,String.valueOf(type.getSelectedItem()),selectedCategory,String.valueOf(payment.getSelectedItem()),accountInput.getText()==null?"":accountInput.getText().toString().trim(),String.valueOf(paidBy.getSelectedItem()),notes,date[0],choice,count,String.valueOf(customScheduleUnit.getSelectedItem()));}
                catch(Exception invalid){Toast.makeText(this,"Choose a valid schedule interval",Toast.LENGTH_SHORT).show();return;}
            }
            TransactionEntity transaction=existing==null?new TransactionEntity(title,paise,String.valueOf(type.getSelectedItem()),selectedCategory,date[0],notes):existing;
            transaction.title=title; transaction.amountPaise=paise; transaction.type=String.valueOf(type.getSelectedItem()); transaction.category=selectedCategory; transaction.dateMillis=date[0]; transaction.notes=notes;
            transaction.paymentMethod=String.valueOf(payment.getSelectedItem()); transaction.accountName=accountInput.getText()==null?"":accountInput.getText().toString().trim(); transaction.paidBy=String.valueOf(paidBy.getSelectedItem()); transaction.shared=shared.isChecked(); transaction.sharedWith=shared.isChecked()?android.text.TextUtils.join(", ",selectedSplitMembers):"";
            transaction.scheduled=existing!=null?existing.scheduled:scheduleRule!=null;
            if(scheduleRule!=null)transaction.scheduleLabel=com.personal.expensetracker.util.RecurringDates.label(scheduleRule);
            else if(existing!=null)transaction.scheduleLabel=existing.scheduleLabel;
            if(existing!=null)model.update(transaction); else if(scheduleRule!=null){final RecurringRuleEntity ruleToAdd=scheduleRule;model.add(transaction,id->model.addRecurring(ruleToAdd));} else model.add(transaction);
            if(existing==null && transaction.shared && !selectedSplitMembers.isEmpty()){
                long each=DebtLedgerMath.sharedOwedAmount(paise,selectedSplitMembers.size()+1); Calendar reminder=Calendar.getInstance();reminder.add(Calendar.DAY_OF_YEAR,7);reminder.set(Calendar.HOUR_OF_DAY,9);reminder.set(Calendar.MINUTE,0);reminder.set(Calendar.SECOND,0);reminder.set(Calendar.MILLISECOND,0);
                for(String person:selectedSplitMembers){DebtEntity debt=new DebtEntity(title,person,transaction.paidBy,each,reminder.getTimeInMillis());model.addDebt(debt,id->DebtReminderReceiver.schedule(this,id,debt.title,debt.debtorName,debt.creditorName,debt.dueDateMillis));}
                ensureDebtNotificationsPermission();
            }
            selectedTransactionDate=System.currentTimeMillis();
            dialog.dismiss();
            Toast.makeText(this, existing==null?"Transaction saved":"Transaction updated", Toast.LENGTH_SHORT).show();
        }));
        dialog.show();
    }

    private RecurringRuleEntity buildRecurringRule(String title,long amount,String type,String category,String payment,String account,String payer,String notes,long baseDate,int choice,int customCount,String customUnit){
        int intervalDays=1,intervalMonths=1,monthlyDay=0;String scheduleType="INTERVAL";
        switch(choice){
            case 0: intervalDays=1;break;
            case 1: intervalDays=7;break;
            case 2: intervalDays=14;break;
            case 3: case 4: case 5: case 6: case 7:
                scheduleType="MONTHLY";Calendar selected=Calendar.getInstance();selected.setTimeInMillis(baseDate);
                monthlyDay=choice==4?1:choice==5?31:selected.get(Calendar.DAY_OF_MONTH);
                intervalMonths=choice==6?3:choice==7?12:1;break;
            case 8:
                if(customCount<1||("Months".equals(customUnit)?customCount>120:"Weeks".equals(customUnit)?customCount>52:customCount>365))throw new IllegalArgumentException("interval out of range");
                if("Months".equals(customUnit)){scheduleType="MONTHLY";intervalMonths=customCount;Calendar monthBase=Calendar.getInstance();monthBase.setTimeInMillis(baseDate);monthlyDay=monthBase.get(Calendar.DAY_OF_MONTH);}
                else intervalDays=customCount*("Weeks".equals(customUnit)?7:1);
                break;
            default: throw new IllegalArgumentException("unknown cadence");
        }
        Calendar next=Calendar.getInstance();next.setTimeInMillis(baseDate);
        long nextDate;
        if("MONTHLY".equals(scheduleType))nextDate=com.personal.expensetracker.util.RecurringDates.firstMonthlyAfter(baseDate,monthlyDay,intervalMonths);
        else {next.add(Calendar.DAY_OF_YEAR,intervalDays);nextDate=next.getTimeInMillis();}
        RecurringRuleEntity rule=new RecurringRuleEntity(title,amount,type,category,payment,account,payer,notes,intervalDays,nextDate);
        rule.scheduleType=scheduleType;rule.monthlyDay=monthlyDay;rule.intervalMonths=intervalMonths;
        return rule;
    }

    private ArrayAdapter<String> spinnerAdapter(String[] items){ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,items);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);return a;}

    private void showIncomePlanDialog(){
        LinearLayout box=vertical(); EditText amount=field("Expected income per cycle"); amount.setInputType( android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL); EditText days=field("Cycle length in days (e.g. 30)");days.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        EditText label=field("Income source (e.g. Salary)"); IncomePlanEntity p=incomePlan; if(p!=null){amount.setText(String.format(Locale.US,"%.2f",p.expectedAmountPaise/100.0));days.setText(String.valueOf(p.cycleDays));label.setText(p.label);}
        MaterialButton date=new MaterialButton(this); long[] next={p==null?System.currentTimeMillis():p.nextPayDateMillis}; date.setText("Next pay date: "+new SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(new Date(next[0]))); date.setOnClickListener(v->{Calendar c=Calendar.getInstance();c.setTimeInMillis(next[0]);new DatePickerDialog(this,(dp,y,m,d)->{Calendar x=Calendar.getInstance();x.set(y,m,d,12,0,0);next[0]=x.getTimeInMillis();date.setText("Next pay date: "+new SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(x.getTime()));},c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show();});box.addView(label);box.addView(amount);box.addView(days);box.addView(date);
        MaterialAlertDialogBuilder builder=new MaterialAlertDialogBuilder(this).setTitle(p==null?"Add pay schedule":"Edit pay schedule").setMessage("Safe to spend estimates remaining money from entries and bills stored on this phone.").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{try{model.saveIncomePlan(new IncomePlanEntity(label.getText().toString(),Money.toPaise(amount.getText().toString()),next[0],Math.max(1,Integer.parseInt(days.getText().toString()))));}catch(Exception e){Toast.makeText(this,"Enter a valid amount and cycle length",Toast.LENGTH_SHORT).show();}});if(p!=null)builder.setNeutralButton("Remove schedule",(d,w)->model.deleteIncomePlan(p.id));builder.show();
    }
    private void renderDebtSummary(){
        if(debtSummary==null)return; long incoming=0,outgoing=0;
        for(DebtEntity d:debtRows)if(!d.settled){if("Me".equals(d.creditorName))incoming+=d.amountPaise;if("Me".equals(d.debtorName))outgoing+=d.amountPaise;}
        long net=DebtLedgerMath.netBalances(debtRows).getOrDefault("Me",0L);
        debtSummary.setText("You’ll receive  "+money(incoming)+"\nYou need to pay  "+money(outgoing)+"\nNet: "+(net>=0?"you’ll receive ":"you need to pay ")+money(Math.abs(net)));
    }
    private void showAddDebtDialog(){
        ArrayList<String> people=new ArrayList<>();for(HouseholdMemberEntity m:memberRows)people.add(m.name);if(!people.contains("Me"))people.add(0,"Me");
        if(people.size()<2){new MaterialAlertDialogBuilder(this).setTitle("Add a person first").setMessage("Open More → People you share with to add someone.").setPositiveButton("Add person",(d,w)->showHouseholdDialog()).setNegativeButton("Cancel",null).show();return;}
        LinearLayout box=vertical();EditText title=field("What is this payment for?");EditText amount=field("Amount to pay in rupees");amount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        Spinner debtor=new Spinner(this),creditor=new Spinner(this);String[] names=people.toArray(new String[0]);debtor.setAdapter(spinnerAdapter(names));creditor.setAdapter(spinnerAdapter(names));
        MaterialButton due=new MaterialButton(this);Calendar initial=Calendar.getInstance();initial.add(Calendar.DAY_OF_YEAR,1);initial.set(Calendar.HOUR_OF_DAY,9);initial.set(Calendar.MINUTE,0);initial.set(Calendar.SECOND,0);initial.set(Calendar.MILLISECOND,0);long[] dueAt={initial.getTimeInMillis()};due.setText("Reminder date: "+new SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(initial.getTime()));
        due.setOnClickListener(v->{Calendar c=Calendar.getInstance();c.setTimeInMillis(dueAt[0]);new DatePickerDialog(this,(picker,y,m,d)->{Calendar x=Calendar.getInstance();x.set(y,m,d,9,0,0);dueAt[0]=x.getTimeInMillis();due.setText("Reminder date: "+new SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(x.getTime()));},c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show();});
        box.addView(title);box.addView(new TextView(this){{setText("PERSON WHO NEEDS TO PAY");setTextColor(0xff648076);}});box.addView(debtor);box.addView(new TextView(this){{setText("PERSON WHO WILL RECEIVE");setTextColor(0xff648076);}});box.addView(creditor);box.addView(amount);box.addView(due);
        new MaterialAlertDialogBuilder(this).setTitle("Add amount owed").setMessage("Choose who needs to pay and who should receive it. A reminder will be scheduled for the selected date.").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{
            String from=String.valueOf(debtor.getSelectedItem()),to=String.valueOf(creditor.getSelectedItem());
            if(from.equals(to)){Toast.makeText(this,"Choose two different people",Toast.LENGTH_SHORT).show();return;}
            try{DebtEntity debt=new DebtEntity(title.getText().toString().trim().isEmpty()?"Shared expense":title.getText().toString().trim(),from,to,Money.toPaise(amount.getText().toString()),dueAt[0]);model.addDebt(debt,id->DebtReminderReceiver.schedule(this,id,debt.title,debt.debtorName,debt.creditorName,debt.dueDateMillis));ensureDebtNotificationsPermission();Toast.makeText(this,"Payment added with a reminder",Toast.LENGTH_SHORT).show();}
            catch(Exception e){Toast.makeText(this,"Enter a valid amount",Toast.LENGTH_SHORT).show();}
        }).show();
    }
    private void confirmDebtPaid(DebtEntity debt){new MaterialAlertDialogBuilder(this).setTitle("Close this payment?").setMessage("Mark "+debt.debtorName+" paying "+debt.creditorName+" · "+money(debt.amountPaise)+" as done?").setNegativeButton("Not yet",null).setPositiveButton("Mark paid",(d,w)->model.settleDebt(debt.id,done->{if(done){DebtReminderReceiver.cancel(this,debt.id);Toast.makeText(this,"Payment marked as paid",Toast.LENGTH_SHORT).show();}})).show();}
    private void editDebtDialog(DebtEntity debt){ArrayList<String> names=new ArrayList<>();for(HouseholdMemberEntity m:memberRows)names.add(m.name);if(!names.contains("Me"))names.add(0,"Me");LinearLayout box=vertical();EditText title=field("Payment for");title.setText(debt.title);Spinner debtor=new Spinner(this),creditor=new Spinner(this);debtor.setAdapter(spinnerAdapter(names.toArray(new String[0])));creditor.setAdapter(spinnerAdapter(names.toArray(new String[0])));debtor.setSelection(Math.max(0,names.indexOf(debt.debtorName)));creditor.setSelection(Math.max(0,names.indexOf(debt.creditorName)));EditText amount=field("Amount");amount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);amount.setText(String.format(Locale.US,"%.2f",debt.amountPaise/100.0));MaterialButton date=new MaterialButton(this);long[] due={debt.dueDateMillis};date.setText("Due "+new SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(new Date(due[0])));date.setOnClickListener(v->{Calendar c=Calendar.getInstance();c.setTimeInMillis(due[0]);new DatePickerDialog(this,(picker,y,m,d)->{Calendar value=Calendar.getInstance();value.set(y,m,d,9,0,0);due[0]=value.getTimeInMillis();date.setText("Due "+new SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(value.getTime()));},c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show();});box.addView(title);box.addView(new TextView(this){{setText("Person who needs to pay");}});box.addView(debtor);box.addView(new TextView(this){{setText("Person who will receive");}});box.addView(creditor);box.addView(amount);box.addView(date);new MaterialAlertDialogBuilder(this).setTitle("Edit payment").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{try{if(String.valueOf(debtor.getSelectedItem()).equals(String.valueOf(creditor.getSelectedItem())))throw new IllegalArgumentException();debt.title=title.getText().toString().trim();debt.debtorName=String.valueOf(debtor.getSelectedItem());debt.creditorName=String.valueOf(creditor.getSelectedItem());debt.amountPaise=Money.toPaise(amount.getText().toString());debt.dueDateMillis=due[0];model.updateDebt(debt);DebtReminderReceiver.schedule(this,debt.id,debt.title,debt.debtorName,debt.creditorName,debt.dueDateMillis);}catch(Exception e){Toast.makeText(this,"Choose two different people and enter an amount",Toast.LENGTH_LONG).show();}}).show();}
    private void ensureDebtNotificationsPermission(){if(Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(this,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)ActivityCompat.requestPermissions(this,new String[]{Manifest.permission.POST_NOTIFICATIONS},REQUEST_DEBT_NOTIFICATIONS);else if(!notificationsAllowed())openNotificationSettingsIfDisabled();}
    private void showBillsDialog(){
        ArrayList<String> lines=new ArrayList<>();for(BillEntity b:billRows)lines.add(b.title+" · "+money(b.amountPaise)+" · due "+new SimpleDateFormat("d MMM",Locale.getDefault()).format(new Date(b.dueDateMillis)));
        String[] items=lines.toArray(new String[0]); new MaterialAlertDialogBuilder(this).setTitle("Bills and upcoming payments").setItems(items,(d,which)->{BillEntity b=billRows.get(which);String[] actions=b.repeatDays==0?new String[]{"Edit bill","Mark paid","Delete bill"}:new String[]{"Edit bill","Mark paid","Delete bill"};new MaterialAlertDialogBuilder(this).setTitle(b.title).setItems(actions,(x,action)->{if(action==0)addBillDialog(b);else if(action==1)model.payBill(b);else new MaterialAlertDialogBuilder(this).setTitle("Delete bill?").setNegativeButton("Cancel",null).setPositiveButton("Delete",(dd,ww)->model.deleteBill(b.id)).show();}).show();}).setNegativeButton("Close",null).setPositiveButton("Add bill",(d,w)->addBillDialog(null)).show();
    }
    private void addBillDialog(BillEntity existing){LinearLayout box=vertical();EditText title=field("Bill name");EditText amount=field("Amount");amount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);EditText category=field("Expense category");category.setText(existing==null?"Bills":existing.category);EditText repeat=field("Repeat every days (0 for one-time)");repeat.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);repeat.setText(String.valueOf(existing==null?30:existing.repeatDays));Calendar base=Calendar.getInstance();if(existing!=null){title.setText(existing.title);amount.setText(String.format(Locale.US,"%.2f",existing.amountPaise/100.0));base.setTimeInMillis(existing.dueDateMillis);}else base.add(Calendar.DAY_OF_YEAR,1);long[] due={base.getTimeInMillis()};MaterialButton date=new MaterialButton(this);date.setText("Due date: "+new SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(base.getTime()));date.setOnClickListener(v->{Calendar c=Calendar.getInstance();c.setTimeInMillis(due[0]);new DatePickerDialog(this,(p,y,m,d)->{Calendar n=Calendar.getInstance();n.set(y,m,d,12,0,0);due[0]=n.getTimeInMillis();date.setText("Due date: "+new SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(n.getTime()));},c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show();});box.addView(title);box.addView(amount);box.addView(category);box.addView(repeat);box.addView(date);new MaterialAlertDialogBuilder(this).setTitle(existing==null?"Add bill":"Edit bill").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{try{if(existing==null)model.addBill(new BillEntity(title.getText().toString(),Money.toPaise(amount.getText().toString()),category.getText().toString(),due[0],Integer.parseInt(repeat.getText().toString()),""));else{existing.title=title.getText().toString();existing.amountPaise=Money.toPaise(amount.getText().toString());existing.category=category.getText().toString();existing.dueDateMillis=due[0];existing.repeatDays=Integer.parseInt(repeat.getText().toString());model.updateBill(existing);}}catch(Exception e){Toast.makeText(this,"Enter a valid bill amount",Toast.LENGTH_SHORT).show();}}).show();}
    private void showBudgetsDialog(){Calendar now=Calendar.getInstance();ArrayList<BudgetEntity> current=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();for(BudgetEntity b:budgetRows)if(b.year==now.get(Calendar.YEAR)&&b.month==now.get(Calendar.MONTH)+1){current.add(b);labels.add(b.category+" · "+money(b.amountPaise));}new MaterialAlertDialogBuilder(this).setTitle("Monthly budgets").setItems(labels.toArray(new String[0]),(d,which)->{BudgetEntity b=current.get(which);new MaterialAlertDialogBuilder(this).setTitle(b.category).setItems(new String[]{"Edit budget","Delete budget"},(x,action)->{if(action==0)budgetEditDialog(b);else new MaterialAlertDialogBuilder(this).setTitle("Delete this budget?").setNegativeButton("Cancel",null).setPositiveButton("Delete",(dd,ww)->model.deleteBudget(b)).show();}).show();}).setNegativeButton("Done",null).setPositiveButton("Add budget",(d,w)->budgetEditDialog(null)).show();}
    private void budgetEditDialog(BudgetEntity existing){LinearLayout box=vertical();ArrayList<String> names=new ArrayList<>();for(CategoryEntity c:categoryRows)if("EXPENSE".equals(c.type))names.add(c.name);if(names.isEmpty())names.add("Other");Spinner category=new Spinner(this);category.setAdapter(spinnerAdapter(names.toArray(new String[0])));EditText amount=field("Monthly limit");amount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);if(existing!=null){int at=names.indexOf(existing.category);if(at>=0)category.setSelection(at);amount.setText(String.format(Locale.US,"%.2f",existing.amountPaise/100.0));}box.addView(category);box.addView(amount);new MaterialAlertDialogBuilder(this).setTitle(existing==null?"Add monthly budget":"Edit monthly budget").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{try{Calendar c=Calendar.getInstance();String newCategory=String.valueOf(category.getSelectedItem());if(existing!=null&&!existing.category.equals(newCategory))model.deleteBudget(existing);model.addBudget(new BudgetEntity(newCategory,c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,Money.toPaise(amount.getText().toString())));}catch(Exception e){Toast.makeText(this,"Enter a valid budget",Toast.LENGTH_SHORT).show();}}).show();}
    private void showHouseholdDialog(){ArrayList<String> labels=new ArrayList<>();for(HouseholdMemberEntity m:memberRows)labels.add(m.name);new MaterialAlertDialogBuilder(this).setTitle("People you share expenses with").setItems(labels.toArray(new String[0]),(d,which)->{HouseholdMemberEntity member=memberRows.get(which);String[] actions="Me".equals(member.name)?new String[]{"Open People ledger"}:new String[]{"Edit name","Remove from list","Open People ledger"};new MaterialAlertDialogBuilder(this).setTitle(member.name).setItems(actions,(x,action)->{if(actions[action].equals("Edit name")){EditText input=field("Person's name");input.setText(member.name);new MaterialAlertDialogBuilder(this).setTitle("Edit person").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Save",(dd,ww)->{String old=member.name;member.name=input.getText().toString().trim();if(!member.name.isEmpty())model.updateMember(member,old);}).show();}else if(actions[action].equals("Remove from list")){new MaterialAlertDialogBuilder(this).setTitle("Remove "+member.name+"?").setMessage("A person used in transactions or payment records cannot be removed.").setNegativeButton("Cancel",null).setPositiveButton("Remove",(dd,ww)->model.deleteMember(member,removed->Toast.makeText(this,removed?"Person removed":"This person is used by saved records",Toast.LENGTH_LONG).show())).show();}else ((BottomNavigationView)findViewById(R.id.bottom_navigation)).setSelectedItemId(R.id.nav_people);}).setNegativeButton("Back",null).show();}).setNegativeButton("Done",null).setPositiveButton("Add person",(d,w)->{EditText input=field("Person's name");new MaterialAlertDialogBuilder(this).setTitle("Add person").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Add",(x,y)->{String n=input.getText().toString().trim();if(!n.isEmpty())model.addMember(n);}).show();}).show();}
    private void showCategoriesDialog(){
        ArrayList<String> labels=new ArrayList<>();for(CategoryEntity c:categoryRows)labels.add(c.name+" · "+(c.type.equals("INCOME")?"Income":"Expense")+(c.isDefault?" · built-in":""));
        new MaterialAlertDialogBuilder(this).setTitle("Categories").setItems(labels.toArray(new String[0]),(d,which)->showCategoryActions(categoryRows.get(which)))
                .setNegativeButton("Done",null).setPositiveButton("Add category",(d,w)->showAddCategoryType()).show();
    }
    private void showAddCategoryType(){new MaterialAlertDialogBuilder(this).setTitle("Choose category type").setItems(new String[]{"Expense category","Income category"},(d,which)->editCategoryDialog(new CategoryEntity("",which==0?"EXPENSE":"INCOME","category",false),null)).setNegativeButton("Cancel",null).show();}
    private void showCategoryActions(CategoryEntity category){String[] actions="Other".equalsIgnoreCase(category.name)?new String[]{"Edit name"}:new String[]{"Edit name","Delete category"};new MaterialAlertDialogBuilder(this).setTitle(category.name).setItems(actions,(d,which)->{if(actions[which].equals("Edit name"))editCategoryDialog(category,category.name);else new MaterialAlertDialogBuilder(this).setTitle("Delete "+category.name+"?").setMessage("Transactions in this category will be kept and moved to Other.").setNegativeButton("Cancel",null).setPositiveButton("Delete",(x,w)->model.deleteCategory(category,removed->Toast.makeText(this,removed?"Category deleted; transactions moved to Other":"Could not delete this category",Toast.LENGTH_LONG).show())).show();}).setNegativeButton("Back",null).show();}
    private void editCategoryDialog(CategoryEntity category,String oldName){EditText input=field("Category name");input.setText(category.name);new MaterialAlertDialogBuilder(this).setTitle(oldName==null?"Add category":"Edit category").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{String name=input.getText().toString().trim();if(name.isEmpty()){Toast.makeText(this,"Enter a category name",Toast.LENGTH_SHORT).show();return;}category.name=name;category.isDefault=false;if(oldName==null)model.addCategory(category);else model.saveCategory(category,oldName);}).show();}
    private String recurrenceSummary(RecurringRuleEntity rule){
        return com.personal.expensetracker.util.RecurringDates.label(rule);
    }
    private void showRecurringDialog(){model.recurringRules(rules->{ArrayList<String> names=new ArrayList<>();for(RecurringRuleEntity r:rules)names.add(r.title+" · "+money(r.amountPaise)+" · "+recurrenceSummary(r));new MaterialAlertDialogBuilder(this).setTitle("Scheduled entries").setMessage("Salary, investments, and other scheduled amounts are added to this device’s ledger when due.").setItems(names.toArray(new String[0]),(d,which)->{RecurringRuleEntity rule=rules.get(which);new MaterialAlertDialogBuilder(this).setTitle(rule.title).setItems(new String[]{"Edit schedule","Delete schedule"},(x,action)->{if(action==0)editRecurringDialog(rule);else new MaterialAlertDialogBuilder(this).setTitle("Delete scheduled entry?").setNegativeButton("Cancel",null).setPositiveButton("Delete",(dd,ww)->model.deleteRecurring(rule.id)).show();}).show();}).setNegativeButton("Done",null).show();});}
    private void editRecurringDialog(RecurringRuleEntity rule){
        LinearLayout box=vertical();EditText title=field("Transaction name");title.setText(rule.title);
        EditText amount=field("Amount");amount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);amount.setText(String.format(Locale.US,"%.2f",rule.amountPaise/100.0));
        Spinner type=new Spinner(this);type.setAdapter(spinnerAdapter(new String[]{"EXPENSE","INCOME"}));type.setSelection("INCOME".equals(rule.type)?1:0);
        EditText category=field("Category");category.setText(rule.category);
        Spinner cadence=new Spinner(this);String[] choices={"Daily","Weekly","Every 2 weeks","Monthly on this date","Monthly on the 1st","Monthly on the last day","Every 3 months","Yearly","Custom interval…"};cadence.setAdapter(spinnerAdapter(choices));
        LinearLayout custom=new LinearLayout(this);custom.setOrientation(LinearLayout.HORIZONTAL);custom.setGravity(android.view.Gravity.CENTER_VERTICAL);
        EditText customValue=field("Repeat every");customValue.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        Spinner customUnit=new Spinner(this);customUnit.setAdapter(spinnerAdapter(new String[]{"Days","Weeks","Months"}));
        LinearLayout.LayoutParams half=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);custom.addView(customValue,half);LinearLayout.LayoutParams unitLp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);unitLp.leftMargin=(int)(8*getResources().getDisplayMetrics().density);custom.addView(customUnit,unitLp);custom.setVisibility(View.GONE);
        if("MONTHLY".equals(rule.scheduleType)){
            if(rule.intervalMonths==12)cadence.setSelection(7);else if(rule.intervalMonths==3)cadence.setSelection(6);else if(rule.intervalMonths==1)cadence.setSelection(rule.monthlyDay==1?4:rule.monthlyDay==31?5:3);else{cadence.setSelection(8);customValue.setText(String.valueOf(rule.intervalMonths));customUnit.setSelection(2);custom.setVisibility(View.VISIBLE);}
        }else if(rule.intervalDays==1)cadence.setSelection(0);else if(rule.intervalDays==7)cadence.setSelection(1);else if(rule.intervalDays==14)cadence.setSelection(2);else{cadence.setSelection(8);customValue.setText(String.valueOf(rule.intervalDays));customUnit.setSelection(0);custom.setVisibility(View.VISIBLE);}
        cadence.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){@Override public void onItemSelected(AdapterView<?> p,View v,int pos,long id){custom.setVisibility(pos==8?View.VISIBLE:View.GONE);}@Override public void onNothingSelected(AdapterView<?> p){}});
        box.addView(title);box.addView(amount);box.addView(type);box.addView(category);box.addView(cadence);box.addView(custom);
        new MaterialAlertDialogBuilder(this).setTitle("Edit scheduled entry").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{try{int selected=cadence.getSelectedItemPosition();int count=selected==8?Integer.parseInt(customValue.getText().toString()):1;RecurringRuleEntity updated=buildRecurringRule(title.getText().toString().trim(),Money.toPaise(amount.getText().toString()),String.valueOf(type.getSelectedItem()),category.getText().toString().trim(),rule.paymentMethod,rule.accountName,rule.paidBy,rule.notes,System.currentTimeMillis(),selected,count,String.valueOf(customUnit.getSelectedItem()));rule.title=updated.title;rule.amountPaise=updated.amountPaise;rule.type=updated.type;rule.category=updated.category;rule.scheduleType=updated.scheduleType;rule.monthlyDay=updated.monthlyDay;rule.intervalMonths=updated.intervalMonths;rule.intervalDays=updated.intervalDays;rule.nextDateMillis=updated.nextDateMillis;model.updateRecurring(rule);}catch(Exception e){Toast.makeText(this,"Enter valid scheduled entry details",Toast.LENGTH_SHORT).show();}}).show();
    }
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(30,12,30,0);return l;}
    private EditText field(String hint){EditText e=new EditText(this);e.setHint(hint);return e;}

    private void showDeleteConfirmation(TransactionEntity transaction) {
        View view = getLayoutInflater().inflate(R.layout.dialog_delete_transaction, null);
        ((TextView) view.findViewById(R.id.delete_transaction_summary))
                .setText(transaction.title + " · " + money(transaction.amountPaise));
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Delete transaction?")
                .setView(view)
                .setNegativeButton("Keep it", null)
                .setPositiveButton("Delete", (which, button) -> {
                    model.delete(transaction, ok -> Snackbar.make(findViewById(R.id.main_container), "Transaction deleted", Snackbar.LENGTH_LONG).setAction("UNDO", v -> model.restore(transaction.id)).show());
                })
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(getColor(R.color.delete_red)));
        dialog.show();
    }

    private class Adapter extends RecyclerView.Adapter<Holder> {
        private final List<TransactionEntity> rows;
        Adapter(List<TransactionEntity> rows) { this.rows = rows; }

        @Override public Holder onCreateViewHolder(ViewGroup parent, int viewType) {
            return new Holder(getLayoutInflater().inflate(R.layout.item_transaction, parent, false));
        }

        @Override public void onBindViewHolder(Holder holder, int position) {
            TransactionEntity transaction = rows.get(position);
            boolean income = "INCOME".equals(transaction.type);
            TextView icon = holder.itemView.findViewById(R.id.transaction_icon);
            TextView title = holder.itemView.findViewById(R.id.transaction_title);
            TextView meta = holder.itemView.findViewById(R.id.transaction_meta);
            TextView scheduledBadge = holder.itemView.findViewById(R.id.transaction_scheduled_badge);
            TextView amount = holder.itemView.findViewById(R.id.transaction_amount);
            icon.setText(income ? "↙" : "↗");
            icon.setTextColor(getColor(income ? R.color.income_green : R.color.expense_rust));
            icon.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(income ? R.color.income_tint : R.color.expense_tint)));
            title.setText(transaction.title);
            String date = new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(new Date(transaction.dateMillis));
            String sharedPeople=transaction.shared&&transaction.sharedWith!=null&&!transaction.sharedWith.trim().isEmpty()?"Shared with "+transaction.sharedWith:"";
            meta.setText(transaction.category + " · " + date + (sharedPeople.isEmpty()?"":"\n"+sharedPeople));
            scheduledBadge.setVisibility(transaction.scheduled?View.VISIBLE:View.GONE);
            if(transaction.scheduled)scheduledBadge.setContentDescription("Scheduled: "+transaction.scheduleLabel);
            amount.setText((income ? "+ " : "− ") + money(transaction.amountPaise));
            amount.setTextColor(getColor(income ? R.color.income_green : R.color.expense_rust));
            holder.itemView.setOnClickListener(view -> new MaterialAlertDialogBuilder(MainActivity.this)
                    .setTitle(transaction.title)
                    .setMessage(transaction.category + " · " + date + "\n" + money(transaction.amountPaise)
                            + (sharedPeople.isEmpty()?"":"\nShared with: "+transaction.sharedWith)
                            + (transaction.scheduled?"\nScheduled · "+transaction.scheduleLabel:"")
                            + (transaction.notes == null || transaction.notes.isEmpty() ? "" : "\n\n" + transaction.notes))
                    .setNegativeButton("Close", null)
                    .setNeutralButton("Edit", (dialog, which) -> showAdd("", "", transaction))
                    .setPositiveButton("Delete", (dialog, which) -> showDeleteConfirmation(transaction))
                    .show());
        }

        @Override public int getItemCount() { return rows.size(); }
    }

    private class DebtAdapter extends RecyclerView.Adapter<DebtHolder> {
        @Override public DebtHolder onCreateViewHolder(ViewGroup parent,int viewType){
            com.google.android.material.card.MaterialCardView shell=new com.google.android.material.card.MaterialCardView(MainActivity.this);shell.setRadius(getResources().getDisplayMetrics().density*18);shell.setCardElevation(0);shell.setCardBackgroundColor(0xffffffff);shell.setStrokeColor(0xffe5ebe7);shell.setStrokeWidth((int)(getResources().getDisplayMetrics().density));
            LinearLayout card=new LinearLayout(MainActivity.this);card.setOrientation(LinearLayout.VERTICAL);int pad=(int)(16*getResources().getDisplayMetrics().density);card.setPadding(pad,pad,pad,(int)(10*getResources().getDisplayMetrics().density));
            TextView title=new TextView(MainActivity.this);title.setId(View.generateViewId());title.setTextColor(0xff18372e);title.setTextSize(16);title.setTypeface(null,android.graphics.Typeface.BOLD);
            TextView detail=new TextView(MainActivity.this);detail.setId(View.generateViewId());detail.setTextColor(0xff71827b);detail.setTextSize(13);detail.setPadding(0,(int)(5*getResources().getDisplayMetrics().density),(int)(4*getResources().getDisplayMetrics().density),0);detail.setLineSpacing((int)(2*getResources().getDisplayMetrics().density),1f);
            MaterialButton action=new MaterialButton(MainActivity.this);action.setId(View.generateViewId());action.setAllCaps(false);action.setText("Mark paid");action.setTextSize(13);action.setMinHeight(40);action.setInsetTop(0);action.setInsetBottom(0);action.setPadding((int)(14*getResources().getDisplayMetrics().density),0,(int)(14*getResources().getDisplayMetrics().density),0);
            card.addView(title);card.addView(detail);LinearLayout actionRow=new LinearLayout(MainActivity.this);actionRow.setGravity(android.view.Gravity.END);actionRow.addView(action);card.addView(actionRow);shell.addView(card);RecyclerView.LayoutParams lp=new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);lp.bottomMargin=(int)(10*getResources().getDisplayMetrics().density);shell.setLayoutParams(lp);return new DebtHolder(shell,title,detail,action);
        }
        @Override public void onBindViewHolder(DebtHolder h,int position){DebtEntity debt=debtRows.get(position);h.title.setText(debt.title);String dueText=new SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(new Date(debt.dueDateMillis));h.detail.setText(debt.debtorName+" needs to pay "+debt.creditorName+" · "+money(debt.amountPaise)+"\n"+(debt.settled?"Paid / closed":"Due "+dueText));h.action.setVisibility(debt.settled?View.GONE:View.VISIBLE);h.action.setOnClickListener(v->confirmDebtPaid(debt));h.itemView.setOnClickListener(v->{String[] actions=debt.settled?new String[]{"Close"}:new String[]{"Edit payment","Mark as paid","Delete payment"};new MaterialAlertDialogBuilder(MainActivity.this).setTitle(debt.title).setMessage(debt.debtorName+" needs to pay "+debt.creditorName+"\n"+money(debt.amountPaise)+"\nDue "+dueText+(debt.settled?"\n\nPaid / closed":"")).setItems(actions,(dialog,which)->{if(actions[which].equals("Edit payment"))editDebtDialog(debt);else if(actions[which].equals("Mark as paid"))confirmDebtPaid(debt);else if(actions[which].equals("Delete payment"))new MaterialAlertDialogBuilder(MainActivity.this).setTitle("Delete payment record?").setNegativeButton("Cancel",null).setPositiveButton("Delete",(dd,ww)->{DebtReminderReceiver.cancel(MainActivity.this,debt.id);model.deleteDebt(debt.id);}).show();}).setNegativeButton("Back",null).show();});}
        @Override public int getItemCount(){return debtRows.size();}
    }
    private static class DebtHolder extends RecyclerView.ViewHolder {final TextView title,detail;final MaterialButton action;DebtHolder(View item,TextView title,TextView detail,MaterialButton action){super(item);this.title=title;this.detail=detail;this.action=action;}}

    private static class Holder extends RecyclerView.ViewHolder {
        Holder(View view) { super(view); }
    }
}
