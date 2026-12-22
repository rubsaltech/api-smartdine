-- SmartDine baseline schema.
-- IDs are application-assigned UUIDs (see BaseEntity). Money is stored as bigint minor units.
-- Every tenant-scoped table carries tenant_id for the Hibernate tenant filter (see TenantContext).

-- ===================== Platform / Org =====================

create table tenant (
    id              uuid primary key,
    name            varchar(200) not null,
    legal_name      varchar(200),
    tax_id          varchar(50),
    status          varchar(20) not null default 'ACTIVE' check (status in ('ACTIVE','SUSPENDED')),
    subscription_plan varchar(50) not null default 'TRIAL',
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    version         bigint not null default 0
);

create table branch (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    name            varchar(200) not null,
    timezone        varchar(50) not null default 'Europe/Madrid',
    currency        varchar(3) not null default 'EUR',
    address         varchar(500),
    status          varchar(20) not null default 'OPEN' check (status in ('OPEN','CLOSED','PAUSED')),
    business_day_start_local_time time not null default '04:00',
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    version         bigint not null default 0,
    unique (tenant_id, name)
);
create index idx_branch_tenant on branch(tenant_id);

create table app_user (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    email           varchar(255) not null unique,
    password_hash   varchar(255) not null,
    full_name       varchar(200) not null,
    status          varchar(20) not null default 'INVITED' check (status in ('INVITED','ACTIVE','REVOKED')),
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    version         bigint not null default 0
);
create index idx_app_user_tenant on app_user(tenant_id);

-- Role assignment; branch_id null means the role applies tenant-wide (e.g. Owner).
create table user_role (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    user_id         uuid not null references app_user(id),
    branch_id       uuid references branch(id),
    role            varchar(30) not null check (role in
        ('PLATFORM_ADMIN','OWNER','MANAGER','CASHIER_WAITER','CHEF','CUSTOMER','DEVICE')),
    created_at      timestamptz not null default now(),
    unique (user_id, branch_id, role)
);
create index idx_user_role_tenant on user_role(tenant_id);
create index idx_user_role_user on user_role(user_id);

create table device (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid not null references branch(id),
    device_type     varchar(20) not null check (device_type in ('TILL','KIOSK','KDS','QUEUE','PRINTER')),
    name            varchar(200) not null,
    credential_hash varchar(255) not null,
    status          varchar(20) not null default 'ACTIVE' check (status in ('ACTIVE','REVOKED')),
    last_heartbeat_at timestamptz,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    version         bigint not null default 0
);
create index idx_device_tenant on device(tenant_id);
create index idx_device_branch on device(branch_id);

-- ===================== Menu =====================

create table menu_version (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    version_number  integer not null,
    status          varchar(20) not null default 'DRAFT' check (status in ('DRAFT','PUBLISHED','ARCHIVED')),
    published_at    timestamptz,
    created_by      uuid references app_user(id),
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    unique (tenant_id, version_number)
);
create index idx_menu_version_tenant on menu_version(tenant_id);

create table category (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    menu_version_id uuid not null references menu_version(id),
    name            varchar(200) not null,
    translations    jsonb not null default '{}',
    sort_order      integer not null default 0,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now()
);
create index idx_category_tenant on category(tenant_id);
create index idx_category_menu_version on category(menu_version_id);

create table product (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    menu_version_id uuid not null references menu_version(id),
    category_id     uuid not null references category(id),
    name            varchar(200) not null,
    translations    jsonb not null default '{}',
    description     varchar(2000),
    image_url       varchar(1000),
    allergens       jsonb not null default '[]',
    base_price_minor bigint not null,
    currency        varchar(3) not null default 'EUR',
    sort_order      integer not null default 0,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now()
);
create index idx_product_tenant on product(tenant_id);
create index idx_product_menu_version on product(menu_version_id);
create index idx_product_category on product(category_id);

-- Branch/channel overrides of price, tax and availability (BO-05).
create table product_branch_setting (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid not null references branch(id),
    product_id      uuid not null references product(id),
    price_minor     bigint not null,
    tax_rate_bps    integer not null default 0,
    till_enabled    boolean not null default true,
    kiosk_enabled   boolean not null default true,
    online_enabled  boolean not null default true,
    sold_out        boolean not null default false,
    effective_from  timestamptz not null default now(),
    effective_to    timestamptz,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    unique (branch_id, product_id, effective_from)
);
create index idx_pbs_tenant on product_branch_setting(tenant_id);
create index idx_pbs_branch_product on product_branch_setting(branch_id, product_id);

