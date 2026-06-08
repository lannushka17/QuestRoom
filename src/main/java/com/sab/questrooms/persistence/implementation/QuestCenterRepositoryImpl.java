package com.sab.questrooms.persistence.implementation;

import com.sab.questrooms.persistence.contract.QuestCenterRepository;
import com.sab.questrooms.persistence.entity.QuestCenter;
import com.sab.questrooms.persistence.utility.PersistenceConfig;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class QuestCenterRepositoryImpl implements QuestCenterRepository {
    @Override
    public List<QuestCenter> findAll() {
        List<QuestCenter> list = new ArrayList<>();
        try (var con = PersistenceConfig.getConnection();
                Statement st = con.createStatement();
                var rs = st.executeQuery("SELECT id, name FROM quest_centers ORDER BY id")) {
            while (rs.next()) {
                list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }

    private QuestCenter map(ResultSet rs) throws SQLException {
        return QuestCenter.builder().id(rs.getInt("id")).name(rs.getString("name")).build();
    }
}
