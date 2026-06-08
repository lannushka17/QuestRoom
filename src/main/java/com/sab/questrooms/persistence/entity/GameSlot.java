package com.sab.questrooms.persistence.entity;

import lombok.Builder;
import lombok.Data;

@Data
@Builder(toBuilder = true)
public class GameSlot {
    int id;
    int roomId;
    /** ISO-8601 локальний рядок */
    String startTime;
    int capacity;
    String status;
}
