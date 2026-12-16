-- Administrador inicial. Senha fictícia "senha123" em BCrypt, custo 10.
INSERT INTO usuarios (nome, email, matricula, tipo, setor_id, senha, ativo) VALUES
    ('Administrador', 'admin@ifrn.edu.br', 'ADMIN001', 'ADMIN', NULL, '$2y$10$uLG4GblKdnqcHTAxK8HzCOJxgtWADDqrkdH2tYkNQ0rsW0iy9oQc2', TRUE);
