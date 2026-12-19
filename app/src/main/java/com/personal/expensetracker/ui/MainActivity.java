package com.personal.expensetracker.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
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
import com.personal.expensetracker.notification.SpendingReminderScheduler;
import com.personal.expensetracker.notification.SpendingReminderReceiver;
import com.personal.expensetracker.util.Money;

import java.text.DateFormatSymbols;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

public class MainActivity extends AppCompatActivity {
    private ExpenseViewModel model;
    private final ArrayList<TransactionEntity> allRows = new ArrayList<>();
    private final ArrayList<TransactionEntity> homeRows = new ArrayList<>();
    private final ArrayList<TransactionEntity> filteredRows = new ArrayList<>();
    private Adapter homeAdapter;
    private Adapter historyAdapter;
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
    private LinearLayout categoryBreakdown;
    private Long historyFromStart;
    private Long historyToExclusive;
    private Long insightsFromStart;
    private Long insightsToExclusive;
    private int pendingReminderHour;
    private int pendingReminderMinute;
    private static final int REQUEST_POST_NOTIFICATIONS = 8142;
    private static final int REQUEST_EXACT_ALARM = 8143;
    private static final int REQUEST_TEST_NOTIFICATIONS = 8144;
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

        homeEmptyState = findViewById(R.id.home_empty_state);
        historyEmptyState = findViewById(R.id.history_empty_state);
        filterTotal = findViewById(R.id.filter_total);
        insightsTotal = findViewById(R.id.insights_total);
        insightsPeriod = findViewById(R.id.insights_period);
        insightsEmptyState = findViewById(R.id.insights_empty_state);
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
        historyFromButton.setOnClickListener(view -> showDatePicker(false, true));
        historyToButton.setOnClickListener(view -> showDatePicker(false, false));
        insightsFromButton.setOnClickListener(view -> showDatePicker(true, true));
        insightsToButton.setOnClickListener(view -> showDatePicker(true, false));
        findViewById(R.id.clear_insights_filters).setOnClickListener(view -> clearInsightsFilters());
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
        });
        updateReminderUi();
        if (SpendingReminderScheduler.isEnabled(this) && notificationsAllowed()) {
            SpendingReminderScheduler.restore(this);
        }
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
    }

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
        }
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
            reminderButton.setText("Continue reminder setup");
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
            reminderButton.setText("Change reminder time");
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

    private void showAdd() {
        View form = getLayoutInflater().inflate(R.layout.dialog_transaction, null);
        TextInputLayout amountLayout = form.findViewById(R.id.amount_layout);
        TextInputEditText titleInput = form.findViewById(R.id.title_input);
        TextInputEditText amountInput = form.findViewById(R.id.amount_input);
        TextInputEditText notesInput = form.findViewById(R.id.notes_input);
        Spinner type = form.findViewById(R.id.type_input);
        Spinner category = form.findViewById(R.id.category_input);

        String[] types = {"EXPENSE", "INCOME"};
        type.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, types));
        ((ArrayAdapter<?>) type.getAdapter()).setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        String[] expenseCategories = {"Food", "Transportation", "Shopping", "Entertainment", "Healthcare", "Education", "Bills", "Rent", "Groceries", "Travel", "Personal", "Other"};
        String[] incomeCategories = {"Salary", "Freelancing", "Business", "Investment", "Interest", "Other"};
        Runnable updateCategories = () -> {
            String[] options = "INCOME".equals(type.getSelectedItem()) ? incomeCategories : expenseCategories;
            ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, options);
            categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            category.setAdapter(categoryAdapter);
        };
        updateCategories.run();
        type.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { updateCategories.run(); }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Add transaction")
                .setView(form)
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
            model.add(new TransactionEntity(title, paise, String.valueOf(type.getSelectedItem()),
                    selectedCategory, System.currentTimeMillis(), notes));
            dialog.dismiss();
            Toast.makeText(this, "Transaction saved", Toast.LENGTH_SHORT).show();
        }));
        dialog.show();
    }

    private void showDeleteConfirmation(TransactionEntity transaction) {
        View view = getLayoutInflater().inflate(R.layout.dialog_delete_transaction, null);
        ((TextView) view.findViewById(R.id.delete_transaction_summary))
                .setText(transaction.title + " · " + money(transaction.amountPaise));
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Delete transaction?")
                .setView(view)
                .setNegativeButton("Keep it", null)
                .setPositiveButton("Delete", (which, button) -> {
                    model.delete(transaction);
                    Toast.makeText(this, "Transaction deleted", Toast.LENGTH_SHORT).show();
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
            TextView amount = holder.itemView.findViewById(R.id.transaction_amount);
            icon.setText(income ? "↙" : "↗");
            icon.setTextColor(getColor(income ? R.color.income_green : R.color.expense_rust));
            icon.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(income ? R.color.income_tint : R.color.expense_tint)));
            title.setText(transaction.title);
            String date = new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(new Date(transaction.dateMillis));
            meta.setText(transaction.category + " · " + date);
            amount.setText((income ? "+ " : "− ") + money(transaction.amountPaise));
            amount.setTextColor(getColor(income ? R.color.income_green : R.color.expense_rust));
            holder.itemView.setOnClickListener(view -> new MaterialAlertDialogBuilder(MainActivity.this)
                    .setTitle(transaction.title)
                    .setMessage(transaction.category + " · " + date + "\n" + money(transaction.amountPaise)
                            + (transaction.notes == null || transaction.notes.isEmpty() ? "" : "\n\n" + transaction.notes))
                    .setNegativeButton("Close", null)
                    .setPositiveButton("Delete", (dialog, which) -> showDeleteConfirmation(transaction))
                    .show());
        }

        @Override public int getItemCount() { return rows.size(); }
    }

    private static class Holder extends RecyclerView.ViewHolder {
        Holder(View view) { super(view); }
    }
}
