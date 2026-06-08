package com.sab.questrooms.persistence.entity;

import lombok.Builder;
import lombok.Data;

@Data
@Builder(toBuilder = true)
public class Booking {
    int id;
    int slotId;
    int clientId;
    int partySize;
    String status;
    String createdAt;
}
