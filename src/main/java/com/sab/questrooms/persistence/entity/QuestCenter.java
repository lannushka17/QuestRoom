package com.sab.questrooms.persistence.entity;

import lombok.Builder;
import lombok.Data;

@Data
@Builder(toBuilder = true)
public class QuestCenter {
    int id;
    String name;

    @Override
    public String toString() {
        return name;
    }
}
