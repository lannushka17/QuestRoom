package com.sab.questrooms.persistence.contract;

import com.sab.questrooms.persistence.entity.MerchandiseItem;
import java.util.List;
import java.util.Optional;

public interface MerchandiseRepository {
    List<MerchandiseItem> findAll();

    Optional<MerchandiseItem> findById(int id);

    MerchandiseItem save(MerchandiseItem w);
}
