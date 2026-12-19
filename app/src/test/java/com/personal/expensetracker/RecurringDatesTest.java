package com.personal.expensetracker;

import static org.junit.Assert.assertEquals;

import com.personal.expensetracker.data.RecurringRuleEntity;
import com.personal.expensetracker.util.RecurringDates;
import org.junit.Test;
import java.util.Calendar;

public class RecurringDatesTest {
    private long date(int year, int month, int day) {
        Calendar c=Calendar.getInstance();c.clear();c.set(year,month,day,9,0,0);return c.getTimeInMillis();
    }

    @Test public void monthlyFirstMovesToNextMonthWhenSelectedDatePassed() {
        Calendar result=Calendar.getInstance();result.setTimeInMillis(RecurringDates.firstMonthlyAfter(date(2026,Calendar.DECEMBER,19),1));
        assertEquals(2027,result.get(Calendar.YEAR));assertEquals(Calendar.JANUARY,result.get(Calendar.MONTH));assertEquals(1,result.get(Calendar.DAY_OF_MONTH));
    }

    @Test public void monthlyThirtyFirstClampsToLastDayOfShortMonth() {
        RecurringRuleEntity rule=new RecurringRuleEntity("Investment",100,"EXPENSE","Investment","UPI","Bank","Me","",30,date(2027,Calendar.JANUARY,31));
        rule.scheduleType="MONTHLY";rule.monthlyDay=31;
        Calendar result=Calendar.getInstance();result.setTimeInMillis(RecurringDates.nextDate(rule));
        assertEquals(Calendar.FEBRUARY,result.get(Calendar.MONTH));assertEquals(28,result.get(Calendar.DAY_OF_MONTH));
    }

    @Test public void monthlyThirtyFirstReturnsToThirtyFirstAfterFebruary() {
        RecurringRuleEntity rule=new RecurringRuleEntity("Salary",100,"INCOME","Salary","Bank Transfer","Bank","Me","",30,date(2027,Calendar.FEBRUARY,28));
        rule.scheduleType="MONTHLY";rule.monthlyDay=31;
        Calendar result=Calendar.getInstance();result.setTimeInMillis(RecurringDates.nextDate(rule));
        assertEquals(Calendar.MARCH,result.get(Calendar.MONTH));assertEquals(31,result.get(Calendar.DAY_OF_MONTH));
    }

    @Test public void customThreeMonthCadenceKeepsCalendarDay() {
        RecurringRuleEntity rule=new RecurringRuleEntity("Investment",100,"EXPENSE","Investment","UPI","Bank","Me","",1,date(2027,Calendar.JANUARY,31));
        rule.scheduleType="MONTHLY";rule.monthlyDay=31;rule.intervalMonths=3;
        Calendar result=Calendar.getInstance();result.setTimeInMillis(RecurringDates.nextDate(rule));
        assertEquals(Calendar.APRIL,result.get(Calendar.MONTH));assertEquals(30,result.get(Calendar.DAY_OF_MONTH));
    }

    @Test public void dailyScheduleAdvancesOneCalendarDay() {
        RecurringRuleEntity rule=new RecurringRuleEntity("Daily",100,"EXPENSE","Investment","Cash","Cash","Me","",1,date(2027,Calendar.APRIL,1));
        Calendar result=Calendar.getInstance();result.setTimeInMillis(RecurringDates.nextDate(rule));
        assertEquals(Calendar.APRIL,result.get(Calendar.MONTH));assertEquals(2,result.get(Calendar.DAY_OF_MONTH));
    }
}
