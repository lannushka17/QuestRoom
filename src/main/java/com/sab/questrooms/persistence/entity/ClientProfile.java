package com.sab.questrooms.persistence.entity;

import lombok.Builder;
import lombok.Data;

@Data
@Builder(toBuilder = true)
public class ClientProfile {
    int id;
    String name;
    String email;
    String phone;
}
