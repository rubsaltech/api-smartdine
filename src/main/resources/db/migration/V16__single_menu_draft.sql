-- A business has at most one draft menu at a time (the editor always works on that one).
CREATE UNIQUE INDEX IF NOT EXISTS ux_menu_version_one_draft ON menu_version (tenant_id) WHERE status = 'DRAFT';
