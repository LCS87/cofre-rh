CREATE TABLE employees (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(120) NOT NULL,
    email           VARCHAR(160) NOT NULL UNIQUE,
    cpf             VARCHAR(14)  NOT NULL UNIQUE,
    department      VARCHAR(80)  NOT NULL,
    position        VARCHAR(80)  NOT NULL,
    hire_date       DATE         NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_employee_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TABLE payrolls (
    id              BIGSERIAL PRIMARY KEY,
    employee_id     BIGINT         NOT NULL REFERENCES employees(id) ON DELETE RESTRICT,
    reference_month CHAR(7)        NOT NULL,
    gross_salary    NUMERIC(12, 2) NOT NULL,
    deductions      NUMERIC(12, 2) NOT NULL,
    net_salary      NUMERIC(12, 2) NOT NULL,
    payment_date    DATE           NOT NULL,
    created_at      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_payroll_reference_month CHECK (reference_month ~ '^[0-9]{4}-(0[1-9]|1[0-2])$'),
    CONSTRAINT chk_payroll_gross_positive CHECK (gross_salary >= 0),
    CONSTRAINT chk_payroll_deductions_positive CHECK (deductions >= 0),
    CONSTRAINT chk_payroll_net_positive CHECK (net_salary >= 0),
    CONSTRAINT uq_payroll_employee_month UNIQUE (employee_id, reference_month)
);

CREATE INDEX idx_payrolls_employee_id ON payrolls(employee_id);
CREATE INDEX idx_payrolls_reference_month ON payrolls(reference_month);
