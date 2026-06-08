package com.sab.questrooms.persistence.contract;

import com.sab.questrooms.persistence.entity.GameSlot;
import java.util.List;
import java.util.Optional;

public interface GameSlotRepository {
    List<GameSlot> findByProgramId(int roomId);

    Optional<GameSlot> findById(int id);

    GameSlot save(GameSlot s);

    int sumBookedPlayersExcludingBooking(int slotId, int excludeBookingId);

    int sumBookedPlayers(int slotId);
}
