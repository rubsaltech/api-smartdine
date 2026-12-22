-- Back Office portal: tenant-level settings (general, taxes, payments, branding, public site),
-- per-branch online-ordering settings and photo, ingredient stock fields, and indexes for reports.

alter table tenant add column settings jsonb not null default '{}';

alter table branch add column online_settings jsonb not null default '{}';
alter table branch add column image_url varchar(1000);

alter table ingredient add column reorder_level numeric(12,3) not null default 0;
alter table ingredient add column cost_per_unit_minor bigint;
alter table ingredient add column active boolean not null default true;

create index if not exists idx_orders_tenant_business_date on orders(tenant_id, business_date);
create index if not exists idx_audit_event_tenant_created on audit_event(tenant_id, created_at desc);
