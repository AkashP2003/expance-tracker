package com.personal.expensetracker;

import com.personal.expensetracker.data.DebtEntity;
import com.personal.expensetracker.util.DebtLedgerMath;
import org.junit.Test;
import java.util.Arrays;
import java.util.Map;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class DebtLedgerMathTest {
    @Test public void calculatesBothDirectionsAndNetsPeople(){
        DebtEntity meOwesAlex=new DebtEntity("Lunch","Me","Alex",12000,100);
        DebtEntity samOwesMe=new DebtEntity("Taxi","Sam","Me",5000,100);
        Map<String,Long> balances=DebtLedgerMath.netBalances(Arrays.asList(meOwesAlex,samOwesMe));
        assertEquals(Long.valueOf(-7000),balances.get("Me"));
        assertEquals(Long.valueOf(12000),balances.get("Alex"));
        assertEquals(Long.valueOf(-5000),balances.get("Sam"));
    }
    @Test public void excludesSettledPaymentsFromOpenBalances(){
        DebtEntity settled=new DebtEntity("Paid","Me","Alex",9000,100);settled.settled=true;
        assertEquals(Long.valueOf(0),DebtLedgerMath.netBalances(Arrays.asList(settled)).get("Me"));
    }
    @Test public void splitCalculatesEachOtherPersonsShareInPaise(){
        assertEquals(3333L,DebtLedgerMath.sharedOwedAmount(10000,3));
        assertThrows(IllegalArgumentException.class,()->DebtLedgerMath.sharedOwedAmount(10,0));
    }
}
