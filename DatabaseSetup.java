package JAVA_PROJECT;

import javax.swing.JOptionPane;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Membuat database/tabel otomatis dan mengisi data bus contoh bila masih kosong. */
public class DatabaseSetup {

    public static void init() {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement()) {

            st.executeUpdate("CREATE TABLE IF NOT EXISTS users ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "name VARCHAR(100) NOT NULL, "
                    + "email VARCHAR(100) NOT NULL UNIQUE, "
                    + "password VARCHAR(255) NOT NULL)");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS buses ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "bus_name VARCHAR(100) NOT NULL, "
                    + "source VARCHAR(100) NOT NULL, "
                    + "destination VARCHAR(100) NOT NULL, "
                    + "travel_date DATE NOT NULL, "
                    + "departure_time VARCHAR(10) NOT NULL, "
                    + "price DOUBLE NOT NULL, "
                    + "available_seats INT NOT NULL)");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS bookings ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "user_id INT NOT NULL, "
                    + "bus_id INT NOT NULL, "
                    + "seats INT NOT NULL, "
                    + "total_price DOUBLE NOT NULL, "
                    + "status VARCHAR(20) NOT NULL DEFAULT 'BOOKED', "
                    + "booked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            // Kolom password harus cukup panjang untuk hash SHA-256 (64 karakter)
            try {
                st.executeUpdate("ALTER TABLE users MODIFY password VARCHAR(255) NOT NULL");
            } catch (SQLException e) {
                System.err.println("Gagal memperlebar kolom password: " + e.getMessage());
            }

            try (ResultSet rs = st.executeQuery(
                    "SELECT COUNT(*) FROM users WHERE CHAR_LENGTH(password) <> 64")) {
                if (rs.next() && rs.getInt(1) > 0) {
                    System.out.println("PERINGATAN: " + rs.getInt(1)
                            + " akun lama punya format password yang salah. "
                            + "Password akun itu akan otomatis diperbarui saat login.");
                }
            }

            // Old tables from earlier projects (full_name, phone, ...) must not
            // block new accounts
            fixUsersTable(conn);
            fixBookingsTable(conn);

            seedBuses(conn);
            topUpBuses(conn);

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null,
                    "Tidak bisa terhubung ke MySQL:\n" + e.getMessage()
                            + "\n\nPastikan MySQL sudah berjalan dan username/password "
                            + "di DatabaseConnection.java benar.",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Makes an old "users" table compatible with the register/login screens:
    //  - makes sure the column "name" exists (copies it from "full_name")
    //  - makes every other required column optional, so registering a new
    //    account no longer fails with "Field 'full_name' doesn't have a default value"
    private static void fixUsersTable(Connection conn) {
        try (Statement st = conn.createStatement()) {

            Set<String> columns = new HashSet<>();
            List<String[]> info = new ArrayList<>();

            try (ResultSet rs = st.executeQuery("SHOW COLUMNS FROM users")) {
                while (rs.next()) {
                    String field = rs.getString("Field");
                    columns.add(field.toLowerCase());
                    info.add(new String[]{
                            field,
                            rs.getString("Type"),
                            rs.getString("Null"),
                            rs.getString("Key"),
                            rs.getString("Default"),
                            rs.getString("Extra")
                    });
                }
            }

            if (!columns.contains("name")) {
                st.executeUpdate("ALTER TABLE users ADD COLUMN name VARCHAR(100) NULL");
                columns.add("name");
            }

            if (columns.contains("full_name")) {
                st.executeUpdate("UPDATE users SET name = full_name "
                        + "WHERE (name IS NULL OR name = '') AND full_name IS NOT NULL");
            }

            for (String[] col : info) {
                String field = col[0];
                String lower = field.toLowerCase();

                if (lower.equals("id") || lower.equals("name")
                        || lower.equals("email") || lower.equals("password")) {
                    continue;
                }

                boolean required = "NO".equalsIgnoreCase(col[2]);
                boolean hasDefault = col[4] != null;
                boolean autoIncrement = col[5] != null
                        && col[5].toLowerCase().contains("auto_increment");
                boolean primaryKey = "PRI".equalsIgnoreCase(col[3]);

                if (required && !hasDefault && !autoIncrement && !primaryKey) {
                    st.executeUpdate("ALTER TABLE users MODIFY `" + field + "` "
                            + col[1] + " NULL");
                }
            }

        } catch (SQLException e) {
            System.err.println("Could not repair the users table: " + e.getMessage());
        }
    }

