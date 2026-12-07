# MedTech

Sistema hospitalar desenvolvido como trabalho prático da disciplina **Programação Modular** (Engenharia de Software, PUC Minas).

- **Professor:** Glender
- **Alunos:**
  - Giovanni Arenare Mota
  - Guilherme Gonçalves Meireles
  - Guilherme Miranda Presot
  - Thiago Guerra de Araujo

## Sobre o projeto

O MedTech gerencia o fluxo de um hospital: cadastro de pacientes e profissionais, histórico médico, agendamento de consultas, controle de quartos e internações, salas cirúrgicas, procedimentos cirúrgicos e indicadores gerenciais. A aplicação é um monólito Spring Boot que expõe uma **API REST** e também serve as páginas web (Thymeleaf) que consomem essa API.

### Evolução por sprint

| Sprint | Foco |
| ------ | ---- |
| 1 | Modelagem inicial: diagrama de classes e cartões CRC |
| 2 | Classes de domínio, categorias de profissionais, modalidades de atendimento, situações da consulta e endpoints REST |
| 3 | Disponibilidade de agenda, controle de internações e ocupação, filtros e ordenação com interfaces funcionais, indicadores, exceções personalizadas e testes automatizados |

### Documentação

Os PDFs ficam na pasta [`docs/`](docs):

- [`MedTech-Diagrama-Classes.pdf`](docs/MedTech-Diagrama-Classes.pdf): diagrama de classes final
- [`Diagrama_de_Classes_Sprint_2.pdf`](docs/Diagrama_de_Classes_Sprint_2.pdf): diagrama da Sprint 2
- [`sprint1/`](docs/sprint1): diagrama e cartões CRC da Sprint 1

## Tecnologias

- Java 25
- Spring Boot 4.1.1 (Web MVC, Data JPA, Security, Validation, Thymeleaf)
- PostgreSQL (hospedado no Supabase)
- H2 em memória para os testes
- JUnit 5 e Spring Test
- Maven (wrapper incluso)

### Por que PostgreSQL?

Os dados hospitalares são relacionais: pacientes, profissionais, consultas, internações, quartos, salas e procedimentos têm vínculos que precisam manter integridade referencial. O PostgreSQL oferece chaves estrangeiras, restrições de unicidade e transações ACID. As travas pessimistas do JPA ajudam a serializar reservas concorrentes de agenda, salas e leitos. O Supabase hospeda o banco e facilita o compartilhamento de um ambiente de desenvolvimento entre a equipe. Os testes usam H2 e não dependem do banco remoto.

## Como executar

1. Instale o **JDK 25**.
2. Tenha um banco PostgreSQL disponível (local ou Supabase).
3. Defina as variáveis de ambiente:

   | Variável | Descrição |
   | --- | --- |
   | `DB_URL` | URL JDBC do PostgreSQL (no Supabase, use os dados do painel Connect, com SSL) |
   | `DB_USERNAME` | Usuário do banco |
   | `DB_PASSWORD` | Senha do banco |
   | `CODIGO_CONVITE_DOUTOR` | Código secreto para cadastrar doutores. Sem valor, o cadastro de doutor fica desabilitado |
   | `SESSION_COOKIE_SECURE` | `true` quando servido exclusivamente por HTTPS (padrão `false`) |
   | `DB_DDL_AUTO` | Padrão `update` (desenvolvimento); use `validate` em produção, com migrações controladas |
   | `APP_BASE_URL` | URL base da aplicação (padrão `http://localhost:8080`) |

4. Suba a aplicação.

   **Windows (PowerShell):**

   ```powershell
   $env:DB_URL = "jdbc:postgresql://localhost:5432/medtech"
   $env:DB_USERNAME = "seu_usuario"
   $env:DB_PASSWORD = "sua_senha"
   $env:CODIGO_CONVITE_DOUTOR = "seu_codigo_secreto"
   .\mvnw.cmd spring-boot:run
   ```

   **Linux/macOS:**

   ```bash
   export DB_URL="jdbc:postgresql://localhost:5432/medtech"
   export DB_USERNAME="seu_usuario"
   export DB_PASSWORD="sua_senha"
   export CODIGO_CONVITE_DOUTOR="seu_codigo_secreto"
   ./mvnw spring-boot:run
   ```

5. Acesse http://localhost:8080/home.

As tabelas são criadas e atualizadas automaticamente em desenvolvimento. **Nunca envie credenciais para o Git.**

## Testes

```bash
./mvnw test          # Linux/macOS
.\mvnw.cmd test      # Windows
```

Os testes usam H2, sem necessidade do banco remoto. Para rodar uma classe específica:

```bash
./mvnw test -Dtest=ConsultaApiTests
```

A suíte tem **165 testes** e cobre:

- **Unitários** (`src/test/.../unit`): compatibilidade entre profissional e modalidade, agenda e intervalos, filtros, ordenação, indicadores e regras de `Quarto`.
- **Integração da API** (`MockMvc`): consultas, agendamento, internações e ocupação, quarto com cirurgia, salas cirúrgicas, indicadores, cadastro/perfil e redirecionamento da home.
- **Concorrência**: reservas simultâneas de leitos.