create table modifier_group (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    menu_version_id uuid not null references menu_version(id),
    product_id      uuid not null references product(id),
    name            varchar(200) not null,
    min_select      integer not null default 0,
    max_select      integer not null default 1,
    required        boolean not null default false,
    sort_order      integer not null default 0,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    check (min_select >= 0 and max_select >= min_select)
);
create index idx_modifier_group_tenant on modifier_group(tenant_id);
create index idx_modifier_group_product on modifier_group(product_id);

create table modifier_option (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    modifier_group_id uuid not null references modifier_group(id),
    name            varchar(200) not null,
    price_delta_minor bigint not null default 0,
    sort_order      integer not null default 0,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now()
);
create index idx_modifier_option_tenant on modifier_option(tenant_id);
create index idx_modifier_option_group on modifier_option(modifier_group_id);

-- ===================== Inventory =====================

create table ingredient (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    name            varchar(200) not null,
    unit            varchar(20) not null,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now()
);
create index idx_ingredient_tenant on ingredient(tenant_id);

create table recipe_item (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    product_id      uuid not null references product(id),
    ingredient_id   uuid not null references ingredient(id),
    quantity        numeric(12,3) not null,
    created_at      timestamptz not null default now(),
    unique (product_id, ingredient_id)
);
create index idx_recipe_item_tenant on recipe_item(tenant_id);

create table stock_movement (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid not null references branch(id),
    ingredient_id   uuid not null references ingredient(id),
    movement_type   varchar(20) not null check (movement_type in
        ('PURCHASE','CONSUMPTION','ADJUSTMENT','TRANSFER_IN','TRANSFER_OUT','WASTAGE','REVERSAL')),
    quantity        numeric(12,3) not null,
    reference_type  varchar(50),
    reference_id    uuid,
    reason          varchar(500),
    created_by      uuid references app_user(id),
    created_at      timestamptz not null default now()
);
create index idx_stock_movement_tenant on stock_movement(tenant_id);
create index idx_stock_movement_branch_ingredient on stock_movement(branch_id, ingredient_id);

-- ===================== Floor plan / devices / shifts =====================

create table restaurant_table (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid not null references branch(id),
    name            varchar(50) not null,
    seats           integer not null default 2,
    status          varchar(20) not null default 'AVAILABLE' check (status in ('AVAILABLE','OCCUPIED','RESERVED')),
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    unique (branch_id, name)
);
create index idx_restaurant_table_tenant on restaurant_table(tenant_id);

create table shift (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid not null references branch(id),
    register_device_id uuid references device(id),
    opened_by       uuid not null references app_user(id),
    opening_float_minor bigint not null default 0,
    opened_at       timestamptz not null default now(),
    closed_by       uuid references app_user(id),
    closed_at       timestamptz,
    expected_cash_minor bigint,
    counted_cash_minor bigint,
    variance_minor  bigint,
    status          varchar(20) not null default 'OPEN' check (status in ('OPEN','CLOSED')),
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    version         bigint not null default 0
);
create index idx_shift_tenant on shift(tenant_id);
create unique index uq_shift_one_open_register
    on shift(register_device_id) where status = 'OPEN';

-- ===================== Delivery =====================

create table delivery_zone (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid not null references branch(id),
    name            varchar(200) not null,
    postal_codes    jsonb not null default '[]',
    fee_minor       bigint not null default 0,
    minimum_order_minor bigint not null default 0,
    eta_minutes     integer not null default 30,
    active          boolean not null default true,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now()
);
create index idx_delivery_zone_tenant on delivery_zone(tenant_id);
create index idx_delivery_zone_branch on delivery_zone(branch_id);

-- ===================== Orders =====================