    // Makes an old "bookings" table compatible with the booking screens:
    //  - adds the columns that are missing (bus_id, seats, total_price, ...)
    //  - makes every other required old column optional
    // This fixes "Unknown column 'bus_id' in 'field list'".
    private static void fixBookingsTable(Connection conn) {
        try (Statement st = conn.createStatement()) {

            Set<String> columns = new HashSet<>();
            List<String[]> info = new ArrayList<>();

            try (ResultSet rs = st.executeQuery("SHOW COLUMNS FROM bookings")) {
                while (rs.next()) {
                    columns.add(rs.getString("Field").toLowerCase());
                    info.add(new String[]{
                            rs.getString("Field"),
                            rs.getString("Type"),
                            rs.getString("Null"),
                            rs.getString("Key"),
                            rs.getString("Default"),
                            rs.getString("Extra")
                    });
                }
            }

            String[][] needed = {
                    {"user_id", "INT NOT NULL DEFAULT 0"},
                    {"bus_id", "INT NOT NULL DEFAULT 0"},
                    {"seats", "INT NOT NULL DEFAULT 1"},
                    {"total_price", "DOUBLE NOT NULL DEFAULT 0"},
                    {"status", "VARCHAR(20) NOT NULL DEFAULT 'BOOKED'"},
                    {"booked_at", "TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP"}
            };

            for (String[] col : needed) {
                if (!columns.contains(col[0])) {
                    st.executeUpdate("ALTER TABLE bookings ADD COLUMN "
                            + col[0] + " " + col[1]);
                }
            }

            List<String> ours = Arrays.asList("id", "user_id", "bus_id", "seats",
                    "total_price", "status", "booked_at");

            for (String[] col : info) {
                String field = col[0];
                String lower = field.toLowerCase();

                // status must accept the values BOOKED and CANCELLED
                if (lower.equals("status") && !col[1].toLowerCase().startsWith("varchar")) {
                    st.executeUpdate("ALTER TABLE bookings MODIFY status "
                            + "VARCHAR(20) NOT NULL DEFAULT 'BOOKED'");
                    continue;
                }

                if (ours.contains(lower)) {
                    continue;
                }

                boolean required = "NO".equalsIgnoreCase(col[2]);
                boolean hasDefault = col[4] != null;
                boolean autoIncrement = col[5] != null
                        && col[5].toLowerCase().contains("auto_increment");
                boolean primaryKey = "PRI".equalsIgnoreCase(col[3]);

                if (required && !hasDefault && !autoIncrement && !primaryKey) {
                    st.executeUpdate("ALTER TABLE bookings MODIFY `" + field + "` "
                            + col[1] + " NULL");
                }
            }

        } catch (SQLException e) {
            System.err.println("Could not repair the bookings table: " + e.getMessage());
        }
    }