## Estrutura

```
src/main/java/com/example/MedTech
├── config        # Segurança e configuração
├── controller    # APIs REST e controllers das páginas
├── dto           # Objetos de requisição e resposta
├── enums         # Especialidade, TipoConsulta, StatusConsulta, StatusProcedimento,
│                 # PrioridadeAtendimento, TipoCirurgia, TipoQuarto, StatusQuarto,
│                 # TipoUsuario, CriterioOrdenacaoConsulta
├── exception     # Exceções de negócio e tratamento global (400, 404, 409)
├── factory       # ProfissionalFactory
├── model         # Entidades JPA
├── repository    # Repositórios Spring Data
├── service       # Regras de negócio
├── util          # Filtros, ordenação e indicadores (interfaces funcionais)
└── validation    # Compatibilidade entre profissional e atendimento

src/main/resources
├── templates     # Páginas Thymeleaf
└── static        # CSS, JS (api.js) e imagens
```

## Modelo de domínio

- `Paciente` (1) ── (1) `HistoricoMedico`
- `Paciente` (1) ── (N) `Internacao`
- `Quarto` (1) ── (N) `Internacao`
- `Profissional` (1) ── (N) `Internacao`
- `Internacao` (1) ── (N) `ProcedimentoCirurgico`
- `Cirurgiao` (1) ── (N) `ProcedimentoCirurgico`
- `SalaCirurgica` (1) ── (N) `ProcedimentoCirurgico`

**Atendimentos.** `Atendimento` é a classe abstrata comum a consultas e procedimentos cirúrgicos (id, paciente, profissional, data/hora prevista), e cada modalidade implementa sua própria validação. `Consulta` é abstrata, com `ConsultaRotina`, `ConsultaEspecializada` e `AtendimentoEmergencia`. Consultas usam `StatusConsulta` (`AGENDADA`, `CONFIRMADA`, `EM_ATENDIMENTO`, `CONCLUIDA`, `CANCELADA`, `NAO_COMPARECEU`) e cirurgias usam `StatusProcedimento` (`AGENDADO`, `EM_ANDAMENTO`, `CONCLUIDO`, `CANCELADO`).

**Profissionais.** `Profissional` é abstrata, com `MedicoClinicoGeral`, `MedicoEspecialista` e `Cirurgiao` em tabela única.

## Exceções personalizadas

Todas herdam de `RegraNegocioException` e são convertidas em respostas HTTP pelo `GlobalExceptionHandler`.

| Exceção | Quando ocorre | HTTP |
| ------- | ------------- | ---- |
| `AtendimentoIndisponivelException` | Profissional ou paciente já tem atendimento no horário | 409 |
| `ProfissionalIncompativelException` | Profissional sem a categoria ou especialidade exigida | 409 |
| `QuartoSemVagasException` | Internação em quarto sem vaga | 409 |
| `RegraNegocioException` | Demais violações de regra | 409 |
| `RecursoNaoEncontradoException` | Recurso inexistente | 404 |

Erros de validação e corpo ilegível retornam `400`.

## Interfaces funcionais

Filtragem, ordenação e indicadores usam `Predicate`, `Comparator` e `Function` em vez de métodos duplicados por critério (pacote `util`):

- `FiltrosConsulta`: predicados combináveis por status, tipo, paciente, profissional, prioridade e período.
- `OrdenacaoConsulta`: comparadores por data/hora, prioridade, paciente, profissional e status, além da fila de emergência.
- `FiltrosQuarto`: predicados por status, tipo, andar e disponibilidade.
- `IndicadoresAtendimento` e `IndicadoresConsulta`: contagens por período, modalidade e profissional.

## API

### `/profissionais`

`GET /` · `GET /{id}` · `POST /` · `PUT /{id}` · `DELETE /{id}` (bloqueado se houver consultas, internações ou cirurgias) · `GET /especialidade/{especialidade}` · `GET /{id}/procedimentos[?status=]`

As respostas incluem `tipo` (`CLINICO`, `ESPECIALISTA`, `CIRURGIAO`).

#### `/profissionais/indicadores`

Restrito a doutores. Parâmetros opcionais: `de`, `ate` (`AAAA-MM-DD`) e `apenasConcluidos` (padrão `false`, que ignora cancelados e faltas).

| Método | Rota | Descrição |
| ------ | ---- | --------- |
| GET | `/atendimentos-por-profissional` | Total por profissional, com detalhe por modalidade |
| GET | `/atendimentos-por-profissional/{id}` | Mesmo indicador para um profissional |
| GET | `/atendimentos-por-modalidade` | Total por `ROTINA`, `ESPECIALIZADA`, `EMERGENCIA` e `CIRURGIA` |
| GET | `/pagina` | Tela de indicadores |

### `/consultas`

`GET /[?status=&tipo=&pacienteId=&profissionalId=&prioridade=&de=&ate=&ordenarPor=]` · `GET /{id}` · `GET /paciente/{id}` · `GET /profissional/{id}` · `POST /` · `PUT /{id}` · `DELETE /{id}` (cancela)

