import java.sql.*;
import java.util.Optional;

class OrderStore {
    record Order(long id, String model, String material, int grams, int totalRub) {}

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(System.getenv("DB_URL"),
                System.getenv("DB_USER"), System.getenv("DB_PASSWORD"));
    }

    void init() throws SQLException {
        try (var db = connect(); var sql = db.createStatement()) {
            sql.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS print_orders (
                        id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                        model VARCHAR(100) NOT NULL,
                        material VARCHAR(12) NOT NULL,
                        grams INTEGER NOT NULL CHECK (grams BETWEEN 1 AND 2000),
                        total_rub INTEGER NOT NULL CHECK (total_rub >= 0)
                    )
                    """);
        }
    }

    Order save(String model, String material, int grams, int total) throws SQLException {
        String query = "INSERT INTO print_orders(model,material,grams,total_rub) VALUES (?,?,?,?) RETURNING id";
        try (var db = connect(); var sql = db.prepareStatement(query)) {
            sql.setString(1, model);
            sql.setString(2, material);
            sql.setInt(3, grams);
            sql.setInt(4, total);
            try (var rows = sql.executeQuery()) {
                rows.next();
                return new Order(rows.getLong("id"), model, material, grams, total);
            }
        }
    }

    Optional<Order> find(long id) throws SQLException {
        try (var db = connect(); var sql = db.prepareStatement("SELECT * FROM print_orders WHERE id = ?")) {
            sql.setLong(1, id);
            try (var rows = sql.executeQuery()) {
                if (!rows.next()) return Optional.empty();
                return Optional.of(new Order(id, rows.getString("model"), rows.getString("material"),
                        rows.getInt("grams"), rows.getInt("total_rub")));
            }
        }
    }
}
