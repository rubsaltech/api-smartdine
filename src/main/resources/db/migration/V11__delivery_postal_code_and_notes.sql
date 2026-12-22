-- Phone / counter delivery orders (POS): keep the postcode and the rider's instructions with the address,
-- so a returning caller can be filled in from their last order.
alter table delivery_details add column postal_code varchar(20);
alter table delivery_details add column notes varchar(300);
create index idx_delivery_details_branch_phone on delivery_details (branch_id, contact_phone);
