-- OutboxEvent/AuditEvent extend BaseEntity (id/version/createdAt/updatedAt) like every other entity,
-- even though they're logically append-only - V1 omitted version/updated_at for these two tables.
alter table outbox_event add column updated_at timestamptz not null default now();
alter table outbox_event add column version bigint not null default 0;

alter table audit_event add column updated_at timestamptz not null default now();
alter table audit_event add column version bigint not null default 0;
