package com.personal.expensetracker.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Exact INR amount conversion helpers. */
public final class Money {
 private Money() {}
 public static long toPaise(String input) {
  if(input==null||input.trim().isEmpty()) throw new IllegalArgumentException("Amount is required");
  try {
   DecimalFormatSymbols symbols=DecimalFormatSymbols.getInstance(Locale.getDefault());
   char decimal=symbols.getDecimalSeparator(), grouping=symbols.getGroupingSeparator();
   StringBuilder normalized=new StringBuilder();
   for(char c:input.trim().toCharArray()) {
    if(c==grouping && grouping!=decimal) continue;
    if(c==decimal) normalized.append('.');
    else if(c==' ' || c=='\u00a0' || c=='\u202f') continue;
    else normalized.append(c);
   }
   long value=new BigDecimal(normalized.toString()).setScale(2,RoundingMode.UNNECESSARY).movePointRight(2).longValueExact();
   if(value<=0)throw new IllegalArgumentException("Amount must be positive");
   return value;
  } catch(ArithmeticException|NumberFormatException ex){throw new IllegalArgumentException("Enter a positive amount with at most two decimal places",ex);}
 }
 public static long balance(long incomePaise,long expensePaise){return Math.subtractExact(incomePaise,expensePaise);}
}
