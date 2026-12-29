-- Dados fictícios para desenvolvimento local. Não usar dados reais.

INSERT INTO employees (name, email, cpf, department, position, hire_date, status) VALUES
    ('Ana Souza',       'ana.souza@cofrerh.local',       '000.000.001-91', 'Recursos Humanos', 'Analista de RH',      '2022-03-10', 'ACTIVE'),
    ('Bruno Lima',      'bruno.lima@cofrerh.local',      '000.000.002-72', 'Tecnologia',       'Desenvolvedor',       '2023-01-15', 'ACTIVE'),
    ('Carla Mendes',    'carla.mendes@cofrerh.local',    '000.000.003-53', 'Financeiro',       'Analista Financeiro', '2021-11-01', 'ACTIVE'),
    ('Diego Ferreira',  'diego.ferreira@cofrerh.local',  '000.000.004-34', 'Tecnologia',       'Gestor de TI',        '2020-06-20', 'ACTIVE'),
    ('Elisa Rocha',     'elisa.rocha@cofrerh.local',     '000.000.005-15', 'Recursos Humanos', 'Coordenadora de RH',  '2019-08-05', 'ACTIVE');

INSERT INTO payrolls (employee_id, reference_month, gross_salary, deductions, net_salary, payment_date) VALUES
    (1, '2026-01', 5500.00,  825.00, 4675.00, '2026-01-31'),
    (1, '2026-02', 5500.00,  825.00, 4675.00, '2026-02-28'),
    (2, '2026-01', 7200.00, 1296.00, 5904.00, '2026-01-31'),
    (2, '2026-02', 7200.00, 1296.00, 5904.00, '2026-02-28'),
    (3, '2026-01', 6100.00,  976.00, 5124.00, '2026-01-31'),
    (3, '2026-02', 6100.00,  976.00, 5124.00, '2026-02-28'),
    (4, '2026-01', 9800.00, 1960.00, 7840.00, '2026-01-31'),
    (4, '2026-02', 9800.00, 1960.00, 7840.00, '2026-02-28'),
    (5, '2026-01', 8500.00, 1615.00, 6885.00, '2026-01-31'),
    (5, '2026-02', 8500.00, 1615.00, 6885.00, '2026-02-28');