    // Routes between many Indian cities (from, to, base price in INR).
    // Every route works in both directions.
    private static final String[][] MORE_ROUTES = {
            // Gujarat
            {"Ahmedabad", "Surat", "350"}, {"Ahmedabad", "Vadodara", "250"},
            {"Ahmedabad", "Rajkot", "300"}, {"Ahmedabad", "Jamnagar", "450"},
            {"Ahmedabad", "Bhavnagar", "350"}, {"Ahmedabad", "Gandhinagar", "120"},
            {"Rajkot", "Surat", "650"}, {"Rajkot", "Vadodara", "550"},
            {"Rajkot", "Jamnagar", "220"}, {"Rajkot", "Bhavnagar", "330"},
            {"Rajkot", "Gandhinagar", "350"}, {"Surat", "Vadodara", "250"},
            // Gujarat to the rest of India
            {"Ahmedabad", "Mumbai", "700"}, {"Ahmedabad", "Pune", "900"},
            {"Ahmedabad", "Udaipur", "550"}, {"Ahmedabad", "Jodhpur", "800"},
            {"Ahmedabad", "Jaipur", "900"}, {"Ahmedabad", "Indore", "800"},
            {"Ahmedabad", "Delhi", "1500"}, {"Rajkot", "Mumbai", "1100"},
            {"Rajkot", "Pune", "1300"}, {"Rajkot", "Udaipur", "750"},
            {"Surat", "Mumbai", "430"}, {"Surat", "Pune", "650"},
            {"Surat", "Nashik", "500"}, {"Vadodara", "Mumbai", "600"},
            {"Vadodara", "Pune", "800"}, {"Vadodara", "Indore", "700"},
            // Maharashtra and Goa
            {"Mumbai", "Pune", "380"}, {"Mumbai", "Nashik", "400"},
            {"Mumbai", "Aurangabad", "650"}, {"Mumbai", "Nagpur", "1500"},
            {"Mumbai", "Goa", "1100"}, {"Pune", "Goa", "950"},
            {"Pune", "Nashik", "400"}, {"Pune", "Aurangabad", "500"},
            {"Pune", "Kolhapur", "450"}, {"Kolhapur", "Goa", "650"},
            // South India
            {"Mumbai", "Hyderabad", "1500"}, {"Mumbai", "Bengaluru", "1600"},
            {"Pune", "Hyderabad", "1300"}, {"Pune", "Bengaluru", "1400"},
            {"Bengaluru", "Hyderabad", "850"}, {"Bengaluru", "Chennai", "600"},
            {"Bengaluru", "Mysuru", "300"}, {"Bengaluru", "Kochi", "1000"},
            {"Bengaluru", "Coimbatore", "700"}, {"Bengaluru", "Goa", "1200"},
            {"Chennai", "Hyderabad", "1000"}, {"Chennai", "Coimbatore", "700"},
            {"Chennai", "Kochi", "1100"}, {"Kochi", "Coimbatore", "450"},
            {"Hyderabad", "Visakhapatnam", "1000"}, {"Hyderabad", "Nagpur", "900"},
            // North and central India
            {"Delhi", "Jaipur", "500"}, {"Delhi", "Agra", "400"},
            {"Delhi", "Chandigarh", "450"}, {"Delhi", "Amritsar", "900"},
            {"Delhi", "Lucknow", "800"}, {"Delhi", "Jodhpur", "1100"},
            {"Jaipur", "Agra", "450"}, {"Jaipur", "Udaipur", "600"},
            {"Jaipur", "Jodhpur", "500"}, {"Chandigarh", "Amritsar", "450"},
            {"Lucknow", "Agra", "550"}, {"Indore", "Bhopal", "400"},
            {"Indore", "Nagpur", "900"}, {"Bhopal", "Nagpur", "700"}
    };

