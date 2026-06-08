package com.sab.questrooms.persistence.contract;

import com.sab.questrooms.persistence.dto.BookingListRow;
import com.sab.questrooms.persistence.entity.Booking;
import java.util.List;
import java.util.Optional;

public interface BookingRepository {
    Booking save(Booking r);

    Optional<Booking> findById(int id);

    int countByFilters(String search, String statusFilter);

    List<BookingListRow> findPage(
            String search, String statusFilter, String sortColumn, boolean ascending, int offset, int limit);

    void updateStatus(int id, String status);
}
