-- C-01: Catalog of RBAC roles for operators and future driver accounts.
-- Existing web_user rows (including initial ADMIN) keep their JSON authorities intact.
CREATE TABLE IF NOT EXISTS role_definition (
    role_code varchar(64) NOT NULL,
    description varchar(255) NOT NULL,
    created_at timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (role_code)
) ENGINE=InnoDB;

INSERT IGNORE INTO role_definition (role_code, description) VALUES
    ('ADMIN', 'Acesso total ao painel, API, financeiro e gestão de operadores'),
    ('OPERADOR', 'Gestão operacional de estações, transações, tags e comandos OCPP'),
    ('FINANCEIRO', 'Gestão financeira, tarifas, cobranças, pagamentos e relatórios'),
    ('SUPORTE', 'Acesso somente leitura para atendimento e diagnóstico operacional'),
    ('INTEGRACAO', 'Credencial técnica de API para integrações externas'),
    ('MOTORISTA', 'Cliente final com acesso restrito aos próprios dados em /api/v1/me');
