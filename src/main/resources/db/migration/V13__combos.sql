-- Combos / menus ("2 Pizzas + 1 Coke", "Menú Durum: durum + patatas + bebida").
-- A combo is a product (own category, branch price, channels, publish flow) whose content is a list of
-- slots; each slot is filled from existing menu products, optionally with an upcharge (e.g. beer +1.00).
alter table product add column product_type varchar(10) not null default 'ITEM' check (product_type in ('ITEM', 'COMBO'));

create table combo_slot (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    menu_version_id uuid not null references menu_version(id),
    combo_product_id uuid not null references product(id),
    name            varchar(100) not null,
    quantity        integer not null default 1 check (quantity between 1 and 20),
    sort_order      integer not null default 0,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    version         bigint not null default 0
);
create index idx_combo_slot_product on combo_slot (combo_product_id);
create index idx_combo_slot_version on combo_slot (menu_version_id);

create table combo_slot_option (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    combo_slot_id   uuid not null references combo_slot(id) on delete cascade,
    product_id      uuid not null references product(id),
    upcharge_minor  bigint not null default 0 check (upcharge_minor >= 0),
    sort_order      integer not null default 0,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    version         bigint not null default 0,
    unique (combo_slot_id, product_id)
);
create index idx_combo_slot_option_product on combo_slot_option (product_id);

-- Order lines: the combo is one priced line; what was chosen are child lines (price 0, or the upcharge)
-- that go to their own kitchen stations.
alter table order_item add column parent_item_id uuid references order_item(id);
alter table order_item add column combo_slot_name varchar(100);
create index idx_order_item_parent on order_item (parent_item_id);
