package com.sab.questrooms.persistence.contract;

import com.sab.questrooms.persistence.entity.QuestCenter;
import java.util.List;

public interface QuestCenterRepository {
    List<QuestCenter> findAll();
}
