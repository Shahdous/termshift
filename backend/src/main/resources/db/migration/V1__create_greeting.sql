-- First migration: a one-row table that /api/hello reads, to prove Flyway ran.
-- The real schema arrives in V2; that migration can drop this table.
CREATE TABLE greeting (
    id      INT PRIMARY KEY,
    message TEXT NOT NULL
);

INSERT INTO greeting (id, message) VALUES (1, 'Hello from TermShift');