    // Keeps buses available for the next 30 days on every route above
    // (new cities are added, and expired dates are replaced by new ones).
    private static void topUpBuses(Connection conn) throws SQLException {
        LocalDate today = LocalDate.now();
        LocalDate last = today.plusDays(29);

        Map<String, LocalDate> latest = new HashMap<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT source, destination, MAX(travel_date) FROM buses "
                             + "WHERE travel_date >= CURDATE() "
                             + "GROUP BY source, destination")) {
            while (rs.next()) {
                latest.put((rs.getString(1) + "|" + rs.getString(2)).toLowerCase(),
                        rs.getDate(3).toLocalDate());
            }
        }

        String[] names = {
                "Gujarat Line", "Saurashtra Travels", "City Express", "Sky Line",
                "Night Rider", "Royal Cruiser", "Express Travels", "Sunrise Express",
                "Blue Star Travels", "Green Line Tours", "Metro Cruiser", "Golden Eagle"
        };
        int[] seatChoices = {30, 36, 40, 44, 45};

        String sql = "INSERT INTO buses (bus_name, source, destination, travel_date, "
                + "departure_time, price, available_seats) VALUES (?, ?, ?, ?, ?, ?, ?)";

        Random random = new Random();
        boolean autoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int count = 0;

            for (String[] route : MORE_ROUTES) {
                double base = Double.parseDouble(route[2]);

                for (int direction = 0; direction < 2; direction++) {
                    String from = direction == 0 ? route[0] : route[1];
                    String to = direction == 0 ? route[1] : route[0];

                    LocalDate have = latest.get((from + "|" + to).toLowerCase());
                    LocalDate first = have == null ? today : have.plusDays(1);

                    for (LocalDate day = first; !day.isAfter(last); day = day.plusDays(1)) {
                        for (int k = 0; k < 3; k++) {
                            int hour = 5 + random.nextInt(18);
                            int minute = random.nextInt(4) * 15;

                            ps.setString(1, names[random.nextInt(names.length)]);
                            ps.setString(2, from);
                            ps.setString(3, to);
                            ps.setString(4, day.toString());
                            ps.setString(5, String.format("%02d:%02d", hour, minute));
                            ps.setDouble(6, Math.round(base
                                    * (0.85 + random.nextDouble() * 0.35) / 10.0) * 10.0);
                            ps.setInt(7, seatChoices[random.nextInt(seatChoices.length)]);
                            ps.addBatch();

                            if (++count % 500 == 0) {
                                ps.executeBatch();
                            }
                        }
                    }
                }
            }

            ps.executeBatch();
            conn.commit();

        } catch (SQLException ex) {
            conn.rollback();
            throw ex;
        } finally {
            conn.setAutoCommit(autoCommit);
        }
    }

    private static void seedBuses(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM buses")) {
            rs.next();
            if (rs.getInt(1) > 0) {
                return;
            }
        }

        // Data bus demo untuk kota-kota di India (harga dalam INR).
        String[][] routes = {
                {"Ahmedabad", "Mumbai", "650"},
                {"Ahmedabad", "Pune", "750"},
                {"Ahmedabad", "Vadodara", "250"},
                {"Mumbai", "Pune", "450"},
                {"Delhi", "Jaipur", "500"},
                {"Delhi", "Agra", "400"},
                {"Bengaluru", "Hyderabad", "850"},
                {"Chennai", "Bengaluru", "600"},
                {"Pune", "Goa", "950"},
                {"Surat", "Ahmedabad", "350"}
        };
        String[] busNames = {"GSRTC Demo", "Neeta Travels Demo", "VRL Travels Demo", "IntrCity Demo"};
        String[] times = {"08:00", "21:00"};

        String sql = "INSERT INTO buses (bus_name, source, destination, travel_date, "
                + "departure_time, price, available_seats) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int n = 0;
            for (String[] r : routes) {
                for (int direction = 0; direction < 2; direction++) {
                    String from = direction == 0 ? r[0] : r[1];
                    String to = direction == 0 ? r[1] : r[0];
                    for (int day = 0; day < 3; day++) {
                        for (String time : times) {
                            ps.setString(1, busNames[n++ % busNames.length]);
                            ps.setString(2, from);
                            ps.setString(3, to);
                            ps.setDate(4, Date.valueOf(LocalDate.now().plusDays(day)));
                            ps.setString(5, time);
                            ps.setDouble(6, Double.parseDouble(r[2]));
                            ps.setInt(7, 40);
                            ps.addBatch();
                        }
                    }
                }
            }
            ps.executeBatch();
        }
    }
}