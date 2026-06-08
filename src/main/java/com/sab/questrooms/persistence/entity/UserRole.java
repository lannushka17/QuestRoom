package com.sab.questrooms.persistence.entity;

/** Ролі користувачів у системі управління квест-кімнатами. */
public enum UserRole {
    ADMIN("Адміністратор"),
    MANAGER("Менеджер квест-центру"),
    OPERATOR("Оператор залу");

    private final String displayName;

    UserRole(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
