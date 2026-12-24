# SWYNEX — Task 3: Persist Records in Database

A database-backed Java application for a simulated warehouse management system that reads stock movement records from CSV, validates constraints, and persists them to SQLite using JDBC prepared statements and explicit transactions.

## Features
- **Prepared statements**: Safely inserts movement logs (`stock_movements`) and upserts SKU balances (`stock_balances`).
- **Transaction safety**: Uses `setAutoCommit(false)`, `commit()`, and `rollback()` to ensure atomic batch persistence.
- **Constraint validation**: Rejects missing/empty inputs, invalid directions, non-positive quantities, and outbound movements that would cause negative stock balances.

## Tech Stack
- Java 17
- Maven
- SQLite (`sqlite-jdbc`)

## Project Structure
- `data/practice-data.csv` — Supplied input dataset (24 records, 5 fields)
- `data/data-dictionary.csv` — Field definitions
- `data/validation-results.csv` — Test evidence (`T01` Normal, `T02` Empty/Missing, `T03` Constraint violation)
- `db/schema.sql` — Database schema definitions
- `src/main/java/com/swynex/warehouse/` — Application source code

## Validation Summary
| test_id | test_case | expected | observed | pass_fail |
| :--- | :--- | :--- | :--- | :--- |
| T01 | Normal input | 24 records committed; non-negative balances | 24 rows persisted and committed | PASS |
| T02 | Missing or empty input | Reject with clear error; 0 rows persisted | `IllegalArgumentException` thrown; DB unchanged | PASS |
| T03 | Constraint violation | Roll back entire batch on negative balance | `SQLException` thrown; transaction rolled back | PASS |

## Assumptions & Limitations
- Uses synthetic practice data from `practice-data.csv` without timestamps or real production credentials.
- SQLite is used for local reproducibility; the JDBC URL and driver can be swapped for PostgreSQL or MySQL if needed.
