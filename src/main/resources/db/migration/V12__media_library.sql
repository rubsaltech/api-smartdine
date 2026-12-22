-- Image storage: uploaded pictures (menu items, branches) live in the database so every
-- server instance and every backup has them. Served publicly at /api/public/media/{id}.
create table media_asset (
    id            uuid primary key,
    tenant_id     uuid not null references tenant(id),
    file_name     varchar(255) not null,
    content_type  varchar(50)  not null check (content_type in ('image/jpeg', 'image/png', 'image/webp', 'image/gif')),
    size_bytes    integer      not null check (size_bytes > 0 and size_bytes <= 5242880),
    sha256        varchar(64)  not null,
    data          bytea        not null,
    created_by    uuid references app_user(id),
    created_at    timestamptz  not null default now(),
    updated_at    timestamptz  not null default now(),
    version       bigint       not null default 0
);
create index idx_media_asset_tenant on media_asset (tenant_id, created_at desc);
create unique index uq_media_asset_tenant_hash on media_asset (tenant_id, sha256);
