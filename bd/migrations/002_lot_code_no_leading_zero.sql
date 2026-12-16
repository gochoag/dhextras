-- 002_lot_code_no_leading_zero.sql
-- Transitions lot code validation from zero-padded [A-Z][01-99] to natural [A-Z][1-99]
-- without leading zeros (for example A1, A4, A5, A10, B20, Z99).

-- Step 1: Temporarily accept both legacy zero-padded and natural codes while normalizing existing rows.
CREATE OR REPLACE FUNCTION is_valid_lot_array(codes TEXT[])
RETURNS BOOLEAN
LANGUAGE sql
IMMUTABLE
AS $$
  SELECT
    codes IS NOT NULL
    AND cardinality(codes) BETWEEN 1 AND 30
    AND NOT EXISTS (
      SELECT 1
      FROM unnest(codes) AS lot_code
      WHERE lot_code IS NULL OR lot_code !~ '^[A-Z](0?[1-9]|[1-9][0-9])$'
    )
    AND (SELECT count(DISTINCT lot_code) FROM unnest(codes) AS lot_code) = cardinality(codes);
$$;

-- Step 2: Strip leading zeros from any existing stored lot codes (e.g. A05 -> A5, C02 -> C2),
-- preserving order and deduplicating if both forms ever existed in the same row.
UPDATE work_entries AS we
SET lots = normalized.clean_lots,
    updated_at = NOW()
FROM (
  SELECT
    id,
    ARRAY(
      SELECT clean_code
      FROM (
        SELECT
          clean_code,
          MIN(ord) AS first_ord
        FROM (
          SELECT
            ord,
            regexp_replace(code, '^([A-Z])0([1-9])$', '\1\2') AS clean_code
          FROM unnest(work_entries.lots) WITH ORDINALITY AS t(code, ord)
        ) mapped
        GROUP BY clean_code
      ) ordered
      ORDER BY first_ord
    ) AS clean_lots
  FROM work_entries
  WHERE EXISTS (
    SELECT 1
    FROM unnest(work_entries.lots) AS raw_code
    WHERE raw_code ~ '^[A-Z]0[1-9]$'
  )
) AS normalized
WHERE we.id = normalized.id;

-- Step 3: Enforce canonical natural lot code format [A-Z][1-99] without leading zeros.
CREATE OR REPLACE FUNCTION is_valid_lot_array(codes TEXT[])
RETURNS BOOLEAN
LANGUAGE sql
IMMUTABLE
AS $$
  SELECT
    codes IS NOT NULL
    AND cardinality(codes) BETWEEN 1 AND 30
    AND NOT EXISTS (
      SELECT 1
      FROM unnest(codes) AS lot_code
      WHERE lot_code IS NULL OR lot_code !~ '^[A-Z][1-9][0-9]?$'
    )
    AND (SELECT count(DISTINCT lot_code) FROM unnest(codes) AS lot_code) = cardinality(codes);
$$;
