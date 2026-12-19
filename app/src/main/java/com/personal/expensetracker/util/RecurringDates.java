package com.personal.expensetracker.util;

import com.personal.expensetracker.data.RecurringRuleEntity;
import java.util.Calendar;

public final class RecurringDates {
    private RecurringDates() { }

    public static long firstMonthlyAfter(long baseMillis, int requestedDay) {
        Calendar base=Calendar.getInstance();base.setTimeInMillis(baseMillis);
        Calendar candidate=(Calendar)base.clone();candidate.set(Calendar.DAY_OF_MONTH,1);
        setRequestedDay(candidate,requestedDay);
        if(candidate.getTimeInMillis()<=baseMillis){candidate.set(Calendar.DAY_OF_MONTH,1);candidate.add(Calendar.MONTH,1);setRequestedDay(candidate,requestedDay);}
        return candidate.getTimeInMillis();
    }

    public static long nextDate(RecurringRuleEntity rule) {
        if(!"MONTHLY".equals(rule.scheduleType))return rule.nextDateMillis+Math.max(1,rule.intervalDays)*24L*60L*60L*1000L;
        Calendar next=Calendar.getInstance();next.setTimeInMillis(rule.nextDateMillis);next.set(Calendar.DAY_OF_MONTH,1);next.add(Calendar.MONTH,1);setRequestedDay(next,rule.monthlyDay);return next.getTimeInMillis();
    }

    private static void setRequestedDay(Calendar month,int requestedDay){
        int max=month.getActualMaximum(Calendar.DAY_OF_MONTH);
        int day=requestedDay==31?max:Math.min(Math.max(1,requestedDay),max);
        month.set(Calendar.DAY_OF_MONTH,day);
    }
}