Transições: `POST /{id}/confirmar` · `/iniciar` · `/nao-compareceu` · `/concluir` · `/encaminhar`

Indicador: `GET /consultas/indicadores/realizadas[?de=&ate=]` conta as consultas concluídas no período.

### `/pacientes`

| Método | Rota | Descrição |
| ------ | ---- | --------- |
| GET | `/pacientes` | Lista pacientes |
| GET | `/pacientes/{id}` | Busca por id |
| POST | `/pacientes` | Cadastra (cria o histórico médico junto) |
| PUT | `/pacientes/{id}` | Atualiza |
| DELETE | `/pacientes/{id}` | Exclui somente sem atendimentos, histórico ou conta vinculada |
| GET | `/pacientes/{id}/historico` | Informações, internações e procedimentos |
| POST | `/pacientes/{id}/historico/informacoes` | Adiciona informação relevante |

### `/quartos`

| Método | Rota | Descrição |
| ------ | ---- | --------- |
| GET | `/quartos` | Lista quartos |
| GET | `/quartos/disponiveis` | Quartos com vaga |
| GET | `/quartos/ocupacao` | Quantidade de quartos disponíveis e ocupados |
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

### `/salas-cirurgicas`

`GET /[?todas=true]` · `POST /` · `PUT /{id}` (nome único, sem diferenciar maiúsculas) · `POST /{id}/desativar` (bloqueado com cirurgia agendada ou em andamento) · `POST /{id}/ativar`

### `/procedimentos`

| Método | Rota | Descrição |
| ------ | ---- | --------- |
| GET | `/procedimentos` | Lista todos |
| GET | `/procedimentos/internacao/{id}` | Por internação |
| GET | `/procedimentos/paciente/{id}` | Por paciente |
| GET | `/procedimentos/{id}` | Busca por id |
| POST | `/procedimentos` | Agenda cirurgia |
| PUT | `/procedimentos/{id}/pre-operatorio` | Observações pré-operatórias |
| POST | `/procedimentos/{id}/iniciar` | Inicia |
| POST | `/procedimentos/{id}/concluir` | Conclui, com observações pós-operatórias |
| POST | `/procedimentos/{id}/cancelar` | Cancela |

## Regras de negócio

**Profissionais**
- Categorias: `MedicoClinicoGeral`, `MedicoEspecialista` (especialidade obrigatória) e `Cirurgiao`.
- A categoria não pode ser trocada na edição e o CRM é único.
- Só é possível excluir profissional sem consultas, internações, cirurgias ou conta de acesso.

**Consultas**
- `ROTINA` exige clínico geral; `ESPECIALIZADA` exige médico da mesma especialidade; `EMERGENCIA` exige prioridade (`BAIXA`, `MODERADA`, `ALTA` ou `CRITICA`).
- Fluxo: `AGENDADA` → `CONFIRMADA` → `EM_ATENDIMENTO` → `CONCLUIDA`; também `CANCELADA` e `NAO_COMPARECEU`. Consulta concluída, cancelada ou com falta não volta a ser agendada nem é concluída; é preciso um novo agendamento.
- Paciente e profissional não podem ter consultas ou cirurgias sobrepostas, inclusive entre dias.
- O clínico geral pode registrar encaminhamento para uma especialidade durante ou após a consulta de rotina.
- A fila de emergência é ordenada por prioridade e, em seguida, por data/hora.

**Quartos**
- Tipos: `ENFERMARIA` (até 6 leitos), `APARTAMENTO` (até 2) e `UTI` (até 1). Sem tipo informado, o padrão é `ENFERMARIA`.
- A capacidade máxima nunca é ultrapassada nem excede o limite do tipo.
- `OCUPADO` é calculado pela lotação; `MANUTENCAO` só é permitido com o quarto vazio.

**Internações**
- Um paciente só pode ter uma internação ativa por vez.
- Internar em quarto sem vaga lança `QuartoSemVagasException`.
- A alta libera a vaga; o histórico guarda datas de entrada e saída e o quarto usado.
- A previsão de alta não pode ser anterior à entrada.
- Não é possível dar alta com cirurgia agendada ou em andamento.

**Cirurgias**
1. Apenas `Cirurgiao` pode ser responsável.
2. O paciente precisa ter internação ativa.
3. Só pode ser agendada para data futura.
4. Cirurgião, paciente e sala devem estar livres na janela de 2 horas (consultas também contam).
5. Fluxo: `AGENDADO` → `EM_ANDAMENTO` → `CONCLUIDO` (ou `CANCELADO`). Não se conclui o que não foi iniciado.
6. Observações pré-operatórias são obrigatórias para iniciar.
7. Tipo: `ELETIVA` (padrão), `URGENCIA` ou `EMERGENCIA`.
8. O sistema registra data/hora efetiva de início e de conclusão.

## Segurança

- Senhas armazenadas com BCrypt; contas têm papel explícito (paciente ou doutor).
- Cadastro de doutor desabilitado sem código de convite configurado.
- Ações autenticadas protegidas por CSRF; APIs de gestão restritas a doutores.
- Credenciais do banco e do convite vêm de variáveis de ambiente.
- Use apenas dados fictícios em demonstrações.
