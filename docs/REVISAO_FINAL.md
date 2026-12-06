# MedTech

Sistema hospitalar desenvolvido como trabalho prático da disciplina **Programação Modular**.

- **Professor:** Glender
- **Alunos:**
  - Giovanni Arenare Mota
  - Guilherme Gonçalves Meireles
  - Guilherme Miranda Presot
  - Thiago Guerra de Araujo

## Sobre o projeto

O MedTech gerencia o fluxo de um hospital: cadastro de pacientes e profissionais, histórico médico, controle de quartos, internações e procedimentos cirúrgicos. A modelagem está na pasta [`docs/`](docs): diagrama de classes atualizado (`Diagrama_de_Classes_Sprint_2.pdf`, com o fonte Mermaid em `diagrama-classes-sprint2.mmd`), o resumo da Sprint 2 em [`docs/SPRINT2.md`](docs/SPRINT2.md), o módulo de indicadores e compatibilidade em [`docs/SPRINT3.md`](docs/SPRINT3.md) (diagrama `Diagrama_de_Classes_Sprint_3.pdf`, fonte em `diagrama-classes-sprint3.mmd`) e, em `docs/sprint1/`, o material da Sprint 1.

O diagrama da revisão final está em [`Diagrama_de_Classes_Final.pdf`](docs/Diagrama_de_Classes_Final.pdf).

## Tecnologias

- Java 25
- Spring Boot 4.1.1 (Web MVC, Data JPA, Security, Validation, Thymeleaf)
- PostgreSQL (Supabase)
- Maven (wrapper incluso)

## Por que PostgreSQL?

Os dados hospitalares são relacionais: pacientes, profissionais, consultas, internações, quartos,
salas e procedimentos possuem vínculos que precisam manter integridade referencial.
O PostgreSQL fornece chaves estrangeiras, restrições de unicidade e transações ACID.
As travas pessimistas usadas pelo JPA ajudam a serializar reservas concorrentes de agenda,
salas e leitos, preservando a consistência. O Supabase hospeda o PostgreSQL e facilita
o compartilhamento de um ambiente de desenvolvimento pela equipe. H2 é utilizado nos testes,
sem depender do banco de dados remoto; a concorrência em PostgreSQL também deve ser validada
no ambiente de demonstração.

## Como executar

1. Tenha o JDK 25 instalado.
2. Crie ou escolha um banco PostgreSQL de demonstração. Se reutilizar o banco antigo,
   leia primeiro [Migração de contas](docs/MIGRACAO_CONTAS.md).
3. Defina as variáveis no terminal do projeto:

   | Variável | Descrição |
   | --- | --- |
   | `DB_URL` | URL JDBC PostgreSQL (para Supabase, use os dados do painel Connect e SSL) |
   | `DB_USERNAME` | Usuário PostgreSQL |
   | `DB_PASSWORD` | Senha PostgreSQL |
   | `CODIGO_CONVITE_DOUTOR` | Código secreto de convite. Sem valor, cadastro de doutor desabilitado |
   | `SESSION_COOKIE_SECURE` | true quando servido exclusivamente por HTTPS |
   | `DB_DDL_AUTO` | Padrão update (desenvolvimento); use validate após migrações controladas em produção |

   Exemplo PowerShell (substitua os valores de exemplo pelos seus, sem publicá-los):

   ```powershell
   $env:DB_URL = "jdbc:postgresql://localhost:5432/medtech"
   $env:DB_USERNAME = "seu_usuario"
   $env:DB_PASSWORD = "sua_senha"
   $env:CODIGO_CONVITE_DOUTOR = "seu_codigo_secreto"
   .\mvnw.cmd spring-boot:run
   ```

   No Linux/macOS, exporte as mesmas variáveis e rode `./mvnw spring-boot:run`.
   Abra http://localhost:8080/home.

4. Para executar testes (H2, sem o Supabase), use `.\mvnw.cmd test` no Windows
   ou `./mvnw test` em Linux/macOS.

As tabelas são criadas/atualizadas automaticamente em desenvolvimento.
Não envie arquivos de configuração com credenciais para o Git.

Veja [revisão final e roteiro de apresentação](docs/REVISAO_FINAL.md).

## Estrutura

```
src/main/java/com/example/MedTech
├── config        # Segurança e configuração
├── controller    # APIs REST e controllers das páginas
├── dto           # Objetos de requisição e resposta
├── enums         # Especialidade, TipoConsulta, StatusConsulta, StatusProcedimento, PrioridadeAtendimento,
│                 # TipoCirurgia, TipoQuarto, StatusQuarto
├── exception     # Exceções e tratamento global (404, 409, 400)
├── factory       # ProfissionalFactory
├── model         # Entidades JPA
├── repository    # Repositórios Spring Data
└── service       # Regras de negócio
```

