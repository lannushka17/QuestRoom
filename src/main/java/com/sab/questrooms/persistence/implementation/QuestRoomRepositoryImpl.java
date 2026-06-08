package com.sab.questrooms.persistence.implementation;

import com.sab.questrooms.persistence.contract.QuestRoomRepository;
import com.sab.questrooms.persistence.entity.QuestRoom;
import com.sab.questrooms.persistence.utility.PersistenceConfig;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class QuestRoomRepositoryImpl implements QuestRoomRepository {

    @Override
    public List<QuestRoom> findAll() {
        return loadWhere(null);
    }

    @Override
    public List<QuestRoom> findAllActive() {
        return loadWhere("WHERE active=1");
    }

    private List<QuestRoom> loadWhere(String clause) {
        List<QuestRoom> list = new ArrayList<>();
        String sql = "SELECT id, center_id, title, description, duration_minutes, default_max_players, image_path, active FROM quest_rooms "
                + (clause != null ? clause + " " : "")
                + "ORDER BY title";
        try (var con = PersistenceConfig.getConnection();
                var st = con.createStatement();
                var rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }

    @Override
    public Optional<QuestRoom> findById(int id) {
        String sql =
                "SELECT id, center_id, title, description, duration_minutes, default_max_players, image_path, active FROM quest_rooms WHERE id=?";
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
    public QuestRoom save(QuestRoom p) {
        if (p.getId() == 0) {
            return insert(p);
        }
        return update(p);
    }

    @Override
    public void setActive(int id, boolean active) {
        String sql = "UPDATE quest_rooms SET active=? WHERE id=?";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private QuestRoom insert(QuestRoom p) {
        String sql = "INSERT INTO quest_rooms(center_id, title, description, duration_minutes, default_max_players, image_path, active) "
                + "VALUES(?,?,?,?,?,?,?)";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getCenterId());
            ps.setString(2, p.getTitle());
            ps.setString(3, p.getDescription());
            ps.setInt(4, p.getDurationMinutes());
            ps.setInt(5, p.getDefaultMaxPlayers());
            ps.setString(6, p.getImagePath());
            ps.setInt(7, p.isActive() ? 1 : 0);
            ps.executeUpdate();
            var gk = ps.getGeneratedKeys();
            if (gk.next()) {
                return p.toBuilder().id(gk.getInt(1)).build();
            }
            throw new RuntimeException("No generated id");
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private QuestRoom update(QuestRoom p) {
        String sql = "UPDATE quest_rooms SET center_id=?, title=?, description=?, duration_minutes=?, default_max_players=?, image_path=?, active=? "
                + "WHERE id=?";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, p.getCenterId());
            ps.setString(2, p.getTitle());
            ps.setString(3, p.getDescription());
            ps.setInt(4, p.getDurationMinutes());
            ps.setInt(5, p.getDefaultMaxPlayers());
            ps.setString(6, p.getImagePath());
            ps.setInt(7, p.isActive() ? 1 : 0);
            ps.setInt(8, p.getId());
            ps.executeUpdate();
            return p;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private QuestRoom map(ResultSet rs) throws SQLException {
        return QuestRoom.builder()
                .id(rs.getInt("id"))
                .centerId(rs.getInt("center_id"))
                .title(rs.getString("title"))
                .description(rs.getString("description"))
                .durationMinutes(rs.getInt("duration_minutes"))
                .defaultMaxPlayers(rs.getInt("default_max_players"))
                .imagePath(rs.getString("image_path"))
                .active(rs.getInt("active") == 1)
                .build();
    }
}
