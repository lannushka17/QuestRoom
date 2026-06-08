package com.sab.questrooms.service;

import com.sab.questrooms.persistence.contract.ClientProfileRepository;
import com.sab.questrooms.persistence.contract.BookingRepository;
import com.sab.questrooms.persistence.contract.GameSlotRepository;
import com.sab.questrooms.persistence.entity.Booking;
import com.sab.questrooms.persistence.entity.GameSlot;
import com.sab.questrooms.persistence.implementation.ClientProfileRepositoryImpl;
import com.sab.questrooms.persistence.implementation.BookingRepositoryImpl;
import com.sab.questrooms.persistence.implementation.GameSlotRepositoryImpl;
import java.time.LocalDateTime;
import java.util.Optional;

public class BookingService {

    private final GameSlotRepository sessions = new GameSlotRepositoryImpl();
    private final ClientProfileRepository guests = new ClientProfileRepositoryImpl();
    private final BookingRepository bookings = new BookingRepositoryImpl();

    public Booking bookForGuest(int slotId, int clientId, int partySize) {
        if (partySize < 1) {
            throw new IllegalArgumentException("Розмір команди має бути не менше 1");
        }
        GameSlot session =
                sessions.findById(slotId).orElseThrow(() -> new IllegalArgumentException("Слот не знайдено"));
        if (!"SCHEDULED".equalsIgnoreCase(session.getStatus())) {
            throw new IllegalStateException("Слот не можна забронювати");
        }
        guests.findById(clientId).orElseThrow(() -> new IllegalArgumentException("Клієнта не знайдено"));

        int booked = sessions.sumBookedPlayers(slotId);
        if (booked + partySize > session.getCapacity()) {
            throw new IllegalStateException(
                    "Перевищено місткість слоту. Вільно місць: " + (session.getCapacity() - booked));
        }

        Booking r =
                Booking.builder()
                        .slotId(slotId)
                        .clientId(clientId)
                        .partySize(partySize)
                        .status("CONFIRMED")
                        .createdAt(LocalDateTime.now().toString())
                        .build();
        return bookings.save(r);
    }

    public Optional<GameSlot> findSession(int id) {
        return sessions.findById(id);
    }

    /** Вільних місць на сесію з урахуванням підтверджених бронювань. */
    public int freePlaces(int slotId) {
        GameSlot session =
                sessions.findById(slotId).orElseThrow(() -> new IllegalArgumentException("Слот не знайдено"));
        int booked = sessions.sumBookedPlayers(slotId);
        return Math.max(0, session.getCapacity() - booked);
    }
}
