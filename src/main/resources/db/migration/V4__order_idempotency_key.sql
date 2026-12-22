alter table orders add column idempotency_key varchar(100);

create unique index uq_orders_idempotency_key on orders(idempotency_key) where idempotency_key is not null;
