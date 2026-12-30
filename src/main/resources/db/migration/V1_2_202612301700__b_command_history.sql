-- B-04: Persistent OCPP command history (secrets sanitized before persistence).
CREATE TABLE IF NOT EXISTS ocpp_command_history (
    task_uuid varchar(36) NOT NULL,
    charge_box_id varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
    operation_name varchar(128) NOT NULL,
    origin varchar(64) NOT NULL DEFAULT 'SYSTEM',
    initiated_by varchar(255) NOT NULL DEFAULT 'sistema',
    sanitized_params_json text DEFAULT NULL,
    status varchar(32) NOT NULL DEFAULT 'PENDING',
    response_summary varchar(500) DEFAULT NULL,
    created_at timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    completed_at timestamp(6) NULL DEFAULT NULL,
    PRIMARY KEY (task_uuid),
    KEY IDX_cmd_hist_cbid_created (charge_box_id, created_at),
    KEY IDX_cmd_hist_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
