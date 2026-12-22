-- Dev/pilot bootstrap account so there is a way to call POST /api/tenants (platform admin
-- onboarding) before any tenant exists. Password is "ChangeMe123!" (BCrypt below) - rotate it
-- immediately in any environment beyond local dev.
insert into app_user (id, tenant_id, email, password_hash, full_name, status, created_at, updated_at, version)
values (
    '11111111-1111-1111-1111-111111111111',
    '00000000-0000-0000-0000-000000000000',
    'platform-admin@smartdine.local',
    '$2a$10$/kBGcAqHdpaua2/vtCB2a.nuChfTijolBGyqPKokAu0s2NNo5jfki',
    'Platform Administrator',
    'ACTIVE',
    now(), now(), 0
);

insert into user_role (id, tenant_id, user_id, branch_id, role, created_at)
values (
    '22222222-2222-2222-2222-222222222222',
    '00000000-0000-0000-0000-000000000000',
    '11111111-1111-1111-1111-111111111111',
    null,
    'PLATFORM_ADMIN',
    now()
);