create table orders (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid not null references branch(id),
    business_date   date not null,
    source          varchar(20) not null check (source in ('POS','KIOSK','ONLINE','WAITER')),
    fulfillment_type varchar(20) not null check (fulfillment_type in ('DINE_IN','TAKEAWAY','DELIVERY')),
    status          varchar(20) not null default 'OPEN' check (status in
        ('OPEN','PENDING_ACCEPTANCE','CONFIRMED','REJECTED','COMPLETED','CANCELLED')),
    payment_status  varchar(20) not null default 'UNPAID' check (payment_status in
        ('UNPAID','PENDING','PARTIAL','PAID','FAILED','UNKNOWN','PARTIALLY_REFUNDED','REFUNDED')),
    token           varchar(20),
    table_id        uuid references restaurant_table(id),
    shift_id        uuid references shift(id),
    customer_name   varchar(200),
    customer_phone  varchar(50),
    customer_email  varchar(255),
    subtotal_minor  bigint not null default 0,
    discount_minor  bigint not null default 0,
    tax_minor       bigint not null default 0,
    total_minor     bigint not null default 0,
    currency        varchar(3) not null default 'EUR',
    rejection_reason varchar(500),
    accepted_at     timestamptz,
    rejected_at     timestamptz,
    completed_at    timestamptz,
    cancelled_at    timestamptz,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    version         bigint not null default 0
);
create index idx_orders_tenant on orders(tenant_id);
create index idx_orders_branch_business_date on orders(branch_id, business_date);
create unique index uq_orders_branch_business_date_token
    on orders(branch_id, business_date, token) where token is not null;

create table order_item (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid not null references branch(id),
    order_id        uuid not null references orders(id),
    product_id      uuid not null references product(id),
    product_name_snapshot varchar(200) not null,
    unit_price_minor_snapshot bigint not null,
    tax_rate_bps_snapshot integer not null default 0,
    quantity        integer not null default 1,
    notes           varchar(500),
    station         varchar(30),
    round_number    integer not null default 1,
    preparation_status varchar(20) not null default 'NOT_FIRED' check (preparation_status in
        ('NOT_FIRED','PENDING','PREPARING','READY','SERVED')),
    kitchen_ticket_id uuid,
    fired_at        timestamptz,
    ready_at        timestamptz,
    served_at       timestamptz,
    voided          boolean not null default false,
    void_reason     varchar(500),
    voided_by       uuid references app_user(id),
    voided_at       timestamptz,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    check (quantity > 0)
);
create index idx_order_item_tenant on order_item(tenant_id);
create index idx_order_item_order on order_item(order_id);
create index idx_order_item_kitchen_ticket on order_item(kitchen_ticket_id);

create table order_item_modifier (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    order_item_id   uuid not null references order_item(id),
    modifier_option_id uuid not null references modifier_option(id),
    name_snapshot   varchar(200) not null,
    price_delta_minor_snapshot bigint not null default 0,
    created_at      timestamptz not null default now()
);
create index idx_order_item_modifier_tenant on order_item_modifier(tenant_id);
create index idx_order_item_modifier_item on order_item_modifier(order_item_id);

create table delivery_details (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid not null references branch(id),
    order_id        uuid not null unique references orders(id),
    delivery_zone_id uuid references delivery_zone(id),
    address         varchar(500) not null,
    contact_name    varchar(200) not null,
    contact_phone   varchar(50) not null,
    fee_minor       bigint not null default 0,
    status          varchar(20) not null default 'PENDING' check (status in
        ('PENDING','OUT_FOR_DELIVERY','DELIVERED','FAILED')),
    dispatched_at   timestamptz,
    dispatched_by   uuid references app_user(id),
    delivered_at    timestamptz,
    failed_at       timestamptz,
    failure_reason  varchar(500),
    collected_amount_minor bigint,
    collected_at    timestamptz,
    collected_by    uuid references app_user(id),
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    version         bigint not null default 0
);
create index idx_delivery_details_tenant on delivery_details(tenant_id);

-- ===================== Payments =====================

create table payment_attempt (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid not null references branch(id),
    order_id        uuid not null references orders(id),
    idempotency_key varchar(100) not null unique,
    provider        varchar(20) not null check (provider in ('CASH','CARD_TERMINAL','OTHER')),
    provider_reference varchar(200),
    amount_minor    bigint not null,
    currency        varchar(3) not null default 'EUR',
    status          varchar(20) not null default 'PENDING' check (status in
        ('PENDING','APPROVED','DECLINED','FAILED','UNKNOWN')),
    requested_by    uuid references app_user(id),
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    check (amount_minor > 0)
);
create index idx_payment_attempt_tenant on payment_attempt(tenant_id);
create index idx_payment_attempt_order on payment_attempt(order_id);

