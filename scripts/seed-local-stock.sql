-- Run against the local AURING database after Flyway V3.
START TRANSACTION;

INSERT INTO ring_variants (model, color, ring_size, price)
WITH colors AS (
    SELECT 'brand' AS color UNION ALL SELECT 'rose' UNION ALL SELECT 'mint' UNION ALL SELECT 'sand'
), sizes AS (
    SELECT '6' AS ring_size UNION ALL SELECT '7' UNION ALL SELECT '8' UNION ALL SELECT '9'
    UNION ALL SELECT '10' UNION ALL SELECT '11' UNION ALL SELECT '12'
)
SELECT 'AURING', colors.color, sizes.ring_size, 19900.00
FROM colors CROSS JOIN sizes
WHERE TRUE
ON DUPLICATE KEY UPDATE id = ring_variants.id;

INSERT INTO rings (variant_id, serial_number, manufactured_on, factory_firmware, status)
SELECT v.id, CONCAT('AURING-DEMO-', UPPER(v.color), '-', LPAD(v.ring_size, 2, '0'), '-', stock.unit_no),
       '2026-01-01', 'demo-1.0', 'IN_STOCK'
FROM ring_variants v
CROSS JOIN (SELECT '01' AS unit_no UNION ALL SELECT '02') stock
WHERE v.model = 'AURING'
    AND v.color IN ('brand', 'rose', 'mint', 'sand')
    AND v.ring_size IN ('6', '7', '8', '9', '10', '11', '12')
ON DUPLICATE KEY UPDATE id = rings.id;

COMMIT;
