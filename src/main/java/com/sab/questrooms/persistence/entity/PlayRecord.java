package com.sab.questrooms.persistence.entity;

import lombok.Builder;
import lombok.Data;

@Data
@Builder(toBuilder = true)
public class PlayRecord {
    int id;
    int bookingId;
    int attendedCount;
    String notes;
    /** ATTENDED або NO_SHOW */
    String status;
    /** Час проходження квесту в секундах (для рейтингу команд). */
    Integer completionTimeSeconds;
    /** Серіалізований стек підказок (LIFO). */
    String hintsStack;
}
