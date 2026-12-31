-- AF-022: Performance indexes for driver authentication, multi-tenant locations, and tenant billing reports.

ALTER TABLE customer_account
    ADD INDEX idx_customer_account_email (email);

ALTER TABLE location
    ADD INDEX idx_location_tenant (tenant_id);

ALTER TABLE charging_session_charge
    ADD INDEX idx_charge_tenant_calculated (tenant_id, calculated_at);
