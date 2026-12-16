-- Autenticação: senha (hash BCrypt), usuário ativo e perfil ADMIN.
-- V1 e V2 não são alteradas: o Flyway guarda o checksum de cada uma.

ALTER TABLE usuarios ADD COLUMN senha VARCHAR(100);
ALTER TABLE usuarios ADD COLUMN ativo BOOLEAN NOT NULL DEFAULT TRUE;

-- A constraint do tipo foi criada sem nome na V1; o PostgreSQL a chamou de usuarios_tipo_check.
ALTER TABLE usuarios DROP CONSTRAINT usuarios_tipo_check;
ALTER TABLE usuarios ADD CONSTRAINT ck_usuarios_tipo CHECK (tipo IN ('ADMIN', 'SOLICITANTE', 'TECNICO'));

-- Usuários do seed (V2): senha fictícia "senha123" em BCrypt, custo 10.
-- O mesmo texto gera hashes diferentes porque cada hash tem o próprio salt.
UPDATE usuarios SET senha = '$2y$10$EwoLQtZ68aQr9WXOJHDlseWuqFT6orN3mV9YlzU8vFiIdz5sBeReO' WHERE email = 'ana@ifrn.edu.br';
UPDATE usuarios SET senha = '$2y$10$YyEbh95U/OFjoanxHUKnh.lnQ71S5WZhSBuVDdUobMGPpeVEAJ8j.' WHERE email = 'bruno@ifrn.edu.br';
UPDATE usuarios SET senha = '$2y$10$xbA29LRhb8ZluH13haaGNujgkc8TMKCjvyo7pzaOFtnxv2Gof0d1G' WHERE email = 'carlos@ifrn.edu.br';
UPDATE usuarios SET senha = '$2y$10$ctUoSw.eW0qPbPS7C.J3EejqcuFnlCmb1gGYHzzGRe0XWEW./A76K' WHERE email = 'daniela@ifrn.edu.br';

-- Usuários criados pela API antes desta versão (ex.: pelo requisicoes.http) também
-- recebem a senha fictícia, senão o SET NOT NULL abaixo falharia.
UPDATE usuarios SET senha = '$2y$10$Xlv8G2kFNgkzheJ5uWbBy.y0cm79b73MYI4izKIq0uE9xaFPwWDiG' WHERE senha IS NULL;

ALTER TABLE usuarios ALTER COLUMN senha SET NOT NULL;
