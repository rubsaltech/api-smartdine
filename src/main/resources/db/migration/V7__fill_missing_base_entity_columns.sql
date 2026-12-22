-- Every entity extends BaseEntity (id/version/created_at/updated_at); V1 missed version and/or
-- updated_at on several tables. Audited against the actual Java entities and backfilled here.

alter table user_role add column version bigint not null default 0;
alter table user_role add column updated_at timestamptz not null default now();

alter table menu_version add column version bigint not null default 0;
alter table category add column version bigint not null default 0;
alter table product add column version bigint not null default 0;
alter table product_branch_setting add column version bigint not null default 0;
alter table modifier_group add column version bigint not null default 0;
alter table modifier_option add column version bigint not null default 0;
alter table ingredient add column version bigint not null default 0;
alter table restaurant_table add column version bigint not null default 0;
alter table delivery_zone add column version bigint not null default 0;
alter table order_item add column version bigint not null default 0;
alter table payment_attempt add column version bigint not null default 0;
alter table refund add column version bigint not null default 0;
alter table kitchen_ticket add column version bigint not null default 0;
alter table print_job add column version bigint not null default 0;

alter table recipe_item add column version bigint not null default 0;
alter table recipe_item add column updated_at timestamptz not null default now();

alter table stock_movement add column version bigint not null default 0;
alter table stock_movement add column updated_at timestamptz not null default now();

alter table order_item_modifier add column version bigint not null default 0;
alter table order_item_modifier add column updated_at timestamptz not null default now();

alter table fiscal_document add column version bigint not null default 0;
alter table fiscal_document add column updated_at timestamptz not null default now();
