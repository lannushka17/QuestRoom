package com.sab.questrooms.persistence.dto;

import lombok.Builder;
import lombok.Data;

/** Рядок списку бронювань (результат JOIN-запиту). */
@Data
@Builder
public class BookingListRow {
    private int bookingId;
    private String guestName;
    private String guestEmail;
    private String roomTitle;
    private String slotStart;
    private int partySize;
    private String bookingStatus;
    /** Короткий текст про візит або «—». */
    private String playInfo;
}
