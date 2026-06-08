package com.sab.questrooms.persistence.dto;

import lombok.Builder;
import lombok.Data;

/** Рядок рейтингу команд за часом проходження квесту. */
@Data
@Builder
public class PlayRankingRow {
    private int bookingId;
    private String teamName;
    private String roomTitle;
    private String slotStart;
    private int partySize;
    private int completionTimeSeconds;
    private int hintsCount;
}
