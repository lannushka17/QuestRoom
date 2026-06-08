package com.sab.questrooms.persistence.implementation;

import com.sab.questrooms.persistence.contract.GameSlotRepository;
import com.sab.questrooms.persistence.entity.GameSlot;
import com.sab.questrooms.persistence.utility.PersistenceConfig;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class GameSlotRepositoryImpl implements GameSlotRepository {

    @Override
    public List<GameSlot> findByProgramId(int roomId) {
        List<GameSlot> list = new ArrayList<>();
        String sql = "SELECT id, room_id, start_time, capacity, status FROM game_slots WHERE room_id=? ORDER BY start_time";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            var rs = ps.executeQuery();
            while (rs.next()) {
                list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }

    @Override
    public Optional<GameSlot> findById(int id) {
        String sql = "SELECT id, room_id, start_time, capacity, status FROM game_slots WHERE id=?";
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
    public GameSlot save(GameSlot s) {
        if (s.getId() == 0) {
            return insert(s);
        }
        return update(s);
    }

    @Override
    public int sumBookedPlayersExcludingBooking(int slotId, int excludeBookingId) {
        String sql =
                "SELECT COALESCE(SUM(party_size),0) FROM bookings WHERE slot_id=? AND status='CONFIRMED' AND id<>?";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, slotId);
            ps.setInt(2, excludeBookingId);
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
    public int sumBookedPlayers(int slotId) {
        String sql = "SELECT COALESCE(SUM(party_size),0) FROM bookings WHERE slot_id=? AND status='CONFIRMED'";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, slotId);
            var rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private GameSlot insert(GameSlot s) {
        String sql = "INSERT INTO game_slots(room_id, start_time, capacity, status) VALUES(?,?,?,?)";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, s.getRoomId());
            ps.setString(2, s.getStartTime());
            ps.setInt(3, s.getCapacity());
            ps.setString(4, s.getStatus());
            ps.executeUpdate();
            var gk = ps.getGeneratedKeys();
            if (gk.next()) {
                return s.toBuilder().id(gk.getInt(1)).build();
            }
            throw new RuntimeException("No generated id");
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private GameSlot update(GameSlot s) {
        String sql = "UPDATE game_slots SET room_id=?, start_time=?, capacity=?, status=? WHERE id=?";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, s.getRoomId());
            ps.setString(2, s.getStartTime());
            ps.setInt(3, s.getCapacity());
            ps.setString(4, s.getStatus());
            ps.setInt(5, s.getId());
            ps.executeUpdate();
            return s;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private GameSlot map(ResultSet rs) throws SQLException {
        return GameSlot.builder()
                .id(rs.getInt("id"))
                .roomId(rs.getInt("room_id"))
                .startTime(rs.getString("start_time"))
                .capacity(rs.getInt("capacity"))
                .status(rs.getString("status"))
                .build();
    }
}
