package com.sab.questrooms.persistence.implementation;

import com.sab.questrooms.persistence.contract.PlayRecordRepository;
import com.sab.questrooms.persistence.dto.PlayRankingRow;
import com.sab.questrooms.persistence.entity.PlayRecord;
import com.sab.questrooms.persistence.utility.PersistenceConfig;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PlayRecordRepositoryImpl implements PlayRecordRepository {

    @Override
    public Optional<PlayRecord> findByBookingId(int bookingId) {
        String sql =
                "SELECT id, booking_id, attended_count, notes, status, completion_time_seconds, hints_stack "
                        + "FROM play_records WHERE booking_id=?";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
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
    public PlayRecord save(PlayRecord v) {
        if (v.getId() == 0) {
            return insert(v);
        }
        return update(v);
    }

    @Override
    public List<PlayRankingRow> findRankingRows() {
        String sql =
                "SELECT v.booking_id, g.name AS team_name, tp.title AS room_title, ts.start_time, "
                        + "r.party_size, v.completion_time_seconds, v.hints_stack "
                        + "FROM play_records v "
                        + "JOIN bookings r ON v.booking_id = r.id "
                        + "JOIN client_profiles g ON r.client_id = g.id "
                        + "JOIN game_slots ts ON r.slot_id = ts.id "
                        + "JOIN quest_rooms tp ON ts.room_id = tp.id "
                        + "WHERE v.status = 'ATTENDED' AND v.completion_time_seconds IS NOT NULL "
                        + "ORDER BY v.completion_time_seconds ASC";
        List<PlayRankingRow> list = new ArrayList<>();
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String hints = rs.getString("hints_stack");
                int hintsCount = hints == null || hints.isBlank() ? 0 : hints.split("\u001E", -1).length;
                list.add(
                        PlayRankingRow.builder()
                                .bookingId(rs.getInt("booking_id"))
                                .teamName(rs.getString("team_name"))
                                .roomTitle(rs.getString("room_title"))
                                .slotStart(rs.getString("start_time"))
                                .partySize(rs.getInt("party_size"))
                                .completionTimeSeconds(rs.getInt("completion_time_seconds"))
                                .hintsCount(hintsCount)
                                .build());
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }

    private PlayRecord insert(PlayRecord v) {
        String sql =
                "INSERT INTO play_records(booking_id, attended_count, notes, status, completion_time_seconds, hints_stack) "
                        + "VALUES(?,?,?,?,?,?)";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, v.getBookingId());
            ps.setInt(2, v.getAttendedCount());
            ps.setString(3, v.getNotes());
            ps.setString(4, v.getStatus());
            if (v.getCompletionTimeSeconds() != null) {
                ps.setInt(5, v.getCompletionTimeSeconds());
            } else {
                ps.setNull(5, java.sql.Types.INTEGER);
            }
            ps.setString(6, v.getHintsStack());
            ps.executeUpdate();
            var gk = ps.getGeneratedKeys();
            if (gk.next()) {
                return v.toBuilder().id(gk.getInt(1)).build();
            }
            throw new RuntimeException("No generated id");
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private PlayRecord update(PlayRecord v) {
        String sql =
                "UPDATE play_records SET attended_count=?, notes=?, status=?, completion_time_seconds=?, hints_stack=? "
                        + "WHERE id=?";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, v.getAttendedCount());
            ps.setString(2, v.getNotes());
            ps.setString(3, v.getStatus());
            if (v.getCompletionTimeSeconds() != null) {
                ps.setInt(4, v.getCompletionTimeSeconds());
            } else {
                ps.setNull(4, java.sql.Types.INTEGER);
            }
            ps.setString(5, v.getHintsStack());
            ps.setInt(6, v.getId());
            ps.executeUpdate();
            return v;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private PlayRecord map(ResultSet rs) throws SQLException {
        int completion = rs.getInt("completion_time_seconds");
        return PlayRecord.builder()
                .id(rs.getInt("id"))
                .bookingId(rs.getInt("booking_id"))
                .attendedCount(rs.getInt("attended_count"))
                .notes(rs.getString("notes"))
                .status(rs.getString("status"))
                .completionTimeSeconds(rs.wasNull() ? null : completion)
                .hintsStack(rs.getString("hints_stack"))
                .build();
    }
}
