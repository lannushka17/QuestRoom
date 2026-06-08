package com.sab.questrooms.persistence.entity;

import lombok.Builder;
import lombok.Data;

@Data
@Builder(toBuilder = true)
public class MerchandiseItem {
    int id;
    int centerId;
    String name;
    String category;
    double price;
    int stockUnits;
    String imagePath;

    @Builder.Default
    boolean active = true;
}
