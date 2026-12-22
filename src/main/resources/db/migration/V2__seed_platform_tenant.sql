-- Well-known sentinel tenant row. com.rubsaltech.smartdine.tenancy.TenantIdentifierResolver#ROOT_TENANT
-- resolves to this UUID whenever no TenantContext is set (pre-authentication lookups, platform-admin
-- operations). Platform administrators' app_user rows point at it so the tenant_id FK is satisfied
-- while still being excluded from any other tenant's filtered queries.
insert into tenant (id, name, status, subscription_plan, created_at, updated_at, version)
values ('00000000-0000-0000-0000-000000000000', 'Platform', 'ACTIVE', 'N/A', now(), now(), 0);
