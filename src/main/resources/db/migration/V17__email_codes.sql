-- One-time 6-digit codes sent by email: verify the address at sign-up, and reset a forgotten password.
-- Not tenant-scoped: they are used before anyone is logged in. Only a hash of the code is stored.
create table email_code (
    id          uuid primary key,
    email       varchar(320) not null,
    purpose     varchar(20)  not null,   -- REGISTER | RESET_PASSWORD
    code_hash   varchar(64)  not null,
    attempts    int          not null default 0,
    expires_at  timestamptz  not null,
    used_at     timestamptz,
    created_at  timestamptz  not null default now()
);
create index email_code_lookup on email_code (lower(email), purpose, created_at desc);