## Modelo de domínio

`Paciente` (1) ── (1) `HistoricoMedico` · `Paciente` (1) ── (N) `Internacao` · `Quarto` (1) ── (N) `Internacao` · `Profissional` (1) ── (N) `Internacao` · `Internacao` (1) ── (N) `ProcedimentoCirurgico` · `Cirurgiao` (1) ── (N) `ProcedimentoCirurgico` · `SalaCirurgica` (1) ── (N) `ProcedimentoCirurgico`

`Atendimento` é a classe abstrata comum às consultas e aos procedimentos cirúrgicos (id, paciente, profissional, data/hora prevista); cada modalidade implementa sua validação específica. `Consulta` é abstrata, com `ConsultaRotina`, `ConsultaEspecializada` e `AtendimentoEmergencia`. Consultas usam `StatusConsulta` (AGENDADA, CONFIRMADA, EM_ATENDIMENTO, CONCLUIDA, CANCELADA, NAO_COMPARECEU) e cirurgias usam `StatusProcedimento` (AGENDADO, EM_ANDAMENTO, CONCLUIDO, CANCELADO).

`Profissional` é abstrata e tem três especializações (`MedicoClinicoGeral`, `MedicoEspecialista`, `Cirurgiao`) em tabela única.

## API

Erros: `400` validação, `404` recurso não encontrado, `409` violação de regra de negócio.

### `/profissionais`
`GET /` · `GET /{id}` · `POST /` · `PUT /{id}` · `DELETE /{id}` (bloqueado se houver consultas, internações ou cirurgias) · `GET /especialidade/{especialidade}` · `GET /{id}/procedimentos[?status=]` (procedimentos do cirurgião: data, paciente e descrição). As respostas incluem `tipo` (`CLINICO`, `ESPECIALISTA`, `CIRURGIAO`).

#### `/profissionais/indicadores`
Indicadores de atendimento (consultas e cirurgias), só para doutores. Parâmetros opcionais: `de`, `ate` (`AAAA-MM-DD`) e `apenasConcluidos` (padrão `false`: ignora cancelados e faltas).

| Método | Rota | Descrição |
| ------ | ---- | --------- |
| GET | `/profissionais/indicadores/atendimentos-por-profissional` | Total por profissional, com o detalhe por modalidade |
| GET | `/profissionais/indicadores/atendimentos-por-profissional/{id}` | Mesmo indicador para um profissional (zerado se não houver atendimentos) |
| GET | `/profissionais/indicadores/atendimentos-por-modalidade` | Total por `ROTINA`, `ESPECIALIZADA`, `EMERGENCIA` e `CIRURGIA` |
| GET | `/profissionais/indicadores/pagina` | Tela com os indicadores (menu **Indicadores**) |

### `/consultas`
`GET /[?status=&tipo=&pacienteId=&profissionalId=&prioridade=&de=&ate=&ordenarPor=]` · `GET /{id}` · `GET /paciente/{id}` · `POST /` · `PUT /{id}` · `DELETE /{id}` (cancela) · `POST /{id}/confirmar` · `/iniciar` · `/nao-compareceu` · `/concluir` · `/encaminhar`

GET /consultas/indicadores/realizadas[?de=&ate=] conta consultas concluídas no período.

### `/pacientes`
| Método | Rota | Descrição |
| ------ | ---- | --------- |
| GET | `/pacientes` | Lista pacientes |
| GET | `/pacientes/{id}` | Busca por id |
| POST | `/pacientes` | Cadastra (cria o histórico médico junto) |
| PUT | `/pacientes/{id}` | Atualiza |
| DELETE | `/pacientes/{id}` | Exclui somente se não houver atendimentos, informações no histórico ou conta vinculada |
| GET | `/pacientes/{id}/historico` | Histórico: informações, internações e procedimentos |
| POST | `/pacientes/{id}/historico/informacoes` | Adiciona informação relevante |

### `/quartos`
| Método | Rota | Descrição |
| ------ | ---- | --------- |
| GET | `/quartos` | Lista quartos |
| GET | `/quartos/disponiveis` | Quartos com vaga |
| GET | `/quartos/{id}` | Busca por id |
| POST | `/quartos` | Cadastra |
| PUT | `/quartos/{id}` | Atualiza |
| PUT | `/quartos/{id}/status` | Alterna `MANUTENCAO` / `DISPONIVEL` |
| DELETE | `/quartos/{id}` | Exclui (bloqueado se ocupado ou com histórico) |

