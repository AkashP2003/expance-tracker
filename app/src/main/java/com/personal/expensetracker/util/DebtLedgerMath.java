package com.personal.expensetracker.util;

import com.personal.expensetracker.data.DebtEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class DebtLedgerMath {
    private DebtLedgerMath() { }
    /** Positive values are owed to a person; negative values are amounts they owe. */
    public static Map<String, Long> netBalances(List<DebtEntity> debts) {
        Map<String, Long> result=new HashMap<>();
        for(DebtEntity debt:debts){
            result.putIfAbsent(debt.creditorName,0L); result.putIfAbsent(debt.debtorName,0L);
            if(!debt.settled){
                result.put(debt.creditorName,result.get(debt.creditorName)+debt.amountPaise);
                result.put(debt.debtorName,result.get(debt.debtorName)-debt.amountPaise);
            }
        }
        return result;
    }
    public static long sharedOwedAmount(long totalPaise, int totalPeople) {
        if(totalPaise<0 || totalPeople<1)throw new IllegalArgumentException("A positive total and at least one person are required");
        return totalPaise/totalPeople;
    }
}
