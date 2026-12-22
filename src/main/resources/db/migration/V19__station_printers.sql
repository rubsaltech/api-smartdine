-- Kitchen display and queue screens are replaced by printers: each station of a branch
-- (KITCHEN, GRILL, BAR, PIZZA, ...) gets its own printer for the tickets of the items it prepares.
-- A product's default_station says which station (and so which printer) its items go to.
create table station_printer (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid not null references branch(id),
    station         varchar(30) not null,
    printer_name    varchar(80) not null,
    connection_type varchar(20) not null default 'NETWORK' check (connection_type in ('NETWORK','USB','BLUETOOTH')),
    address         varchar(120),
    port            integer check (port between 1 and 65535),
    paper_width_mm  integer not null default 80 check (paper_width_mm in (58, 80)),
    copies          integer not null default 1 check (copies between 1 and 5),
    catch_all       boolean not null default false,
    enabled         boolean not null default true,
    version         bigint not null default 0,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now()
);
create index idx_station_printer_tenant on station_printer(tenant_id);
create unique index uq_station_printer_branch_station on station_printer(branch_id, station);
-- At most one printer per branch also takes items whose station has no printer of its own.
create unique index uq_station_printer_branch_catch_all on station_printer(branch_id) where catch_all;
