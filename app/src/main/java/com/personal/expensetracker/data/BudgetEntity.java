package com.personal.expensetracker.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName="budgets")
public class BudgetEntity {
    @PrimaryKey(autoGenerate=true) public long id;
    public String category;
    public int year;
    public int month;
    public long amountPaise;
    public BudgetEntity(String category,int year,int month,long amountPaise){this.category=category;this.year=year;this.month=month;this.amountPaise=amountPaise;}
}
