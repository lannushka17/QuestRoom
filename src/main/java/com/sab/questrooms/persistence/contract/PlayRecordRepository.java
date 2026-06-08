package com.sab.questrooms.persistence.contract;

import com.sab.questrooms.persistence.dto.PlayRankingRow;
import com.sab.questrooms.persistence.entity.PlayRecord;
import java.util.List;
import java.util.Optional;

public interface PlayRecordRepository {
    Optional<PlayRecord> findByBookingId(int bookingId);

    PlayRecord save(PlayRecord v);

    List<PlayRankingRow> findRankingRows();
}
