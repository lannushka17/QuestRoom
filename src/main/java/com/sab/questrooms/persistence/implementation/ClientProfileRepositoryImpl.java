package com.sab.questrooms.persistence.implementation;

import com.sab.questrooms.persistence.contract.ClientProfileRepository;
import com.sab.questrooms.persistence.entity.ClientProfile;
import com.sab.questrooms.persistence.utility.PersistenceConfig;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ClientProfileRepositoryImpl implements ClientProfileRepository {

    @Override
    public Optional<ClientProfile> findByEmailIgnoreCase(String email) {
        String sql = "SELECT id, name, email, phone FROM client_profiles WHERE lower(email)=lower(?)";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email.trim());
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
    public Optional<ClientProfile> findById(int id) {
        String sql = "SELECT id, name, email, phone FROM client_profiles WHERE id=?";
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
    public List<ClientProfile> findAllOrderByName() {
        List<ClientProfile> list = new ArrayList<>();
        String sql = "SELECT id, name, email, phone FROM client_profiles ORDER BY name COLLATE NOCASE";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql);
                var rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }

    @Override
    public ClientProfile save(ClientProfile g) {
        if (g.getId() == 0) {
            return insert(g);
        }
        return update(g);
    }

    @Override
    public void deleteById(int id) {
        String sql = "DELETE FROM client_profiles WHERE id=?";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public int countActiveBookingsForGuest(int clientId) {
        String sql = "SELECT COUNT(*) FROM bookings WHERE client_id=? AND status='CONFIRMED'";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            var rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private ClientProfile insert(ClientProfile g) {
        String sql = "INSERT INTO client_profiles(name, email, phone) VALUES(?,?,?)";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, g.getName());
            ps.setString(2, g.getEmail());
            ps.setString(3, g.getPhone());
            ps.executeUpdate();
            var gk = ps.getGeneratedKeys();
            if (gk.next()) {
                return g.toBuilder().id(gk.getInt(1)).build();
            }
            throw new RuntimeException("No generated id");
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private ClientProfile update(ClientProfile g) {
        String sql = "UPDATE client_profiles SET name=?, email=?, phone=? WHERE id=?";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, g.getName());
            ps.setString(2, g.getEmail());
            ps.setString(3, g.getPhone());
            ps.setInt(4, g.getId());
            ps.executeUpdate();
            return g;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private ClientProfile map(ResultSet rs) throws SQLException {
        return ClientProfile.builder()
                .id(rs.getInt("id"))
                .name(rs.getString("name"))
                .email(rs.getString("email"))
                .phone(rs.getString("phone"))
                .build();
    }
}
