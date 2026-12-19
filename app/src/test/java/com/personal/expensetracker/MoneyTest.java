package com.personal.expensetracker;
import org.junit.Test;
import static org.junit.Assert.*;
import com.personal.expensetracker.util.Money;
public class MoneyTest {
 @Test public void convertsRupeesToPaiseExactly(){assertEquals(3500000L,Money.toPaise("35000"));assertEquals(125L,Money.toPaise("1.25"));}
 @Test public void exampleBalance(){assertEquals(3400000L,Money.balance(4000000L,600000L));}
 @Test(expected=IllegalArgumentException.class) public void rejectsZero(){Money.toPaise("0");}
 @Test(expected=IllegalArgumentException.class) public void rejectsFractionalPaise(){Money.toPaise("1.001");}
}