### `/internacoes`
| Método | Rota | Descrição |
| ------ | ---- | --------- |
| GET | `/internacoes` | Lista todas |
| GET | `/internacoes/ativas` | Apenas ativas |
| GET | `/internacoes/paciente/{pacienteId}` | Por paciente |
| GET | `/internacoes/{id}` | Busca por id |
| POST | `/internacoes` | Registra entrada (ocupa uma vaga) |
| PUT | `/internacoes/{id}/previsao-alta` | Altera a previsão de alta |
| POST | `/internacoes/{id}/alta` | Registra alta (libera a vaga) |

A página HTML de internações fica em `/internacoes/pagina`.

### `/salas-cirurgicas`
`GET /[?todas=true]` lista as salas ativas (com `todas=true`, inclui as inativas) · `POST /` cadastra uma sala pelo nome · `PUT /{id}` renomeia (nome único, sem diferenciar maiúsculas) · `POST /{id}/desativar` (bloqueado se houver cirurgia agendada ou em andamento na sala; sala inativa não recebe novas cirurgias) · `POST /{id}/ativar`.

### `/procedimentos`
| Método | Rota | Descrição |
| ------ | ---- | --------- |
| GET | `/procedimentos` | Lista todos |
| GET | `/procedimentos/internacao/{id}` | Por internação |
| GET | `/procedimentos/paciente/{id}` | Por paciente |
| GET | `/procedimentos/{id}` | Busca por id |
| POST | `/procedimentos` | Agenda cirurgia |
| PUT | `/procedimentos/{id}/pre-operatorio` | Registra observações pré-operatórias |
| POST | `/procedimentos/{id}/iniciar` | Inicia |
| POST | `/procedimentos/{id}/concluir` | Conclui (com observações pós-operatórias) |
| POST | `/procedimentos/{id}/cancelar` | Cancela |

## Regras de negócio

**Profissionais**
- `MedicoClinicoGeral`, `MedicoEspecialista` (com `especialidade` obrigatória) e `Cirurgiao`. A categoria não pode ser trocada na edição e o CRM é único.
- Só é possível excluir um profissional sem consultas, internações, cirurgias registradas ou conta de acesso.

**Consultas**
- Modalidades: `ROTINA` (exige clínico geral), `ESPECIALIZADA` (a especialidade deve ser a do médico) e `EMERGENCIA` (exige prioridade `BAIXA`, `MODERADA`, `ALTA` ou `CRITICA`).
- Situações: `AGENDADA` → `CONFIRMADA` → `EM_ATENDIMENTO` → `CONCLUIDA`; também `CANCELADA` e `NAO_COMPARECEU`. Consulta concluída, cancelada ou com falta não volta a ser agendada nem é concluída; é preciso criar um novo agendamento.
- Paciente e profissional não podem ter consultas ou cirurgias sobrepostas (inclusive entre dias).
- O clínico geral pode registrar encaminhamento para uma especialidade durante ou após a consulta de rotina.

**Quartos**
- Tipos: `ENFERMARIA` (até 6 leitos), `APARTAMENTO` (até 2) e `UTI` (até 1).
- Quando o tipo não é informado, o quarto é cadastrado como `ENFERMARIA`.
- A capacidade máxima nunca pode ser ultrapassada nem exceder o limite do tipo.
- O status `OCUPADO` é calculado pela lotação; `MANUTENCAO` só é permitido com o quarto vazio.

**Internações**
- Um paciente só pode ter uma internação ativa por vez.
- A previsão de alta não pode ser anterior à entrada.
- Não é possível dar alta com cirurgia agendada ou em andamento.

**Cirurgias**
1. Apenas `Cirurgiao` pode ser responsável.
2. O paciente precisa ter internação ativa.
3. Só pode ser agendada para uma data futura.
4. Cirurgião, paciente e sala devem estar disponíveis na janela de 2 horas. Consultas também são consideradas.
5. Fluxo de status: `AGENDADO` → `EM_ANDAMENTO` → `CONCLUIDO` (ou `CANCELADO`).
6. Observações pré-operatórias são obrigatórias para iniciar, independentemente do tipo de cirurgia.
7. O tipo pode ser `ELETIVA`, `URGENCIA` ou `EMERGENCIA` (padrão: `ELETIVA`).
8. O sistema registra a data/hora efetiva de início e de conclusão.

## Segurança

- Senhas armazenadas com BCrypt; contas possuem papel explícito.
- Cadastro de doutor desabilitado sem convite configurado.
- Ações autenticadas protegidas por CSRF; APIs de gestão restritas a doutores.
- Credenciais do banco e convite recebem valores por ambiente.
- Use apenas dados fictícios para demonstração. Consulte as limitações de produção em
  [Revisão final](docs/REVISAO_FINAL.md).
