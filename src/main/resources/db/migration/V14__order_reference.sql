-- Short order reference customers can read out and type in ("SD-10458"), unique per business.
ALTER TABLE orders ADD COLUMN reference varchar(16);

-- Existing orders get one derived from their id (13 hex characters: collisions are practically impossible).
UPDATE orders SET reference = 'SD-' || upper(substr(replace(id::text, '-', ''), 1, 13)) WHERE reference IS NULL;

ALTER TABLE orders ALTER COLUMN reference SET NOT NULL;
CREATE UNIQUE INDEX ux_orders_tenant_reference ON orders (tenant_id, reference);
