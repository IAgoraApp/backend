-- Se houver duplicatas, o primeiro ALTER falha. Resolva os cadastros antes de prosseguir.
ALTER TABLE perfil ADD CONSTRAINT uk_perfil_cpf UNIQUE (cpf);

-- Preserva o tipo temporal existente e permite renovacoes sem prazo de expiracao.
ALTER TABLE renovacao_sessao MODIFY COLUMN expira_em DATETIME(6) NULL;
