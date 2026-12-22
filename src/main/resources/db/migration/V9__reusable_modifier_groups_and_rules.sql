-- Reusable modifier groups: a group is no longer owned by one product. Products attach groups
-- through product_modifier_group, which can override the group's selection limits; per-product
-- option prices/availability live in product_modifier_option_override; selection rules
-- (mutual exclusion / dependency between options) live in modifier_rule.

create table product_modifier_group (
    id                  uuid primary key,
    tenant_id           uuid not null references tenant(id),
    menu_version_id     uuid not null references menu_version(id),
    product_id          uuid not null references product(id),
    modifier_group_id   uuid not null references modifier_group(id),
    sort_order          integer not null default 0,
    min_select_override integer,
    max_select_override integer,
    required_override   boolean,
    version             bigint not null default 0,
    created_at          timestamptz not null default now(),
    updated_at          timestamptz not null default now(),
    unique (product_id, modifier_group_id),
    check (min_select_override is null or min_select_override >= 0),
    check (max_select_override is null or max_select_override >= 1)
);
create index idx_pmg_tenant on product_modifier_group(tenant_id);
create index idx_pmg_version on product_modifier_group(menu_version_id);
create index idx_pmg_group on product_modifier_group(modifier_group_id);

create table product_modifier_option_override (
    id                        uuid primary key,
    tenant_id                 uuid not null references tenant(id),
    product_modifier_group_id uuid not null references product_modifier_group(id),
    modifier_option_id        uuid not null references modifier_option(id),
    price_delta_minor         bigint,
    enabled                   boolean not null default true,
    version                   bigint not null default 0,
    created_at                timestamptz not null default now(),
    updated_at                timestamptz not null default now(),
    unique (product_modifier_group_id, modifier_option_id)
);
create index idx_pmoo_tenant on product_modifier_option_override(tenant_id);
create index idx_pmoo_link on product_modifier_option_override(product_modifier_group_id);

-- EXCLUDES is symmetric (the two options can never be selected together);
-- REQUIRES is directional (option_id can only be selected when target_option_id is).
-- product_id null = applies wherever the option's group is used; set = that product only.
create table modifier_rule (
    id                uuid primary key,
    tenant_id         uuid not null references tenant(id),
    menu_version_id   uuid not null references menu_version(id),
    product_id        uuid references product(id),
    rule_type         varchar(20) not null,
    option_id         uuid not null references modifier_option(id),
    target_option_id  uuid not null references modifier_option(id),
    version           bigint not null default 0,
    created_at        timestamptz not null default now(),
    updated_at        timestamptz not null default now(),
    check (rule_type in ('EXCLUDES', 'REQUIRES')),
    check (option_id <> target_option_id)
);
create index idx_modifier_rule_tenant on modifier_rule(tenant_id);
create index idx_modifier_rule_version on modifier_rule(menu_version_id);
create index idx_modifier_rule_product on modifier_rule(product_id);

-- Existing groups were product-owned: turn each ownership into a link, then drop the column.
insert into product_modifier_group (id, tenant_id, menu_version_id, product_id, modifier_group_id, sort_order)
select gen_random_uuid(), g.tenant_id, g.menu_version_id, g.product_id, g.id, g.sort_order
from modifier_group g
where g.product_id is not null;

drop index if exists idx_modifier_group_product;
alter table modifier_group drop column product_id;
create index idx_modifier_group_version on modifier_group(menu_version_id);
