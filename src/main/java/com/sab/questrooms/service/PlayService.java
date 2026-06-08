package com.sab.questrooms.service;

import com.sab.questrooms.persistence.contract.BookingRepository;
import com.sab.questrooms.persistence.contract.PlayRecordRepository;
import com.sab.questrooms.persistence.entity.Booking;
import com.sab.questrooms.persistence.entity.PlayRecord;
import com.sab.questrooms.persistence.implementation.BookingRepositoryImpl;
import com.sab.questrooms.persistence.implementation.PlayRecordRepositoryImpl;

public class PlayService {

    private final BookingRepository bookings = new BookingRepositoryImpl();
    private final PlayRecordRepository visits = new PlayRecordRepositoryImpl();

    /** Фіксує проходження для підтвердженого бронювання з часом і стеком підказок. */
    public PlayRecord recordPlay(
            int bookingId,
            int attendedCount,
            String notes,
            boolean noShow,
            Integer completionTimeSeconds,
            HintStack hintStack) {
        Booking r =
                bookings.findById(bookingId).orElseThrow(() -> new IllegalArgumentException("Бронювання не знайдено"));
        if (!"CONFIRMED".equalsIgnoreCase(r.getStatus())) {
            throw new IllegalStateException("Можна фіксувати проходження лише для підтвердженого бронювання");
        }
        if (!noShow && (attendedCount < 0 || attendedCount > r.getPartySize())) {
            throw new IllegalArgumentException("Кількість присутніх має бути від 0 до " + r.getPartySize());
        }
        if (!noShow && (completionTimeSeconds == null || completionTimeSeconds <= 0)) {
            throw new IllegalArgumentException("Вкажіть час проходження квесту (секунди)");
        }

        String status = noShow ? "NO_SHOW" : "ATTENDED";
        int effectiveAttended = noShow ? 0 : attendedCount;
        String hintsSerialized = hintStack == null ? "" : hintStack.serialize();
        Integer effectiveTime = noShow ? null : completionTimeSeconds;

        return visits.findByBookingId(bookingId)
                .map(
                        existing ->
                                visits.save(
                                        existing.toBuilder()
                                                .attendedCount(effectiveAttended)
                                                .notes(notes != null ? notes : "")
                                                .status(status)
                                                .completionTimeSeconds(effectiveTime)
                                                .hintsStack(hintsSerialized)
                                                .build()))
                .orElseGet(
                        () ->
                                visits.save(
                                        PlayRecord.builder()
                                                .bookingId(bookingId)
                                                .attendedCount(effectiveAttended)
                                                .notes(notes != null ? notes : "")
                                                .status(status)
                                                .completionTimeSeconds(effectiveTime)
                                                .hintsStack(hintsSerialized)
                                                .build()));
    }

    public void cancelBooking(int bookingId) {
        Booking r =
                bookings.findById(bookingId).orElseThrow(() -> new IllegalArgumentException("Бронювання не знайдено"));
        if ("CANCELLED".equalsIgnoreCase(r.getStatus())) {
            return;
        }
        bookings.updateStatus(bookingId, "CANCELLED");
    }
}
