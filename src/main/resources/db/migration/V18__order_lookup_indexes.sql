-- Screens poll "open / waiting orders of this branch" and "open kitchen tickets" every few seconds:
-- index those lookups so they stay fast however many old orders a branch has.
create index if not exists idx_orders_branch_status_created on orders (branch_id, status, created_at desc);
create index if not exists idx_kitchen_ticket_branch_status on kitchen_ticket (branch_id, status, fired_at);
