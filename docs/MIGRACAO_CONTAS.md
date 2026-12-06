# Migração de contas existentes (PostgreSQL)

Faça backup antes de iniciar e prefira testar em um banco de demonstração separado.
Não execute os exemplos de UPDATE sem revisar a identidade e o perfil de cada pessoa.

A tabela `medtech_usuarios` recebe a coluna `tipo_usuario` (PACIENTE ou DOUTOR).
Novas contas são criadas com o papel preenchido. Contas antigas sem esse valor
não fazem login até que o responsável pelo banco revise o acesso. Isso evita
transformar uma conta de paciente em doutor apenas por coincidência de e-mail.

Se a tabela já existir, no SQL Editor de um banco sob sua administração:

```sql
ALTER TABLE medtech_usuarios
    ADD COLUMN IF NOT EXISTS tipo_usuario varchar(20);

SELECT u.id, u.email, u.tipo_usuario,
       EXISTS (SELECT 1 FROM profissionais p WHERE p.email = u.email) AS tem_perfil_profissional,
       EXISTS (SELECT 1 FROM pacientes p WHERE p.email = u.email) AS tem_perfil_paciente
FROM medtech_usuarios u
WHERE u.tipo_usuario IS NULL
ORDER BY u.id;
```

A existência de um perfil é apenas uma pista, não uma autorização automática.
Confirme a identidade e o direito ao acesso de cada conta. Então atualize
individualmente o papel, substituindo o ID de exemplo pelo ID confirmado.

```sql
-- Exemplo: conta de paciente confirmada
UPDATE medtech_usuarios SET tipo_usuario = 'PACIENTE'
WHERE id = -1 AND tipo_usuario IS NULL;

-- Exemplo: conta de doutor confirmada e autorizada
UPDATE medtech_usuarios SET tipo_usuario = 'DOUTOR'
WHERE id = -1 AND tipo_usuario IS NULL;
```

O ID -1 é apenas um marcador para evitar alteração acidental. Caso haja contas
ambíguas (perfil nos dois cadastros ou identidade desconhecida), deixe-as
desabilitadas até a revisão. Não altere as senhas armazenadas ou divulgue seus hashes.

A revisão também acrescenta unicidade aos campos CPF, e-mail e CRM de profissionais.
Confira possíveis duplicidades antes da atualização do esquema:

```sql
SELECT cpf, COUNT(*) FROM profissionais GROUP BY cpf HAVING COUNT(*) > 1;
SELECT email, COUNT(*) FROM profissionais GROUP BY email HAVING COUNT(*) > 1;
SELECT crm, COUNT(*) FROM profissionais GROUP BY crm HAVING COUNT(*) > 1;
```

Não apague registros automaticamente: revise cada caso, preservando os vínculos
com os atendimentos. Procedimentos antigos sem sala continuam sendo exibidos;
novos agendamentos exigem sala.

Troque imediatamente credenciais previamente gravadas no repositório antes
de reutilizar o banco, inclusive se outro membro já as baixou. Se o repositório
remoto contiver as credenciais no histórico, a retirada do arquivo atual não
remove as versões antigas. Revogue/rote as credenciais e trate o histórico
com o grupo. O ZIP revisado não contém histórico Git.
