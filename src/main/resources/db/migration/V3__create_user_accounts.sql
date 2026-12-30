CREATE TABLE user_accounts (
    id            BIGSERIAL PRIMARY KEY,
    employee_id   BIGINT       UNIQUE REFERENCES employees(id) ON DELETE RESTRICT,
    email         VARCHAR(160) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(30)  NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_user_role CHECK (role IN ('ADMIN', 'RH', 'GESTOR', 'FUNCIONARIO')),
    CONSTRAINT chk_user_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'BLOCKED'))
);

CREATE INDEX idx_user_accounts_role ON user_accounts(role);

-- Contas fictícias de desenvolvimento local.
-- Senha de desenvolvimento (todos): Senha@123
-- Hash Argon2id gerado com Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8().
INSERT INTO user_accounts (employee_id, email, password_hash, role, status) VALUES
    (NULL, 'admin@cofrerh.local',             '$argon2id$v=19$m=16384,t=2,p=1$YnfYIEOHinzHoPHarKs4Rw$RnMOgrIpUf10EEdDDAXkJ217jeQpTVZkKwZ5y+lbbFI', 'ADMIN',       'ACTIVE'),
    (5,    'elisa.rocha@cofrerh.local',       '$argon2id$v=19$m=16384,t=2,p=1$YnfYIEOHinzHoPHarKs4Rw$RnMOgrIpUf10EEdDDAXkJ217jeQpTVZkKwZ5y+lbbFI', 'RH',          'ACTIVE'),
    (4,    'diego.ferreira@cofrerh.local',    '$argon2id$v=19$m=16384,t=2,p=1$YnfYIEOHinzHoPHarKs4Rw$RnMOgrIpUf10EEdDDAXkJ217jeQpTVZkKwZ5y+lbbFI', 'GESTOR',      'ACTIVE'),
    (2,    'bruno.lima@cofrerh.local',        '$argon2id$v=19$m=16384,t=2,p=1$YnfYIEOHinzHoPHarKs4Rw$RnMOgrIpUf10EEdDDAXkJ217jeQpTVZkKwZ5y+lbbFI', 'FUNCIONARIO', 'ACTIVE');
