package com.sab.questrooms.persistence.dto;

import lombok.Builder;
import lombok.Value;

/** Варіант сесії в комбобоксі бронювання (підпис з туром і вільними місцями). */
@Value
@Builder
public class SlotPickOption {
    int slotId;
    String roomTitle;
    String startTime;
    int capacity;
    int freePlaces;

    @Override
    public String toString() {
        return "#"
                + slotId
                + " · "
                + roomTitle
                + " · "
                + startTime
                + " · вільно "
                + freePlaces
                + "/"
                + capacity;
    }
}
