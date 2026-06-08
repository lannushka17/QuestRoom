package com.sab.questrooms.persistence.entity;

import lombok.Builder;
import lombok.Data;

@Data
@Builder(toBuilder = true)
public class QuestRoom {
    int id;
    int centerId;
    String title;
    String description;
    int durationMinutes;
    int defaultMaxPlayers;
    String imagePath;

    @Builder.Default
    boolean active = true;

    @Override
    public String toString() {
        return title;
    }
}
