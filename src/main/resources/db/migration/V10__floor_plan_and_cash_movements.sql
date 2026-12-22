-- BO-06 floor plan: a branch's tables are grouped into dining areas (halls: Main Hall, Terrace...)
-- and placed on a grid so the POS can show the room as it really is.

create table dining_area (
    id          uuid primary key,
    tenant_id   uuid not null references tenant(id),
    branch_id   uuid not null references branch(id),
    name        varchar(80) not null,
    sort_order  integer not null default 0,
    grid_width  integer not null default 12 check (grid_width between 4 and 40),
    grid_height integer not null default 8 check (grid_height between 4 and 40),
    version     bigint not null default 0,
    created_at  timestamptz not null default now(),
    updated_at  timestamptz not null default now()
);
create index idx_dining_area_tenant on dining_area(tenant_id);
create unique index uq_dining_area_branch_name on dining_area(branch_id, lower(name));

alter table restaurant_table add column area_id uuid references dining_area(id);
alter table restaurant_table add column shape varchar(20) not null default 'SQUARE'
    check (shape in ('SQUARE', 'ROUND', 'RECTANGLE'));
alter table restaurant_table add column pos_x integer not null default 0 check (pos_x >= 0);
alter table restaurant_table add column pos_y integer not null default 0 check (pos_y >= 0);
alter table restaurant_table add column width integer not null default 2 check (width between 1 and 8);
alter table restaurant_table add column height integer not null default 2 check (height between 1 and 8);
alter table restaurant_table add column sort_order integer not null default 0;
alter table restaurant_table add column active boolean not null default true;
alter table restaurant_table add column reservation_note varchar(100);

-- Removed tables stay (old orders point at them) but no longer block their name.
alter table restaurant_table drop constraint if exists restaurant_table_branch_id_name_key;
create unique index uq_restaurant_table_branch_name_active on restaurant_table(branch_id, lower(name)) where active;
create index idx_restaurant_table_area on restaurant_table(area_id);

-- Existing tables: one default "Main Hall" per branch that has tables, laid out 6 per row.
insert into dining_area (id, tenant_id, branch_id, name, grid_width, grid_height)
select gen_random_uuid(), t.tenant_id, t.branch_id, 'Main Hall', 12,
       greatest(8, (((count(*) - 1) / 6) + 1) * 2)::int
from restaurant_table t
group by t.tenant_id, t.branch_id;

with numbered as (
    select t.id, a.id as area_id,
           row_number() over (partition by t.branch_id order by t.name) - 1 as n
    from restaurant_table t
    join dining_area a on a.branch_id = t.branch_id
)
update restaurant_table t
set area_id = numbered.area_id,
    pos_x = (numbered.n % 6) * 2,
    pos_y = (numbered.n / 6) * 2,
    sort_order = numbered.n
from numbered
where numbered.id = t.id;

-- POS-10: cash put into / taken out of the drawer during a shift (change top-up, supplier paid...).
create table shift_cash_movement (
    id           uuid primary key,
    tenant_id    uuid not null references tenant(id),
    shift_id     uuid not null references shift(id),
    movement_type varchar(10) not null check (movement_type in ('IN', 'OUT')),
    amount_minor bigint not null check (amount_minor > 0),
    reason       varchar(200) not null,
    created_by   uuid not null references app_user(id),
    version      bigint not null default 0,
    created_at   timestamptz not null default now(),
    updated_at   timestamptz not null default now()
);
create index idx_shift_cash_movement_tenant on shift_cash_movement(tenant_id);
create index idx_shift_cash_movement_shift on shift_cash_movement(shift_id);
