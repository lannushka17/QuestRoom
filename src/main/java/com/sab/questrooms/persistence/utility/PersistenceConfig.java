package com.sab.questrooms.persistence.utility;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Локальна БД SQLite {@code questrooms.db}: квест-центри, кімнати, слоти ігор, клієнти, бронювання,
 * записи проходжень (час + стек підказок), товари мерчу, користувачі.
 */
public final class PersistenceConfig {

    private static final HikariDataSource DS;

    static {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:sqlite:" + resolveDbPath());
        config.addDataSourceProperty("cachePrepStmts", "true");
        DS = new HikariDataSource(config);
    }

    private PersistenceConfig() {}

    private static String resolveDbPath() {
        String userHome = System.getProperty("user.home", ".");
        File appDir = new File(userHome, ".questrooms");
        if (!appDir.exists()) {
            appDir.mkdirs();
        }
        File primary = new File(appDir, "questrooms.db");
        File parent = primary.getParentFile();
        if (parent != null && (parent.exists() || parent.mkdirs())) {
            return primary.getAbsolutePath();
        }

        String[] candidates = {"./resources/questrooms.db", "src/main/resources/questrooms.db", "./questrooms.db"};
        for (String path : candidates) {
            File f = new File(path);
            File p = f.getParentFile();
            if (p != null && p.exists()) {
                return path;
            }
        }
        return "./questrooms.db";
    }

    public static Connection getConnection() throws SQLException {
        return DS.getConnection();
    }

    public static void initSchema() {
        try (Connection con = getConnection();
                Statement st = con.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");

            st.execute(
                    "CREATE TABLE IF NOT EXISTS app_users ("
                            + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                            + "username TEXT NOT NULL UNIQUE,"
                            + "password_hash TEXT NOT NULL,"
                            + "role TEXT NOT NULL,"
                            + "full_name TEXT)");

            st.execute(
                    "CREATE TABLE IF NOT EXISTS quest_centers ("
                            + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                            + "name TEXT NOT NULL)");

            st.execute(
                    "CREATE TABLE IF NOT EXISTS quest_rooms ("
                            + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                            + "center_id INTEGER NOT NULL,"
                            + "title TEXT NOT NULL,"
                            + "description TEXT,"
                            + "duration_minutes INTEGER NOT NULL DEFAULT 60,"
                            + "default_max_players INTEGER NOT NULL DEFAULT 6,"
                            + "image_path TEXT,"
                            + "active INTEGER NOT NULL DEFAULT 1,"
                            + "FOREIGN KEY(center_id) REFERENCES quest_centers(id))");
            st.execute("CREATE INDEX IF NOT EXISTS idx_quest_rooms_center ON quest_rooms(center_id)");

            st.execute(
                    "CREATE TABLE IF NOT EXISTS game_slots ("
                            + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                            + "room_id INTEGER NOT NULL,"
                            + "start_time TEXT NOT NULL,"
                            + "capacity INTEGER NOT NULL,"
                            + "status TEXT NOT NULL DEFAULT 'SCHEDULED',"
                            + "FOREIGN KEY(room_id) REFERENCES quest_rooms(id))");
            st.execute("CREATE INDEX IF NOT EXISTS idx_game_slots_room ON game_slots(room_id)");

            st.execute(
                    "CREATE TABLE IF NOT EXISTS client_profiles ("
                            + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                            + "name TEXT NOT NULL,"
                            + "email TEXT NOT NULL,"
                            + "phone TEXT NOT NULL)");
            st.execute("CREATE INDEX IF NOT EXISTS idx_client_email ON client_profiles(email)");

            st.execute(
                    "CREATE TABLE IF NOT EXISTS bookings ("
                            + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                            + "slot_id INTEGER NOT NULL,"
                            + "client_id INTEGER NOT NULL,"
                            + "party_size INTEGER NOT NULL,"
                            + "status TEXT NOT NULL DEFAULT 'CONFIRMED',"
                            + "created_at TEXT NOT NULL,"
                            + "FOREIGN KEY(slot_id) REFERENCES game_slots(id),"
                            + "FOREIGN KEY(client_id) REFERENCES client_profiles(id))");
            st.execute("CREATE INDEX IF NOT EXISTS idx_bookings_slot ON bookings(slot_id)");

            st.execute(
                    "CREATE TABLE IF NOT EXISTS play_records ("
                            + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                            + "booking_id INTEGER NOT NULL UNIQUE,"
                            + "attended_count INTEGER NOT NULL,"
                            + "notes TEXT,"
                            + "status TEXT NOT NULL,"
                            + "completion_time_seconds INTEGER,"
                            + "hints_stack TEXT,"
                            + "FOREIGN KEY(booking_id) REFERENCES bookings(id))");

            st.execute(
                    "CREATE TABLE IF NOT EXISTS merchandise_items ("
                            + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                            + "center_id INTEGER NOT NULL,"
                            + "name TEXT NOT NULL,"
                            + "category TEXT,"
                            + "price REAL NOT NULL,"
                            + "stock_units INTEGER NOT NULL DEFAULT 0,"
                            + "image_path TEXT,"
                            + "active INTEGER NOT NULL DEFAULT 1,"
                            + "FOREIGN KEY(center_id) REFERENCES quest_centers(id))");
            st.execute("CREATE INDEX IF NOT EXISTS idx_merch_center ON merchandise_items(center_id)");

            migratePlayRecords(st);

            seedIfEmpty(con);
            seedDefaultAdminIfMissing(con);
        } catch (SQLException e) {
            throw new RuntimeException("Не вдалося ініціалізувати базу даних questrooms", e);
        }
    }

