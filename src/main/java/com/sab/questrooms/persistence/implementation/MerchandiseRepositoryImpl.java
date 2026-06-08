package com.sab.questrooms.persistence.implementation;

import com.sab.questrooms.persistence.contract.MerchandiseRepository;
import com.sab.questrooms.persistence.entity.MerchandiseItem;
import com.sab.questrooms.persistence.utility.PersistenceConfig;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MerchandiseRepositoryImpl implements MerchandiseRepository {

    @Override
    public List<MerchandiseItem> findAll() {
        List<MerchandiseItem> list = new ArrayList<>();
        String sql =
                "SELECT id, center_id, name, category, price, stock_units, image_path, active FROM merchandise_items ORDER BY name";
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
    public Optional<MerchandiseItem> findById(int id) {
        String sql =
                "SELECT id, center_id, name, category, price, stock_units, image_path, active FROM merchandise_items WHERE id=?";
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
    public MerchandiseItem save(MerchandiseItem w) {
        if (w.getId() == 0) {
            return insert(w);
        }
        return update(w);
    }

    private MerchandiseItem insert(MerchandiseItem w) {
        String sql = "INSERT INTO merchandise_items(center_id, name, category, price, stock_units, image_path, active) "
                + "VALUES(?,?,?,?,?,?,?)";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, w.getCenterId());
            ps.setString(2, w.getName());
            ps.setString(3, w.getCategory());
            ps.setDouble(4, w.getPrice());
            ps.setInt(5, w.getStockUnits());
            ps.setString(6, w.getImagePath());
            ps.setInt(7, w.isActive() ? 1 : 0);
            ps.executeUpdate();
            var gk = ps.getGeneratedKeys();
            if (gk.next()) {
                return w.toBuilder().id(gk.getInt(1)).build();
            }
            throw new RuntimeException("No generated id");
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private MerchandiseItem update(MerchandiseItem w) {
        String sql =
                "UPDATE merchandise_items SET center_id=?, name=?, category=?, price=?, stock_units=?, image_path=?, active=? "
                        + "WHERE id=?";
        try (var con = PersistenceConfig.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, w.getCenterId());
            ps.setString(2, w.getName());
            ps.setString(3, w.getCategory());
            ps.setDouble(4, w.getPrice());
            ps.setInt(5, w.getStockUnits());
            ps.setString(6, w.getImagePath());
            ps.setInt(7, w.isActive() ? 1 : 0);
            ps.setInt(8, w.getId());
            ps.executeUpdate();
            return w;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private MerchandiseItem map(ResultSet rs) throws SQLException {
        return MerchandiseItem.builder()
                .id(rs.getInt("id"))
                .centerId(rs.getInt("center_id"))
                .name(rs.getString("name"))
                .category(rs.getString("category"))
                .price(rs.getDouble("price"))
                .stockUnits(rs.getInt("stock_units"))
                .imagePath(rs.getString("image_path"))
                .active(rs.getInt("active") == 1)
                .build();
    }
}
