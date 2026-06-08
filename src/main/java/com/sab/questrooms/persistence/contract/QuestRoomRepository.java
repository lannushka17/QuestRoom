package com.sab.questrooms.persistence.contract;

import com.sab.questrooms.persistence.entity.QuestRoom;
import java.util.List;
import java.util.Optional;

public interface QuestRoomRepository {
    List<QuestRoom> findAll();

    List<QuestRoom> findAllActive();

    Optional<QuestRoom> findById(int id);

    QuestRoom save(QuestRoom p);

    void setActive(int id, boolean active);
}
