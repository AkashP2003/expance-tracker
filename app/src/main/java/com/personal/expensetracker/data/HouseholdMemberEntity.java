package com.personal.expensetracker.data;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import java.util.UUID;

@Entity(tableName = "household_members", indices = {@Index(value = {"name"}, unique = true)})
public class HouseholdMemberEntity {
    @PrimaryKey(autoGenerate = true) public long id;
    public String syncId;
    public String name;
    public boolean active;

    public HouseholdMemberEntity(String name) {
        this.syncId = UUID.randomUUID().toString();
        this.name = name;
        this.active = true;
    }
}
