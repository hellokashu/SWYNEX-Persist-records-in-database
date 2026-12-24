# SWYNEX Task 03 — Persist Records in Database

## Overview
Java/JDBC database-backed persistence implementation for the simulated warehouse management project (`warehouse_movements`). Uses `PreparedStatement` batching and explicit transactions (`setAutoCommit(false)`, `commit()`, `rollback()`).

## Inputs & Assumptions
- Supplied input: `data/practice-data.csv` (24 records, 5 fields: `movement_id`, `sku`, `direction`, `quantity`, `warehouse`).
- Schema constraints: `movement_id` is `TEXT PRIMARY KEY`; `direction` in `('in', 'out')`; `quantity > 0`; `warehouse` in `('WH-A', 'WH-B')`.
- Missing or invalid values are rejected rather than silently imputed.
- Synthetic sandbox DB only; no credentials or production data.

## Setup & Run (Java 17 + Maven)
```bash
mvn -q compile exec:java -Dexec.mainClass="com.swynex.warehouse.MovementPersister" -Dexec.args="jdbc:sqlite:warehouse.db data/practice-data.csv"
```

## Validation Evidence
See `data/validation-results.csv` (T01 normal batch, T02 empty input rejection, T03 constraint violation rollback).

## Limitations
- Simulated SQLite schema does not model multi-warehouse stock balances or audit timestamps.
- Assumes CSV rows do not contain quoted commas.