create table refund (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid not null references branch(id),
    payment_attempt_id uuid not null references payment_attempt(id),
    amount_minor    bigint not null,
    reason          varchar(500) not null,
    status          varchar(20) not null default 'PENDING' check (status in ('PENDING','APPROVED','FAILED')),
    approved_by     uuid references app_user(id),
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    check (amount_minor > 0)
);
create index idx_refund_tenant on refund(tenant_id);
create index idx_refund_payment_attempt on refund(payment_attempt_id);

create table fiscal_document (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid not null references branch(id),
    order_id        uuid not null references orders(id),
    document_type   varchar(30) not null check (document_type in
        ('RECEIPT','SIMPLIFIED_INVOICE','CORRECTIVE')),
    series          varchar(20) not null,
    number          bigint not null,
    original_document_id uuid references fiscal_document(id),
    issued_at       timestamptz not null default now(),
    payload_url     varchar(1000),
    created_at      timestamptz not null default now(),
    unique (branch_id, series, number)
);
create index idx_fiscal_document_tenant on fiscal_document(tenant_id);
create index idx_fiscal_document_order on fiscal_document(order_id);

-- ===================== Kitchen / printing =====================

create table kitchen_ticket (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid not null references branch(id),
    order_id        uuid not null references orders(id),
    station         varchar(30) not null,
    round_number    integer not null default 1,
    status          varchar(20) not null default 'PENDING' check (status in
        ('PENDING','PREPARING','READY','SERVED','CANCELLED')),
    fired_at        timestamptz not null default now(),
    bumped_at       timestamptz,
    bumped_by       uuid references app_user(id),
    recalled_at     timestamptz,
    recalled_by     uuid references app_user(id),
    recall_reason   varchar(500),
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now()
);
create index idx_kitchen_ticket_tenant on kitchen_ticket(tenant_id);
create index idx_kitchen_ticket_order on kitchen_ticket(order_id);
create index idx_kitchen_ticket_branch_station on kitchen_ticket(branch_id, station);

alter table order_item
    add constraint fk_order_item_kitchen_ticket foreign key (kitchen_ticket_id) references kitchen_ticket(id);

create table print_job (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid not null references branch(id),
    device_id       uuid references device(id),
    job_type        varchar(30) not null check (job_type in ('KITCHEN_TICKET','RECEIPT','DELIVERY_SLIP')),
    reference_type  varchar(50) not null,
    reference_id    uuid not null,
    status          varchar(20) not null default 'QUEUED' check (status in
        ('QUEUED','SENT','ACKNOWLEDGED','FAILED')),
    attempts        integer not null default 0,
    last_error      varchar(1000),
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now()
);
create index idx_print_job_tenant on print_job(tenant_id);
create index idx_print_job_device on print_job(device_id);

-- ===================== Events / audit =====================

create table outbox_event (
    id              uuid primary key,
    sequence        bigserial,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid references branch(id),
    aggregate_type  varchar(50) not null,
    aggregate_id    uuid not null,
    event_type      varchar(50) not null,
    payload         jsonb not null,
    status          varchar(20) not null default 'PENDING' check (status in ('PENDING','PUBLISHED','FAILED')),
    created_at      timestamptz not null default now(),
    published_at    timestamptz
);
create index idx_outbox_event_tenant on outbox_event(tenant_id);
create index idx_outbox_event_status on outbox_event(status);
create index idx_outbox_event_aggregate on outbox_event(aggregate_type, aggregate_id);

create table audit_event (
    id              uuid primary key,
    tenant_id       uuid not null references tenant(id),
    branch_id       uuid references branch(id),
    actor_user_id   uuid references app_user(id),
    actor_device_id uuid references device(id),
    action          varchar(100) not null,
    entity_type     varchar(50) not null,
    entity_id       uuid,
    reason          varchar(500),
    metadata        jsonb not null default '{}',
    created_at      timestamptz not null default now()
);
create index idx_audit_event_tenant on audit_event(tenant_id);
create index idx_audit_event_entity on audit_event(entity_type, entity_id);
