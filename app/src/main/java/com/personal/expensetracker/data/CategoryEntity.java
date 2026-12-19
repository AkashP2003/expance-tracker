package com.personal.expensetracker.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName="categories")
public class CategoryEntity {
    @PrimaryKey(autoGenerate=true) public long id;
    public String name;
    public String type;
    public String icon;
    public boolean isDefault;
    public CategoryEntity(String name,String type,String icon,boolean isDefault){this.name=name;this.type=type;this.icon=icon;this.isDefault=isDefault;}
}
