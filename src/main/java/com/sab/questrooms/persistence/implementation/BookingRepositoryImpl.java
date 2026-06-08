package com.sab.questrooms.persistence.implementation;

import com.sab.questrooms.persistence.contract.BookingRepository;
import com.sab.questrooms.persistence.dto.BookingListRow;
import com.sab.questrooms.persistence.entity.Booking;
import com.sab.questrooms.persistence.utility.PersistenceConfig;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BookingRepositoryImpl implements BookingRepository {

    private static final String BASE_FROM =
            "FROM bookings r "
                    + "JOIN client_profiles g ON r.client_id = g.id "
                    + "JOIN game_slots ts ON r.slot_id = ts.id "
                    + "JOIN quest_rooms tp ON ts.room_id = tp.id "
                    + "LEFT JOIN play_records v ON v.booking_id = r.id ";

    @Override
    public Booking save(Booking r) {
        if (r.getId() == 0) {
            return insert(r);
        }
        return update(r);
    }

    @Override
    public Optional<Booking> findById(int id) {
        String sql = "SELECT id, slot_id, client_id, party_size, status, created_at FROM bookings WHERE id=?";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            var rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(map(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public int countByFilters(String search, String statusFilter) {
        String where = buildWhereClause();
        String sql = "SELECT COUNT(*) " + BASE_FROM + where;
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            bindFilterParams(ps, search, statusFilter, 1);
            var rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<BookingListRow> findPage(
            String search, String statusFilter, String sortColumn, boolean ascending, int offset, int limit) {
        String orderCol = mapSortColumn(sortColumn);
        String dir = ascending ? "ASC" : "DESC";
        String where = buildWhereClause();
        String sql = "SELECT r.id AS booking_id, g.name AS guest_name, g.email AS guest_email, "
                + "tp.title AS program_title, ts.start_time AS session_start, r.party_size, r.status AS res_status, "
                + "CASE WHEN v.id IS NULL THEN '—' ELSE (v.status || ' (' || v.attended_count "
                + "|| COALESCE(', ' || v.completion_time_seconds || 'с', '') || ')') END AS visit_info "
                + BASE_FROM
                + where
                + " ORDER BY "
                + orderCol
                + " "
                + dir
                + " LIMIT ? OFFSET ?";
        List<BookingListRow> list = new ArrayList<>();
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            int idx = bindFilterParams(ps, search, statusFilter, 1);
            ps.setInt(idx, limit);
            ps.setInt(idx + 1, offset);
            var rs = ps.executeQuery();
            while (rs.next()) {
                list.add(
                        BookingListRow.builder()
                                .bookingId(rs.getInt("booking_id"))
                                .guestName(rs.getString("guest_name"))
                                .guestEmail(rs.getString("guest_email"))
                                .roomTitle(rs.getString("program_title"))
                                .slotStart(rs.getString("session_start"))
                                .partySize(rs.getInt("party_size"))
                                .bookingStatus(rs.getString("res_status"))
                                .playInfo(rs.getString("visit_info"))
                                .build());
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }

    @Override
    public void updateStatus(int id, String status) {
        String sql = "UPDATE bookings SET status=? WHERE id=?";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private String buildWhereClause() {
        return "WHERE (? = 1 OR lower(g.name) LIKE lower(?) OR lower(g.email) LIKE lower(?) OR lower(tp.title) LIKE lower(?)) "
                + "AND (? = 1 OR r.status = ?)";
    }

    private int bindFilterParams(PreparedStatement ps, String search, String statusFilter, int startIndex)
            throws SQLException {
        String s = search == null ? "" : search.trim();
        String likePat = s.isEmpty() ? "" : "%" + s + "%";
        int searchDisabled = s.isEmpty() ? 1 : 0;

        String st = statusFilter == null || statusFilter.isBlank() || "Всі".equals(statusFilter) ? "" : statusFilter;
        int statusDisabled = st.isEmpty() ? 1 : 0;

        ps.setInt(startIndex, searchDisabled);
        ps.setString(startIndex + 1, likePat);
        ps.setString(startIndex + 2, likePat);
        ps.setString(startIndex + 3, likePat);
        ps.setInt(startIndex + 4, statusDisabled);
        ps.setString(startIndex + 5, st.isEmpty() ? "" : st);
        return startIndex + 6;
    }

    private String mapSortColumn(String sortColumn) {
        if (sortColumn == null) {
            return "ts.start_time";
        }
        return switch (sortColumn) {
            case "guest" -> "g.name";
            case "party" -> "r.party_size";
            case "status" -> "r.status";
            default -> "ts.start_time";
        };
    }

    private Booking insert(Booking r) {
        String sql = "INSERT INTO bookings(slot_id, client_id, party_size, status, created_at) VALUES(?,?,?,?,?)";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getSlotId());
            ps.setInt(2, r.getClientId());
            ps.setInt(3, r.getPartySize());
            ps.setString(4, r.getStatus());
            ps.setString(5, r.getCreatedAt());
            ps.executeUpdate();
            var gk = ps.getGeneratedKeys();
            if (gk.next()) {
                return r.toBuilder().id(gk.getInt(1)).build();
            }
            throw new RuntimeException("No generated id");
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private Booking update(Booking r) {
        String sql = "UPDATE bookings SET slot_id=?, client_id=?, party_size=?, status=?, created_at=? WHERE id=?";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, r.getSlotId());
            ps.setInt(2, r.getClientId());
            ps.setInt(3, r.getPartySize());
            ps.setString(4, r.getStatus());
            ps.setString(5, r.getCreatedAt());
            ps.setInt(6, r.getId());
            ps.executeUpdate();
            return r;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private Booking map(ResultSet rs) throws SQLException {
        return Booking.builder()
                .id(rs.getInt("id"))
                .slotId(rs.getInt("slot_id"))
                .clientId(rs.getInt("client_id"))
                .partySize(rs.getInt("party_size"))
                .status(rs.getString("status"))
                .createdAt(rs.getString("created_at"))
                .build();
    }
}