    private static void migratePlayRecords(Statement st) throws SQLException {
        try {
            st.execute("ALTER TABLE play_records ADD COLUMN completion_time_seconds INTEGER");
        } catch (SQLException ignored) {
            // column already exists
        }
        try {
            st.execute("ALTER TABLE play_records ADD COLUMN hints_stack TEXT");
        } catch (SQLException ignored) {
            // column already exists
        }
    }

    private static void seedDefaultAdminIfMissing(Connection con) throws SQLException {
        try (PreparedStatement chk = con.prepareStatement(
                "SELECT 1 FROM app_users WHERE lower(username)=lower(?)")) {
            chk.setString(1, "admin");
            try (var rs = chk.executeQuery()) {
                if (rs.next()) {
                    return;
                }
            }
        }
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO app_users(username, password_hash, role, full_name) VALUES(?,?,?,?)")) {
            ps.setString(1, "admin");
            ps.setString(2, PasswordUtil.sha256("admin123"));
            ps.setString(3, "ADMIN");
            ps.setString(4, "Адміністратор системи");
            ps.executeUpdate();
        }
    }

    private static void seedIfEmpty(Connection con) throws SQLException {
        try (var chk = con.createStatement();
                var rs = chk.executeQuery("SELECT COUNT(*) FROM quest_centers")) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }

        try (Statement st = con.createStatement()) {
            st.executeUpdate("INSERT INTO quest_centers(name) VALUES ('Квест-центр «Лабіринт»')");

            st.executeUpdate(
                    "INSERT INTO quest_rooms(center_id, title, description, duration_minutes, default_max_players, active) "
                            + "VALUES (1, 'Таємниця старого особняка', 'Хорор-квест для команди 2–6 осіб. Рівень складності: середній.', 60, 6, 1)");

            st.executeUpdate(
                    "INSERT INTO game_slots(room_id, start_time, capacity, status) "
                            + "VALUES (1, '2026-06-15T18:00:00', 6, 'SCHEDULED')");
            st.executeUpdate(
                    "INSERT INTO game_slots(room_id, start_time, capacity, status) "
                            + "VALUES (1, '2026-06-22T20:00:00', 6, 'SCHEDULED')");

            st.executeUpdate(
                    "INSERT INTO merchandise_items(center_id, name, category, price, stock_units, active) "
                            + "VALUES (1, 'Футболка «Лабіринт»', 'Одяг', 450.0, 35, 1)");
            st.executeUpdate(
                    "INSERT INTO merchandise_items(center_id, name, category, price, stock_units, active) "
                            + "VALUES (1, 'Набір фото на пам''ять', 'Послуги', 120.0, 200, 1)");
        }
    }
}
