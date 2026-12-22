-- Tax asked when adding a product: its rate and whether the price already includes it.
ALTER TABLE product ADD COLUMN tax_rate_bps integer CHECK (tax_rate_bps IS NULL OR tax_rate_bps BETWEEN 0 AND 10000);
ALTER TABLE product ADD COLUMN tax_inclusive boolean NOT NULL DEFAULT false;

-- Existing products: take the rate their branches already use (most common one).
UPDATE product p SET tax_rate_bps = s.rate
FROM (SELECT product_id, mode() WITHIN GROUP (ORDER BY tax_rate_bps) AS rate
      FROM product_branch_setting GROUP BY product_id) s
WHERE s.product_id = p.id;

-- Each order line remembers how its price was meant, so later edits don't change old orders.
ALTER TABLE order_item ADD COLUMN tax_inclusive boolean NOT NULL DEFAULT false;
