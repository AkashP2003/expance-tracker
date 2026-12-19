package com.personal.expensetracker.util;

import com.personal.expensetracker.data.RecurringRuleEntity;
import java.util.Calendar;

public final class RecurringDates {
    private RecurringDates() { }

    public static long firstMonthlyAfter(long baseMillis, int requestedDay) {
        return firstMonthlyAfter(baseMillis, requestedDay, 1);
    }

    public static long firstMonthlyAfter(long baseMillis, int requestedDay, int intervalMonths) {
        Calendar base=Calendar.getInstance();base.setTimeInMillis(baseMillis);
        Calendar candidate=(Calendar)base.clone();candidate.set(Calendar.DAY_OF_MONTH,1);
        setRequestedDay(candidate,requestedDay);
        if(candidate.getTimeInMillis()<=baseMillis){candidate.set(Calendar.DAY_OF_MONTH,1);candidate.add(Calendar.MONTH,Math.max(1,intervalMonths));setRequestedDay(candidate,requestedDay);}
        return candidate.getTimeInMillis();
    }

    public static long nextDate(RecurringRuleEntity rule) {
        if(!"MONTHLY".equals(rule.scheduleType))return rule.nextDateMillis+Math.max(1,rule.intervalDays)*24L*60L*60L*1000L;
        Calendar next=Calendar.getInstance();next.setTimeInMillis(rule.nextDateMillis);next.set(Calendar.DAY_OF_MONTH,1);next.add(Calendar.MONTH,Math.max(1,rule.intervalMonths));setRequestedDay(next,rule.monthlyDay);return next.getTimeInMillis();
    }

    public static String label(RecurringRuleEntity rule) {
        if ("MONTHLY".equals(rule.scheduleType)) {
            String cadence = rule.intervalMonths == 12 ? "Yearly" : rule.intervalMonths == 1 ? "Monthly" : "Every " + rule.intervalMonths + " months";
            String day = rule.monthlyDay == 31 ? "last day" : rule.monthlyDay == 1 ? "1st" : "day " + rule.monthlyDay;
            return cadence + " · " + day;
        }
        if (rule.intervalDays == 1) return "Daily";
        if (rule.intervalDays == 7) return "Weekly";
        if (rule.intervalDays == 14) return "Every 2 weeks";
        if (rule.intervalDays > 14 && rule.intervalDays % 7 == 0) return "Every " + (rule.intervalDays / 7) + " weeks";
        return "Every " + rule.intervalDays + " days";
    }

    private static void setRequestedDay(Calendar month,int requestedDay){
        int max=month.getActualMaximum(Calendar.DAY_OF_MONTH);
        int day=requestedDay==31?max:Math.min(Math.max(1,requestedDay),max);
        month.set(Calendar.DAY_OF_MONTH,day);
    }
}
