package com.swynex.warehouse;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class MovementPersister {

    private static final Set<String> VALID_DIRECTIONS = Set.of("in", "out");
    private static final Set<String> VALID_WAREHOUSES = Set.of("WH-A", "WH-B");

    public record MovementRecord(
            String movementId,
            String sku,
            String direction,
            int quantity,
            String warehouse
    ) {}

    private static final String CREATE_TABLE_SQL = """
            CREATE TABLE IF NOT EXISTS warehouse_movements (
                movement_id TEXT PRIMARY KEY,
                sku TEXT NOT NULL,
                direction TEXT NOT NULL CHECK (direction IN ('in', 'out')),
                quantity INTEGER NOT NULL CHECK (quantity > 0),
                warehouse TEXT NOT NULL CHECK (warehouse IN ('WH-A', 'WH-B'))
            )
            """;

    private static final String INSERT_SQL = """
            INSERT INTO warehouse_movements (movement_id, sku, direction, quantity, warehouse)
            VALUES (?, ?, ?, ?, ?)
            """;

    public static void main(String[] args) {
        String jdbcUrl = args.length > 0 ? args[0] : "jdbc:sqlite:warehouse.db";
        String csvPath = args.length > 1 ? args[1] : "data/practice-data.csv";

        try (Connection conn = DriverManager.getConnection(jdbcUrl)) {
            initSchema(conn);
            List<MovementRecord> records = readCsv(csvPath);
            int inserted = persistBatch(conn, records);
            System.out.println("Persisted rows: " + inserted + " | DB total: " + countRows(conn));
        } catch (Exception e) {
            System.err.println("Persistence failed: " + e.getMessage());
            System.exit(1);
        }
    }

    public static void initSchema(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(CREATE_TABLE_SQL);
        }
    }

    public static List<MovementRecord> readCsv(String csvPath) throws IOException {
        List<MovementRecord> records = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(csvPath))) {
            String header = br.readLine();
            if (header == null || header.isBlank()) {
                throw new IllegalArgumentException("CSV file is empty or missing header.");
            }
            String line;
            int lineNum = 1;
            while ((line = br.readLine()) != null) {
                lineNum++;
                if (line.isBlank()) continue;
                String[] parts = line.split(",", -1);
                if (parts.length != 5) {
                    throw new IllegalArgumentException("Invalid column count at line " + lineNum);
                }
                String movementId = parts[0].trim();
                String sku = parts[1].trim();
                String direction = parts[2].trim();
                int quantity;
                try {
                    quantity = Integer.parseInt(parts[3].trim());
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("Non-integer quantity at line " + lineNum);
                }
                String warehouse = parts[4].trim();
                validate(movementId, sku, direction, quantity, warehouse, lineNum);
                records.add(new MovementRecord(movementId, sku, direction, quantity, warehouse));
            }
        }
        if (records.isEmpty()) {
            throw new IllegalArgumentException("No movement records found in input.");
        }
        return records;
    }

    private static void validate(String movementId, String sku, String direction, int quantity, String warehouse, int lineNum) {
        if (movementId.isEmpty() || sku.isEmpty()) {
            throw new IllegalArgumentException("Missing movement_id or sku at line " + lineNum);
        }
        if (!VALID_DIRECTIONS.contains(direction)) {
            throw new IllegalArgumentException("Invalid direction '" + direction + "' at line " + lineNum);
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be > 0 at line " + lineNum);
        }
        if (!VALID_WAREHOUSES.contains(warehouse)) {
            throw new IllegalArgumentException("Invalid warehouse '" + warehouse + "' at line " + lineNum);
        }
    }

    public static int persistBatch(Connection conn, List<MovementRecord> records) throws SQLException {
        if (records == null || records.isEmpty()) {
            throw new IllegalArgumentException("Cannot persist empty record list.");
        }
        boolean previousAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try (PreparedStatement ps = conn.prepareStatement(INSERT_SQL)) {
            for (MovementRecord r : records) {
                ps.setString(1, r.movementId());
                ps.setString(2, r.sku());
                ps.setString(3, r.direction());
                ps.setInt(4, r.quantity());
                ps.setString(5, r.warehouse());
                ps.addBatch();
            }
            int[] results = ps.executeBatch();
            conn.commit();
            int count = 0;
            for (int n : results) {
                count += (n >= 0 ? n : 1);
            }
            return count;
        } catch (SQLException | RuntimeException ex) {
            try {
                conn.rollback();
            } catch (SQLException rollbackEx) {
                ex.addSuppressed(rollbackEx);
            }
            throw ex;
        } finally {
            conn.setAutoCommit(previousAutoCommit);
        }
    }

    public static int countRows(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM warehouse_movements")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
