package com.sab.questrooms.persistence.entity;

import lombok.Builder;
import lombok.Data;

/** Користувач інформаційної системи QuestRooms. */
@Data
@Builder(toBuilder = true)
public class AppUser {
    int id;
    String username;
    String passwordHash;
    UserRole role;
    String fullName;
}
