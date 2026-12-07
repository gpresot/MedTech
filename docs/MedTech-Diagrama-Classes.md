# MedTech — Diagrama de classes completo

**Base:** versão MedTech-corrigido, 06/12/2026. **Escopo:** 105 tipos de nível superior de produção e 1 record interno (testes e classes de bibliotecas não detalhados).

A documentação foi separada em vistas UML para preservar a leitura. A visão 01 omite getters/setters e construtores; os detalhes incluem as declarações extraídas do código. Os tipos genéricos são abreviados nos blocos Mermaid por compatibilidade; assinaturas completas estão no apêndice.

**Legenda:** + público, - privado, # protegido, ~ pacote; triângulo vazio = herança/realização; losango preenchido = composição; linha contínua = associação; tracejada = dependência. 0..* = zero ou muitos; 0..1 = opcional; 1 = exatamente um.

**Regras importantes:** Usuario guarda papel explícito e não tem associação JPA com paciente ou profissional; o vínculo é pelo e-mail na aplicação. A FK da sala cirúrgica é nullable para registros legados, mas novos agendamentos exigem sala. Retornos calculados de Atendimento não representam novas FKs.

## 01 | Modelo de domínio

Visão central: entidades, classes abstratas, heranças e multiplicidades JPA.

```mermaid
classDiagram
    direction TB
    class Atendimento {
        <<abstract>>
        -id Long
        +validarAtendimento() void
        #validarDadosComuns() void
    }
    class AtendimentoEmergencia {
        <<entity>>
        -prioridade PrioridadeAtendimento
        +validarAtendimento() void
    }
    class Cirurgiao {
        <<entity>>
    }
    class Consulta {
        <<abstract>>
        -paciente Paciente
        -profissional Profissional
        -data LocalDate
        -horario LocalTime
        -motivo String
        -observacoesMedicas String
        -status StatusConsulta
        +ocupaAgenda() boolean
        +conflitaCom(LocalDate outraData, LocalTime outroHorario) boolean
        +remarcar(LocalDate data, LocalTime horario) void
        +iniciar() void
        +confirmar() void
        +registrarNaoComparecimento() void
        +cancelar() void
        +concluir(String observacoes) void
        +validarAtendimento() void
        +verificarAgendada() void
    }
    class ConsultaEspecializada {
        <<entity>>
        -especialidade Especialidade
        +validarAtendimento() void
    }
    class ConsultaRotina {
        <<entity>>
        -especialidadeEncaminhada Especialidade
        +validarAtendimento() void
        +encaminhar(Especialidade especialidade) void
    }
    class HistoricoMedico {
        <<entity>>
        -id Long
        -paciente Paciente
        -informacoesRelevantes String
        +adicionarInformacao(String informacao) void
    }
    class Internacao {
        <<entity>>
        -id Long
        -paciente Paciente
        -profissional Profissional
        -quarto Quarto
        -dataEntrada LocalDate
        -dataPrevistaAlta LocalDate
        -dataEfetivaAlta LocalDate
        -observacoes String
        +estaAtiva() boolean
        +registrarAlta(LocalDate dataAlta) void
        +alterarPrevisaoAlta(LocalDate data) void
    }
    class MedicoClinicoGeral {
        <<entity>>
    }
    class MedicoEspecialista {
        <<entity>>
        -especialidade Especialidade
    }
    class Paciente {
        <<entity>>
        -id Long
        -nome String
        -cpf String
        -dataNascimento LocalDate
        -telefone String
        -endereco String
        -email String
        -historicoMedico HistoricoMedico
        +atualizarContato(String telefone, String email) void
    }
    class ProcedimentoCirurgico {
        <<entity>>
        -internacao Internacao
        -cirurgiao Cirurgiao
        -salaCirurgica SalaCirurgica
        -descricao String
        -tipo TipoCirurgia
        -dataHora LocalDateTime
        -dataHoraInicioEfetivo LocalDateTime
        -dataHoraFimEfetivo LocalDateTime
        -status StatusProcedimento
        -observacoesPreOperatorias String
        -observacoesPosOperatorias String
        +validarAtendimento() void
        +estaAtivo() boolean
        +registrarObservacoesPreOperatorias(String observacoes) void
        +iniciar() void
        +concluir(String observacoesPos) void
        +cancelar() void
    }
    class Profissional {
        <<abstract>>
        -id Long
        -nome String
        -cpf String
        -email String
        -telefone String
        -crm String
    }
    class Quarto {
        <<entity>>
        -id Long
        -numero int
        -andar int
        -tipo TipoQuarto
        -capacidadeMaxima int
        -ocupacaoAtual int
        -status StatusQuarto
        +verificarDisponibilidade() boolean
        +adicionarPaciente() void
        +removerPaciente() void
        +atualizarStatus() void
        +colocarEmManutencao() void
        +sairDeManutencao() void
        +vagasDisponiveis() int
        +atualizarDados(int numero, int andar, int capacidadeMaxima) void
        +atualizarDados(int numero, int andar, TipoQuarto tipo, int capacidadeMaxima) void
    }
    class SalaCirurgica {
        <<entity>>
        -id Long
        -nome String
        -ativa boolean
    }
    class Usuario {
        <<entity>>
        -id Long
        -email String
        -senha String
        -tipoUsuario TipoUsuario
    }
    AtendimentoEmergencia --|> Consulta
    Cirurgiao --|> Profissional
    Consulta --|> Atendimento
    ConsultaEspecializada --|> Consulta
    ConsultaRotina --|> Consulta
    MedicoClinicoGeral --|> Profissional
    MedicoEspecialista --|> Profissional
    ProcedimentoCirurgico --|> Atendimento
    Consulta "0..*" --> "1" Paciente : paciente
    Consulta "0..*" --> "1" Profissional : profissional
    Internacao "0..*" --> "1" Paciente : paciente
    Internacao "0..*" --> "1" Profissional : responsável
    Internacao "0..*" --> "1" Quarto : quarto
    ProcedimentoCirurgico "0..*" --> "1" Internacao : internação
    ProcedimentoCirurgico "0..*" --> "1" Cirurgiao : cirurgião
    ProcedimentoCirurgico "0..*" --> "0..1" SalaCirurgica : sala
    Paciente "1" *-- "1" HistoricoMedico : histórico
```

## 02 | Profissionais e contas

Detalhe das classes de profissionais e pacientes. Usuario se vincula aos perfis por e-mail, sem FK.

```mermaid
classDiagram
    direction TB
    class Profissional {
        <<abstract>>
        -id Long
        -nome String
        -cpf String
        -email String
        -telefone String
        -crm String
        +Profissional()
        +Profissional(String nome, String cpf, String email, String telefone, String crm)
        +getId() Long
        +setId(Long id) void
        +getNome() String
        +setNome(String nome) void
        +getCpf() String
        +setCpf(String cpf) void
        +getEmail() String
        +setEmail(String email) void
        +getTelefone() String
        +setTelefone(String telefone) void
        +getCrm() String
        +setCrm(String crm) void
    }
    class MedicoClinicoGeral {
        <<entity>>
        +MedicoClinicoGeral()
        +MedicoClinicoGeral(String nome, String cpf, String email, String telefone, String crm)
    }
    class MedicoEspecialista {
        <<entity>>
        -especialidade Especialidade
        +MedicoEspecialista()
        +MedicoEspecialista(String nome, String cpf, String email, String telefone, String crm, Especialidade especialidade)
        +getEspecialidade() Especialidade
        +setEspecialidade(Especialidade especialidade) void
    }
    class Cirurgiao {
        <<entity>>
        +Cirurgiao()
        +Cirurgiao(String nome, String cpf, String email, String telefone, String crm)
    }
    class Usuario {
        <<entity>>
        -id Long
        -email String
        -senha String
        -tipoUsuario TipoUsuario
        +Usuario()
        +Usuario(String email, String senha, TipoUsuario tipoUsuario)
        +getTipoUsuario() TipoUsuario
        +getId() Long
        +getEmail() String
        +setEmail(String email) void
        +getSenha() String
        +setSenha(String senha) void
    }
    class Paciente {
        <<entity>>
        -id Long
        -nome String
        -cpf String
        -dataNascimento LocalDate
        -telefone String
        -endereco String
        -email String
        -historicoMedico HistoricoMedico
        +Paciente()
        +Paciente(String nome, String cpf, LocalDate dataNascimento, String telefone, String endereco, String email)
        +atualizarContato(String telefone, String email) void
        +getId() Long
        +getNome() String
        +setNome(String nome) void
        +getCpf() String
        +setCpf(String cpf) void
        +getDataNascimento() LocalDate
        +setDataNascimento(LocalDate dataNascimento) void
        +getTelefone() String
        +setTelefone(String telefone) void
        +getEndereco() String
        +setEndereco(String endereco) void
        +getEmail() String
        +setEmail(String email) void
        +getHistoricoMedico() HistoricoMedico
    }
    class HistoricoMedico {
        <<entity>>
        -FORMATO DateTimeFormatter$
        -id Long
        -paciente Paciente
        -informacoesRelevantes String
        +HistoricoMedico()
        +HistoricoMedico(Paciente paciente)
        +adicionarInformacao(String informacao) void
        +getId() Long
        +getPaciente() Paciente
        +getInformacoesRelevantes() String
    }
    Cirurgiao --|> Profissional
    MedicoClinicoGeral --|> Profissional
    MedicoEspecialista --|> Profissional
    Paciente "1" *-- "1" HistoricoMedico : histórico
```

## 03 | Consultas e especializações

Hierarquia de atendimentos e operações de consulta. Paciente e Profissional aparecem como referências.

```mermaid
classDiagram
    direction TB
    class Atendimento {
        <<abstract>>
        -id Long
        +getId() Long
        +getPaciente() Paciente
        +getProfissional() Profissional
        +getDataHoraPrevista() LocalDateTime
        +getSituacao() String
        +validarAtendimento() void
        #validarDadosComuns() void
    }
    class Consulta {
        <<abstract>>
        +DURACAO Duration$
        -paciente Paciente
        -profissional Profissional
        -data LocalDate
        -horario LocalTime
        -motivo String
        -observacoesMedicas String
        -status StatusConsulta
        +Consulta()
        +Consulta(Paciente paciente, Profissional profissional, LocalDate data, LocalTime horario, String motivo, String observacoesMedicas)
        +getTipo() TipoConsulta
        +getPrioridade() PrioridadeAtendimento
        +ocupaAgenda() boolean
        +conflitaCom(LocalDate outraData, LocalTime outroHorario) boolean
        +getDataHoraPrevista() LocalDateTime
        +getSituacao() String
        +remarcar(LocalDate data, LocalTime horario) void
        +iniciar() void
        +confirmar() void
        +registrarNaoComparecimento() void
        +cancelar() void
        +concluir(String observacoes) void
        +validarAtendimento() void
        -verificarAguardando() void
        +verificarAgendada() void
        +getPaciente() Paciente
        +setPaciente(Paciente paciente) void
        +getProfissional() Profissional
        +setProfissional(Profissional profissional) void
        +getData() LocalDate
        +getHorario() LocalTime
        +getMotivo() String
        +setMotivo(String motivo) void
        +getObservacoesMedicas() String
        +setObservacoesMedicas(String observacoesMedicas) void
        +getStatus() StatusConsulta
    }
    class ConsultaRotina {
        <<entity>>
        -especialidadeEncaminhada Especialidade
        +ConsultaRotina()
        +ConsultaRotina(Paciente paciente, Profissional profissional, LocalDate data, LocalTime horario, String motivo, String observacoesMedicas)
        +validarAtendimento() void
        +getTipo() TipoConsulta
        +encaminhar(Especialidade especialidade) void
        +getEspecialidadeEncaminhada() Especialidade
    }
    class ConsultaEspecializada {
        <<entity>>
        -especialidade Especialidade
        +ConsultaEspecializada()
        +ConsultaEspecializada(Paciente paciente, Profissional profissional, LocalDate data, LocalTime horario, String motivo, String observacoesMedicas, Especialidade especialidade)
        +validarAtendimento() void
        +getEspecialidade() Especialidade
        +setEspecialidade(Especialidade especialidade) void
        +getTipo() TipoConsulta
    }
    class AtendimentoEmergencia {
        <<entity>>
        -prioridade PrioridadeAtendimento
        +AtendimentoEmergencia()
        +AtendimentoEmergencia(Paciente paciente, Profissional profissional, LocalDate data, LocalTime horario, String motivo, String observacoesMedicas, PrioridadeAtendimento prioridade)
        +validarAtendimento() void
        +getPrioridade() PrioridadeAtendimento
        +setPrioridade(PrioridadeAtendimento prioridade) void
        +getTipo() TipoConsulta
    }
    class Paciente {
        <<reference>>
    }
    class Profissional {
        <<reference>>
    }
    AtendimentoEmergencia --|> Consulta
    Consulta --|> Atendimento
    ConsultaEspecializada --|> Consulta
    ConsultaRotina --|> Consulta
    Consulta "0..*" --> "1" Paciente : paciente
    Consulta "0..*" --> "1" Profissional : profissional
```

## 04 | Internações, quartos e cirurgias

Sala opcional no esquema legado, obrigatória em novos agendamentos. Relações de ocupação e reserva.

```mermaid
classDiagram
    direction TB
    class Internacao {
        <<entity>>
        -id Long
        -paciente Paciente
        -profissional Profissional
        -quarto Quarto
        -dataEntrada LocalDate
        -dataPrevistaAlta LocalDate
        -dataEfetivaAlta LocalDate
        -observacoes String
        +Internacao()
        +Internacao(Paciente paciente, Profissional profissional, Quarto quarto, LocalDate dataEntrada, LocalDate dataPrevistaAlta, String observacoes)
        +estaAtiva() boolean
        +registrarAlta(LocalDate dataAlta) void
        +alterarPrevisaoAlta(LocalDate data) void
        +setObservacoes(String observacoes) void
        +getId() Long
        +getPaciente() Paciente
        +getProfissional() Profissional
        +getQuarto() Quarto
        +getDataEntrada() LocalDate
        +getDataPrevistaAlta() LocalDate
        +getDataEfetivaAlta() LocalDate
        +getObservacoes() String
    }
    class Quarto {
        <<entity>>
        -id Long
        -numero int
        -andar int
        -tipo TipoQuarto
        -capacidadeMaxima int
        -ocupacaoAtual int
        -status StatusQuarto
        +Quarto()
        +Quarto(int numero, int andar, int capacidadeMaxima)
        +Quarto(int numero, int andar, TipoQuarto tipo, int capacidadeMaxima)
        -validarCapacidade(int capacidade, TipoQuarto categoria, int ocupacao) void
        +verificarDisponibilidade() boolean
        +adicionarPaciente() void
        +removerPaciente() void
        +atualizarStatus() void
        +colocarEmManutencao() void
        +sairDeManutencao() void
        +vagasDisponiveis() int
        +atualizarDados(int numero, int andar, int capacidadeMaxima) void
        +atualizarDados(int numero, int andar, TipoQuarto tipo, int capacidadeMaxima) void
        +getId() Long
        +getNumero() int
        +getAndar() int
        +getTipo() TipoQuarto
        +getCapacidadeMaxima() int
        +getOcupacaoAtual() int
        +getStatus() StatusQuarto
    }
    class ProcedimentoCirurgico {
        <<entity>>
        -internacao Internacao
        -cirurgiao Cirurgiao
        -salaCirurgica SalaCirurgica
        -descricao String
        -tipo TipoCirurgia
        -dataHora LocalDateTime
        -dataHoraInicioEfetivo LocalDateTime
        -dataHoraFimEfetivo LocalDateTime
        -status StatusProcedimento
        -observacoesPreOperatorias String
        -observacoesPosOperatorias String
        +ProcedimentoCirurgico()
        +ProcedimentoCirurgico(Internacao internacao, Cirurgiao cirurgiao, String descricao, LocalDateTime dataHora, String observacoesPreOperatorias)
        +ProcedimentoCirurgico(Internacao internacao, Cirurgiao cirurgiao, String descricao, TipoCirurgia tipo, LocalDateTime dataHora, String observacoesPreOperatorias)
        +ProcedimentoCirurgico(Internacao internacao, Cirurgiao cirurgiao, SalaCirurgica salaCirurgica, String descricao, TipoCirurgia tipo, LocalDateTime dataHora, String observacoesPreOperatorias)
        +validarAtendimento() void
        +estaAtivo() boolean
        +registrarObservacoesPreOperatorias(String observacoes) void
        +iniciar() void
        +concluir(String observacoesPos) void
        +cancelar() void
        +getPaciente() Paciente
        +getProfissional() Profissional
        +getInternacao() Internacao
        +getCirurgiao() Cirurgiao
        +getSalaCirurgica() SalaCirurgica
        +getDescricao() String
        +getTipo() TipoCirurgia
        +getDataHora() LocalDateTime
        +getDataHoraPrevista() LocalDateTime
        +getSituacao() String
        +getDataHoraInicioEfetivo() LocalDateTime
        +getDataHoraFimEfetivo() LocalDateTime
        +getStatus() StatusProcedimento
        +getObservacoesPreOperatorias() String
        +getObservacoesPosOperatorias() String
    }
    class SalaCirurgica {
        <<entity>>
        -id Long
        -nome String
        -ativa boolean
        +SalaCirurgica()
        +SalaCirurgica(String nome)
        +getId() Long
        +getNome() String
        +isAtiva() boolean
    }
    class Atendimento {
        <<reference>>
    }
    class Cirurgiao {
        <<reference>>
    }
    class Paciente {
        <<reference>>
    }
    class Profissional {
        <<reference>>
    }
    ProcedimentoCirurgico --|> Atendimento
    Internacao "0..*" --> "1" Paciente : paciente
    Internacao "0..*" --> "1" Profissional : responsável
    Internacao "0..*" --> "1" Quarto : quarto
    ProcedimentoCirurgico "0..*" --> "1" Internacao : internação
    ProcedimentoCirurgico "0..*" --> "1" Cirurgiao : cirurgião
    ProcedimentoCirurgico "0..*" --> "0..1" SalaCirurgica : sala
```

## 05 | Consultas, agenda e indicadores

Controllers, serviços, filtros, ordenação, indicadores e disponibilidade compartilhada.

```mermaid
classDiagram
    direction TB
    class ConsultaController {
        <<controller>>
        -consultaService ConsultaService
        +ConsultaController(ConsultaService consultaService)
        +listar(StatusConsulta status, TipoConsulta tipo, Long pacienteId, Long profissionalId, PrioridadeAtendimento prioridade, LocalDate de, LocalDate ate, CriterioOrdenacaoConsulta ordenarPor, boolean inverter) List
        +realizadas(LocalDate de, LocalDate ate) ConsultasRealizadasResponse
        +buscar(Long id) ConsultaResponse
        +listarPorPaciente(Long pacienteId) List
        +listarPorProfissional(Long profissionalId) List
        +agendar(ConsultaRequest req) ResponseEntity
        +atualizar(Long id, ConsultaRequest req) ConsultaResponse
        +cancelar(Long id) ResponseEntity
        +iniciar(Long id) ConsultaResponse
        +encaminhar(Long id, EncaminhamentoRequest req) ConsultaResponse
        +confirmar(Long id) ConsultaResponse
        +registrarNaoComparecimento(Long id) ConsultaResponse
        +concluir(Long id, ObservacoesRequest req) ConsultaResponse
    }
    class ConsultaService {
        <<service>>
        -consultaRepository ConsultaRepository
        -pacienteRepository PacienteRepository
        -profissionalRepository ProfissionalRepository
        -disponibilidade DisponibilidadeAtendimento
        +ConsultaService(ConsultaRepository consultaRepository, PacienteRepository pacienteRepository, ProfissionalRepository profissionalRepository, DisponibilidadeAtendimento disponibilidade)
        +listar() List
        +listar(Predicate filtro, Comparator ordem) List
        +consultasRealizadas(LocalDate de, LocalDate ate) ConsultasRealizadasResponse
        +listarPorPaciente(Long pacienteId) List
        +listarPorProfissional(Long profissionalId) List
        +buscar(Long id) ConsultaResponse
        +agendar(ConsultaRequest req) ConsultaResponse
        +atualizar(Long id, ConsultaRequest req) ConsultaResponse
        +iniciar(Long id) ConsultaResponse
        +encaminhar(Long id, Especialidade especialidade) ConsultaResponse
        +confirmar(Long id) ConsultaResponse
        +registrarNaoComparecimento(Long id) ConsultaResponse
        +concluir(Long id, String observacoes) ConsultaResponse
        +cancelar(Long id) ConsultaResponse
        -obterPaciente(Long id) Paciente
        -obterPacienteParaAgendar(Long id) Paciente
        -obterProfissional(Long id) Profissional
        -obterParaAtualizar(Long id) Consulta
        -verificarData(ConsultaRequest req) void
        -verificarDisponibilidade(ConsultaRequest req, Long consultaId) void
        -preencher(Consulta consulta, ConsultaRequest req, Paciente paciente, Profissional profissional) void
        -converter(List consultas) List
    }
    class DisponibilidadeAtendimento {
        <<service>>
        -consultas ConsultaRepository
        -procedimentos ProcedimentoCirurgicoRepository
        +DisponibilidadeAtendimento(ConsultaRepository consultas, ProcedimentoCirurgicoRepository procedimentos)
        +verificar(Long pacienteId, Long profissionalId, LocalDateTime inicio, Duration duracao, Long consultaIgnorada) void
    }
    class IndicadoresProfissionalController {
        <<controller>>
        -indicadoresService IndicadoresProfissionalService
        +IndicadoresProfissionalController(IndicadoresProfissionalService indicadoresService)
        +porProfissional(LocalDate de, LocalDate ate, boolean apenasConcluidos) List
        +doProfissional(Long profissionalId, LocalDate de, LocalDate ate, boolean apenasConcluidos) AtendimentosPorProfissionalResponse
        +porModalidade(LocalDate de, LocalDate ate, boolean apenasConcluidos) List
    }
    class IndicadoresProfissionalService {
        <<service>>
        -consultaRepository ConsultaRepository
        -procedimentoRepository ProcedimentoCirurgicoRepository
        -profissionalRepository ProfissionalRepository
        +IndicadoresProfissionalService(ConsultaRepository consultaRepository, ProcedimentoCirurgicoRepository procedimentoRepository, ProfissionalRepository profissionalRepository)
        +atendimentosPorProfissional(LocalDate de, LocalDate ate, boolean apenasConcluidos) List
        +atendimentosDoProfissional(Long profissionalId, LocalDate de, LocalDate ate, boolean apenasConcluidos) AtendimentosPorProfissionalResponse
        +atendimentosPorModalidade(LocalDate de, LocalDate ate, boolean apenasConcluidos) List
        -todosOsAtendimentos() List
    }
    class FiltrosConsulta {
        <<utility>>
        -EM_ABERTO Set$
        +REALIZADA Predicate$
        +EM_ABERTO_AGORA Predicate$
        +todas() Predicate$
        +porStatus(StatusConsulta status) Predicate$
        +porTipo(TipoConsulta tipo) Predicate$
        +doPaciente(Long pacienteId) Predicate$
        +doProfissional(Long profissionalId) Predicate$
        +comPrioridade(PrioridadeAtendimento prioridade) Predicate$
        +comPrioridadeMinima(PrioridadeAtendimento minima) Predicate$
        +noPeriodo(LocalDate de, LocalDate ate) Predicate$
        +realizadasNoPeriodo(LocalDate de, LocalDate ate) Predicate$
        +montar(StatusConsulta status, TipoConsulta tipo, Long pacienteId, Long profissionalId, LocalDate de, LocalDate ate, PrioridadeAtendimento prioridade) Predicate$
        -FiltrosConsulta()
    }
    class OrdenacaoConsulta {
        <<utility>>
        +DATA_HORA Comparator$
        +PRIORIDADE_MAIS_URGENTE Comparator$
        +PACIENTE Comparator$
        +PROFISSIONAL Comparator$
        +STATUS Comparator$
        +FILA_EMERGENCIA Comparator$
        +de(CriterioOrdenacaoConsulta criterio, boolean inverter) Comparator$
        -OrdenacaoConsulta()
    }
    class IndicadoresConsulta {
        <<utility>>
        +realizadasNoPeriodo(Collection consultas, LocalDate de, LocalDate ate) ConsultasRealizadasResponse$
        -IndicadoresConsulta()
    }
    class IndicadoresAtendimento {
        <<utility>>
        +CIRURGIA String$
        +MODALIDADES List$
        -NAO_REALIZADOS Set$
        -CONCLUIDOS Set$
        +MODALIDADE Function$
        +PROFISSIONAL Function$
        +REALIZAVEL Predicate$
        +CONCLUIDO Predicate$
        +filtro(LocalDate de, LocalDate ate, boolean apenasConcluidos) Predicate$
        +porProfissional(Collection atendimentos, Predicate filtro) List$
        +porModalidade(Collection atendimentos, Predicate filtro) List$
        +semAtendimentos(Profissional profissional) AtendimentosPorProfissionalResponse$
        -completarModalidades(Map contagem) Map$
        -IndicadoresAtendimento()
    }
    class ChaveProfissional {
        <<record>>
        +id Long
        +nome String
        +tipo) String
    }
    class IntervalosAgenda {
        <<utility>>
        +CONSULTA Duration$
        +CIRURGIA Duration$
        -IntervalosAgenda()
        +sobrepostos(LocalDateTime inicioA, Duration duracaoA, LocalDateTime inicioB, Duration duracaoB) boolean$
    }
    class CompatibilidadeProfissional {
        <<utility>>
        -CompatibilidadeProfissional()
        +exigirClinicoGeral(Profissional profissional) MedicoClinicoGeral$
        +exigirEspecialista(Profissional profissional, Especialidade especialidade) MedicoEspecialista$
        +exigirCirurgiao(Profissional profissional) Cirurgiao$
        -desproxiar(Profissional profissional) Object$
    }
    class ConsultaRepository {
        <<reference>>
    }
    class PacienteRepository {
        <<reference>>
    }
    class ProcedimentoCirurgicoRepository {
        <<reference>>
    }
    class ProfissionalRepository {
        <<reference>>
    }
    IndicadoresAtendimento ..> ChaveProfissional : record interno
    ConsultaController ..> ConsultaService
    ConsultaController ..> FiltrosConsulta
    ConsultaController ..> OrdenacaoConsulta
    ConsultaService ..> ConsultaRepository
    ConsultaService ..> DisponibilidadeAtendimento
    ConsultaService ..> IndicadoresConsulta
    ConsultaService ..> PacienteRepository
    ConsultaService ..> ProfissionalRepository
    DisponibilidadeAtendimento ..> ConsultaRepository
    DisponibilidadeAtendimento ..> IntervalosAgenda
    DisponibilidadeAtendimento ..> ProcedimentoCirurgicoRepository
    IndicadoresProfissionalController ..> IndicadoresProfissionalService
    IndicadoresProfissionalService ..> ConsultaRepository
    IndicadoresProfissionalService ..> IndicadoresAtendimento
    IndicadoresProfissionalService ..> ProcedimentoCirurgicoRepository
    IndicadoresProfissionalService ..> ProfissionalRepository
    IndicadoresConsulta ..> FiltrosConsulta
```

## 06 | Internações e cirurgias

APIs e regras de ocupação e reserva concorrente.

```mermaid
classDiagram
    direction TB
    class InternacaoController {
        <<controller>>
        -internacaoService InternacaoService
        +InternacaoController(InternacaoService internacaoService)
        +listar() List
        +listarAtivas() List
        +listarPorPaciente(Long pacienteId) List
        +buscar(Long id) InternacaoResponse
        +registrarEntrada(InternacaoRequest req) ResponseEntity
        +alterarPrevisaoAlta(Long id, PrevisaoAltaRequest req) InternacaoResponse
        +registrarAlta(Long id, AltaRequest req) InternacaoResponse
    }
    class QuartoController {
        <<controller>>
        -quartoService QuartoService
        +QuartoController(QuartoService quartoService)
        +listar(StatusQuarto status, TipoQuarto tipo, Integer andar) List
        +consultarOcupacao() OcupacaoQuartosResponse
        +listarDisponiveis() List
        +buscar(Long id) QuartoResponse
        +cadastrar(QuartoRequest req) ResponseEntity
        +atualizar(Long id, QuartoRequest req) QuartoResponse
        +alterarStatus(Long id, QuartoStatusRequest req) QuartoResponse
        +excluir(Long id) ResponseEntity
    }
    class SalaCirurgicaController {
        <<controller>>
        -salaService SalaCirurgicaService
        +SalaCirurgicaController(SalaCirurgicaService salaService)
        +listar() List
        +cadastrar(SalaCirurgicaRequest request) ResponseEntity
    }
    class ProcedimentoCirurgicoController {
        <<controller>>
        -procedimentoService ProcedimentoCirurgicoService
        +ProcedimentoCirurgicoController(ProcedimentoCirurgicoService procedimentoService)
        +listar() List
        +listarCirurgioes() List
        +listarPorInternacao(Long internacaoId) List
        +listarPorPaciente(Long pacienteId) List
        +buscar(Long id) ProcedimentoResponse
        +agendar(ProcedimentoRequest req) ResponseEntity
        +registrarPreOperatorio(Long id, ObservacoesRequest req) ProcedimentoResponse
        +iniciar(Long id) ProcedimentoResponse
        +concluir(Long id, ObservacoesRequest req) ProcedimentoResponse
        +cancelar(Long id) ProcedimentoResponse
    }
    class InternacaoService {
        <<service>>
        -internacaoRepository InternacaoRepository
        -profissionalRepository ProfissionalRepository
        -quartoRepository QuartoRepository
        -procedimentoRepository ProcedimentoCirurgicoRepository
        +InternacaoService(InternacaoRepository internacaoRepository, ProfissionalRepository profissionalRepository, QuartoRepository quartoRepository, ProcedimentoCirurgicoRepository procedimentoRepository)
        +listar() List
        +listarAtivas() List
        +listarPorPaciente(Long pacienteId) List
        +buscar(Long id) InternacaoResponse
        +registrarEntrada(InternacaoRequest req) InternacaoResponse
        +alterarPrevisaoAlta(Long id, LocalDate novaData) InternacaoResponse
        +registrarAlta(Long id, LocalDate dataAlta) InternacaoResponse
        -obter(Long id) Internacao
        -obterParaAtualizar(Long id) Internacao
    }
    class QuartoService {
        <<service>>
        -quartoRepository QuartoRepository
        -internacaoRepository InternacaoRepository
        +QuartoService(QuartoRepository quartoRepository, InternacaoRepository internacaoRepository)
        +listar() List
        +listar(StatusQuarto status, TipoQuarto tipo, Integer andar) List
        +listarDisponiveis() List
        +consultarOcupacao() OcupacaoQuartosResponse
        -filtrar(Predicate criterio) List
        +buscar(Long id) QuartoResponse
        +cadastrar(QuartoRequest req) QuartoResponse
        +atualizar(Long id, QuartoRequest req) QuartoResponse
        +alterarStatus(Long id, StatusQuarto novoStatus) QuartoResponse
        +excluir(Long id) void
        -obter(Long id) Quarto
        -obterParaAtualizar(Long id) Quarto
    }
    class SalaCirurgicaService {
        <<service>>
        -salaRepository SalaCirurgicaRepository
        +SalaCirurgicaService(SalaCirurgicaRepository salaRepository)
        +listarAtivas() List
        +cadastrar(SalaCirurgicaRequest request) SalaCirurgicaResponse
    }
    class ProcedimentoCirurgicoService {
        <<service>>
        ~DURACAO_PADRAO Duration$
        -ATIVOS List$
        -procedimentoRepository ProcedimentoCirurgicoRepository
        -internacaoRepository InternacaoRepository
        -consultaRepository ConsultaRepository
        -disponibilidade DisponibilidadeAtendimento
        -cirurgiaoRepository CirurgiaoRepository
        -salaRepository SalaCirurgicaRepository
        +ProcedimentoCirurgicoService(ProcedimentoCirurgicoRepository procedimentoRepository, InternacaoRepository internacaoRepository, ConsultaRepository consultaRepository, CirurgiaoRepository cirurgiaoRepository, SalaCirurgicaRepository salaRepository, DisponibilidadeAtendimento disponibilidade)
        +listarCirurgioes() List
        +listar() List
        +listarPorInternacao(Long internacaoId) List
        +listarPorPaciente(Long pacienteId) List
        +buscar(Long id) ProcedimentoResponse
        +agendar(ProcedimentoRequest req) ProcedimentoResponse
        +registrarObservacoesPreOperatorias(Long id, String observacoes) ProcedimentoResponse
        +iniciar(Long id) ProcedimentoResponse
        +concluir(Long id, String observacoesPos) ProcedimentoResponse
        +cancelar(Long id) ProcedimentoResponse
        -obterParaAtualizar(Long id) ProcedimentoCirurgico
        -obter(Long id) ProcedimentoCirurgico
    }
    class FiltrosQuarto {
        <<utility>>
        +porStatus(StatusQuarto status) Predicate$
        +porTipo(TipoQuarto tipo) Predicate$
        +porAndar(Integer andar) Predicate$
        +disponiveis() Predicate$
        +montar(StatusQuarto status, TipoQuarto tipo, Integer andar) Predicate$
    }
    class CirurgiaoRepository {
        <<reference>>
    }
    class CompatibilidadeProfissional {
        <<reference>>
    }
    class ConsultaRepository {
        <<reference>>
    }
    class DisponibilidadeAtendimento {
        <<reference>>
    }
    class InternacaoRepository {
        <<reference>>
    }
    class IntervalosAgenda {
        <<reference>>
    }
    class ProcedimentoCirurgicoRepository {
        <<reference>>
    }
    class ProfissionalRepository {
        <<reference>>
    }
    class QuartoRepository {
        <<reference>>
    }
    class SalaCirurgicaRepository {
        <<reference>>
    }
    InternacaoController ..> InternacaoService
    QuartoController ..> QuartoService
    SalaCirurgicaController ..> SalaCirurgicaService
    ProcedimentoCirurgicoController ..> ProcedimentoCirurgicoService
    InternacaoService ..> InternacaoRepository
    InternacaoService ..> ProcedimentoCirurgicoRepository
    InternacaoService ..> ProfissionalRepository
    InternacaoService ..> QuartoRepository
    QuartoService ..> FiltrosQuarto
    QuartoService ..> InternacaoRepository
    QuartoService ..> QuartoRepository
    SalaCirurgicaService ..> SalaCirurgicaRepository
    ProcedimentoCirurgicoService ..> CirurgiaoRepository
    ProcedimentoCirurgicoService ..> CompatibilidadeProfissional
    ProcedimentoCirurgicoService ..> ConsultaRepository
    ProcedimentoCirurgicoService ..> DisponibilidadeAtendimento
    ProcedimentoCirurgicoService ..> InternacaoRepository
    ProcedimentoCirurgicoService ..> IntervalosAgenda
    ProcedimentoCirurgicoService ..> ProcedimentoCirurgicoRepository
    ProcedimentoCirurgicoService ..> SalaCirurgicaRepository
```

## 07 | Pacientes e profissionais

CRUD e histórico médico. Factory cria as subclasses de profissionais.

```mermaid
classDiagram
    direction TB
    class PacienteController {
        <<controller>>
        -pacienteService PacienteService
        -historicoService HistoricoMedicoService
        +PacienteController(PacienteService pacienteService, HistoricoMedicoService historicoService)
        +listar() List
        +buscar(Long id) PacienteResponse
        +cadastrar(PacienteRequest req) ResponseEntity
        +atualizar(Long id, PacienteRequest req) PacienteResponse
        +excluir(Long id) ResponseEntity
        +consultarHistorico(Long id) HistoricoMedicoResponse
        +adicionarInformacao(Long id, InformacaoRequest req) ResponseEntity
    }
    class ProfissionalController {
        <<controller>>
        -profissionalService ProfissionalService
        +ProfissionalController(ProfissionalService profissionalService)
        +listarTodos() List
        +buscarPorId(Long id) ProfissionalResponse
        +cadastrar(ProfissionalDTO dto) ResponseEntity
        +atualizar(Long id, ProfissionalDTO dto) ProfissionalResponse
        +excluir(Long id) ResponseEntity
        +buscarPorEspecialidade(Especialidade especialidade) List
        +procedimentosDoCirurgiao(Long id, StatusProcedimento status) List
    }
    class ProfissionalViewController {
        <<controller>>
        -profissionalService ProfissionalService
        +ProfissionalViewController(ProfissionalService profissionalService)
        +listarProfissionais(Model model) String
        +indicadores(Model model) String
        +editarProfissional(Long id, Model model) String
    }
    class PacienteService {
        <<service>>
        -pacienteRepository PacienteRepository
        -historicoRepository HistoricoMedicoRepository
        -internacaoRepository InternacaoRepository
        -consultaRepository ConsultaRepository
        -profissionalRepository ProfissionalRepository
        -usuarioRepository UsuarioRepository
        +PacienteService(PacienteRepository pacienteRepository, HistoricoMedicoRepository historicoRepository, InternacaoRepository internacaoRepository, ConsultaRepository consultaRepository, ProfissionalRepository profissionalRepository, UsuarioRepository usuarioRepository)
        +listar() List
        +buscar(Long id) PacienteResponse
        +cadastrar(PacienteRequest req) PacienteResponse
        +atualizar(Long id, PacienteRequest req) PacienteResponse
        +atualizarContatoPorEmail(String email, String telefone, String endereco) PacienteResponse
        +buscarPorEmail(String email) PacienteResponse
        +completarCadastro(String email, String nome, String cpf, LocalDate dataNascimento, String telefone, String endereco) PacienteResponse
        +excluir(Long id) void
        +adicionarInformacao(Long pacienteId, InformacaoRequest req) void
        ~obter(Long id) Paciente
        -normalizar(String email) String
    }
    class ProfissionalService {
        <<service>>
        -profissionalRepository ProfissionalRepository
        -consultaRepository ConsultaRepository
        -internacaoRepository InternacaoRepository
        -procedimentoRepository ProcedimentoCirurgicoRepository
        -pacienteRepository PacienteRepository
        -usuarioRepository UsuarioRepository
        +ProfissionalService(ProfissionalRepository profissionalRepository, ConsultaRepository consultaRepository, InternacaoRepository internacaoRepository, ProcedimentoCirurgicoRepository procedimentoRepository, PacienteRepository pacienteRepository, UsuarioRepository usuarioRepository)
        +listarTodos() List
        +buscarPorId(Long id) Optional
        +buscarPorEspecialidade(Especialidade especialidade) List
        +salvar(Profissional profissional) Profissional
        +atualizar(Long id, ProfissionalDTO dto) Profissional
        +atualizarContatoPorEmail(String email, String nome, String telefone) Profissional
        +excluir(Long id) void
        +listarProcedimentosDoCirurgiao(Long id, StatusProcedimento status) List
    }
    class HistoricoMedicoService {
        <<service>>
        -historicoRepository HistoricoMedicoRepository
        -consultaRepository ConsultaRepository
        -internacaoRepository InternacaoRepository
        -procedimentoRepository ProcedimentoCirurgicoRepository
        +HistoricoMedicoService(HistoricoMedicoRepository historicoRepository, ConsultaRepository consultaRepository, InternacaoRepository internacaoRepository, ProcedimentoCirurgicoRepository procedimentoRepository)
        +consultar(Long pacienteId) HistoricoMedicoResponse
    }
    class ProfissionalFactory {
        <<factory>>
        +criar(ProfissionalDTO dto) Profissional$
    }
    class ConsultaRepository {
        <<reference>>
    }
    class HistoricoMedicoRepository {
        <<reference>>
    }
    class InternacaoRepository {
        <<reference>>
    }
    class PacienteRepository {
        <<reference>>
    }
    class ProcedimentoCirurgicoRepository {
        <<reference>>
    }
    class ProfissionalRepository {
        <<reference>>
    }
    class UsuarioRepository {
        <<reference>>
    }
    PacienteController ..> HistoricoMedicoService
    PacienteController ..> PacienteService
    ProfissionalController ..> ProfissionalFactory
    ProfissionalController ..> ProfissionalService
    ProfissionalViewController ..> ProfissionalService
    PacienteService ..> ConsultaRepository
    PacienteService ..> HistoricoMedicoRepository
    PacienteService ..> InternacaoRepository
    PacienteService ..> PacienteRepository
    PacienteService ..> ProfissionalRepository
    PacienteService ..> UsuarioRepository
    ProfissionalService ..> ConsultaRepository
    ProfissionalService ..> InternacaoRepository
    ProfissionalService ..> PacienteRepository
    ProfissionalService ..> ProcedimentoCirurgicoRepository
    ProfissionalService ..> ProfissionalRepository
    ProfissionalService ..> UsuarioRepository
    HistoricoMedicoService ..> ConsultaRepository
    HistoricoMedicoService ..> HistoricoMedicoRepository
    HistoricoMedicoService ..> InternacaoRepository
    HistoricoMedicoService ..> ProcedimentoCirurgicoRepository
```

## 08 | Autenticação, páginas e configuração

Login, cadastro, perfis e componentes de suporte da interface.

```mermaid
classDiagram
    direction TB
    class SecureLoginController {
        <<controller>>
        -log Logger$
        -EMAIL_REGEX String$
        -cadastroService CadastroService
        -profissionalRepository ProfissionalRepository
        -profissionalService ProfissionalService
        -consultaService ConsultaService
        -rotulos Rotulos
        -codigoConviteDoutor String
        +SecureLoginController(CadastroService cadastroService, ProfissionalRepository profissionalRepository, ProfissionalService profissionalService, ConsultaService consultaService, Rotulos rotulos, String codigoConviteDoutor)
        +login() String
        +home() String
        +register() String
        +registerPaciente() String
        +registerDoutor(Model model) String
        +handleRegisterPaciente(String nome, String cpf, String dataNascimento, String telefone, String email, String endereco, String senha, RedirectAttributes ra) String
        +handleRegisterDoutor(String nome, String cpf, String especialidade, String registroProfissional, String telefone, String email, String senha, String codigoConvite, RedirectAttributes ra) String
        -conviteValido(String informado) boolean
        +perfilDoutor(Authentication authentication, Model model) String
        +atualizarPerfilDoutor(Authentication authentication, String nome, String telefone, RedirectAttributes ra) String
        -cargo(ProfissionalResponse p) String
        -erro(RedirectAttributes ra, String mensagem, String pagina, Map dados) String
        +consultas(Model model) String
        +internacoes(Model model) String
        +cadastrarProfissional() String
    }
    class PacienteViewController {
        <<controller>>
        -pacienteService PacienteService
        -historicoService HistoricoMedicoService
        +PacienteViewController(PacienteService pacienteService, HistoricoMedicoService historicoService)
        +perfil(Authentication authentication, Model model) String
        +atualizarContato(Authentication authentication, String telefone, String endereco, RedirectAttributes ra) String
        +completar(Authentication authentication, Model model) String
        +salvarCadastro(Authentication authentication, String nome, String cpf, String dataNascimento, String telefone, String endereco, RedirectAttributes ra) String
    }
    class GestaoViewController {
        <<controller>>
        +pacientes(Model model) String
        +quartos(Model model) String
        +procedimentos(Model model) String
    }
    class NavbarAdvice {
        <<controller>>
        +logado(Authentication authentication) boolean
        +ehPaciente(Authentication authentication) boolean
        +perfilUrl(Authentication authentication) String
    }
    class CadastroService {
        <<service>>
        -usuarioRepository UsuarioRepository
        -profissionalRepository ProfissionalRepository
        -pacienteRepository PacienteRepository
        -passwordEncoder PasswordEncoder
        +CadastroService(UsuarioRepository usuarioRepository, ProfissionalRepository profissionalRepository, PacienteRepository pacienteRepository, PasswordEncoder passwordEncoder)
        +cadastrarDoutor(String nome, String cpf, String especialidade, String crm, String telefone, String email, String senha) void
        +cadastrarPaciente(String nome, String cpf, LocalDate dataNascimento, String telefone, String endereco, String email, String senha) void
    }
    class CustomUserDetailsService {
        <<service>>
        -usuarioRepository UsuarioRepository
        +CustomUserDetailsService(UsuarioRepository usuarioRepository)
        +loadUserByUsername(String email) UserDetails
    }
    class SecurityConfig {
        <<configuration>>
        +securityFilterChain(HttpSecurity http) SecurityFilterChain
        +passwordEncoder() PasswordEncoder
    }
    class Rotulos {
        <<configuration>>
        -TEXTOS Map$
        +de(Enum valor) String
    }
    class AgendaConsultas {
        <<record>>
        +proximas List
        +anteriores) List
        -EM_ABERTO Set$
        +de(List consultas) AgendaConsultas$
    }
    class MedTechApplication {
        <<application>>
        +main(String[] args) void$
    }
    class ConsultaService {
        <<reference>>
    }
    class HistoricoMedicoService {
        <<reference>>
    }
    class PacienteRepository {
        <<reference>>
    }
    class PacienteService {
        <<reference>>
    }
    class ProfissionalRepository {
        <<reference>>
    }
    class ProfissionalService {
        <<reference>>
    }
    class UserDetailsService {
        <<reference>>
    }
    class UsuarioRepository {
        <<reference>>
    }
    CustomUserDetailsService ..|> UserDetailsService
    SecureLoginController ..> AgendaConsultas
    SecureLoginController ..> CadastroService
    SecureLoginController ..> ConsultaService
    SecureLoginController ..> ProfissionalRepository
    SecureLoginController ..> ProfissionalService
    SecureLoginController ..> Rotulos
    PacienteViewController ..> AgendaConsultas
    PacienteViewController ..> HistoricoMedicoService
    PacienteViewController ..> PacienteService
    CadastroService ..> PacienteRepository
    CadastroService ..> ProfissionalRepository
    CadastroService ..> UsuarioRepository
    CustomUserDetailsService ..> UsuarioRepository
```

## 09 | Repositórios de dados

Interfaces Spring Data; operações CRUD são herdadas de JpaRepository<T, Long>.

```mermaid
classDiagram
    direction TB
    class CirurgiaoRepository {
        <<interface>>
        +findAllByOrderByNomeAsc() List
    }
    class ConsultaRepository {
        <<interface>>
        +findByPacienteIdOrderByDataDescHorarioDesc(Long pacienteId) List
        +findByProfissionalIdOrderByDataDescHorarioDesc(Long profissionalId) List
        +findByStatus(StatusConsulta status) List
        +findAllComProfissional() List
        +existsByPacienteId(Long pacienteId) boolean
        +existsByProfissionalId(Long profissionalId) boolean
        +findByProfissionalIdAndData(Long profissionalId, LocalDate data) List
        +findByPacienteIdAndData(Long pacienteId, LocalDate data) List
        +buscarProfissionalParaAgendar(Long id) Optional
        +buscarPacienteParaAgendar(Long id) Optional
        +buscarParaAtualizar(Long id) Optional
    }
    class HistoricoMedicoRepository {
        <<interface>>
        +findByPacienteId(Long pacienteId) Optional
    }
    class InternacaoRepository {
        <<interface>>
        +existsByPacienteId(Long pacienteId) boolean
        +existsByQuartoId(Long quartoId) boolean
        +existsByProfissionalId(Long profissionalId) boolean
        +existsByPacienteIdAndDataEfetivaAltaIsNull(Long pacienteId) boolean
        +findByDataEfetivaAltaIsNullOrderByDataEntradaDesc() List
        +findByPacienteIdOrderByDataEntradaDesc(Long pacienteId) List
        +buscarPacienteParaInternar(Long id) Optional
        +buscarParaAtualizar(Long id) Optional
    }
    class PacienteRepository {
        <<interface>>
        +findByEmail(String email) Optional
        +existsByCpf(String cpf) boolean
        +existsByEmail(String email) boolean
        +existsByCpfAndIdNot(String cpf, Long id) boolean
        +existsByEmailAndIdNot(String email, Long id) boolean
    }
    class ProcedimentoCirurgicoRepository {
        <<interface>>
        +buscarParaAtualizar(Long id) Optional
        +findByInternacaoIdOrderByDataHoraDesc(Long internacaoId) List
        +findByInternacaoPacienteIdOrderByDataHoraDesc(Long pacienteId) List
        +findByCirurgiaoIdOrderByDataHoraDesc(Long cirurgiaoId) List
        +findAllComCirurgiao() List
        +existsByCirurgiaoId(Long cirurgiaoId) boolean
        +existsByInternacaoIdAndStatusIn(Long internacaoId, Collection status) boolean
        +contarConflitosDoCirurgiao(Long cirurgiaoId, Collection status, LocalDateTime inicio, LocalDateTime fim) long
        +contarConflitosDaSala(Long salaId, Collection status, LocalDateTime inicio, LocalDateTime fim) long
        +contarConflitosDoPaciente(Long pacienteId, Collection status, LocalDateTime inicio, LocalDateTime fim) long
    }
    class ProfissionalRepository {
        <<interface>>
        +findByEspecialidade(Especialidade especialidade) List
        +findByEmail(String email) Optional
        +existsByCrm(String crm) boolean
        +existsByEmail(String email) boolean
        +existsByCpf(String cpf) boolean
        +existsByEmailAndIdNot(String email, Long id) boolean
        +existsByCpfAndIdNot(String cpf, Long id) boolean
        +existsByCrmAndIdNot(String crm, Long id) boolean
    }
    class QuartoRepository {
        <<interface>>
        +existsByNumero(int numero) boolean
        +existsByNumeroAndIdNot(int numero, Long id) boolean
        +findByIdParaAtualizar(Long id) Optional
    }
    class SalaCirurgicaRepository {
        <<interface>>
        +buscarParaReservar(Long id) Optional
        +existsByNomeIgnoreCase(String nome) boolean
        +findByAtivaTrueOrderByNomeAsc() List
    }
    class UsuarioRepository {
        <<interface>>
        +findByEmail(String email) Optional
        +existsByEmail(String email) boolean
    }
    class Cirurgiao {
        <<reference>>
    }
    class Consulta {
        <<reference>>
    }
    class HistoricoMedico {
        <<reference>>
    }
    class Internacao {
        <<reference>>
    }
    class JpaRepository {
        <<reference>>
    }
    class Paciente {
        <<reference>>
    }
    class ProcedimentoCirurgico {
        <<reference>>
    }
    class Profissional {
        <<reference>>
    }
    class Quarto {
        <<reference>>
    }
    class SalaCirurgica {
        <<reference>>
    }
    class Usuario {
        <<reference>>
    }
    CirurgiaoRepository --|> JpaRepository
    ConsultaRepository --|> JpaRepository
    HistoricoMedicoRepository --|> JpaRepository
    InternacaoRepository --|> JpaRepository
    PacienteRepository --|> JpaRepository
    ProcedimentoCirurgicoRepository --|> JpaRepository
    ProfissionalRepository --|> JpaRepository
    QuartoRepository --|> JpaRepository
    SalaCirurgicaRepository --|> JpaRepository
    UsuarioRepository --|> JpaRepository
    CirurgiaoRepository ..> Cirurgiao
    ConsultaRepository ..> Consulta
    ConsultaRepository ..> Paciente
    ConsultaRepository ..> Profissional
    HistoricoMedicoRepository ..> HistoricoMedico
    InternacaoRepository ..> Internacao
    InternacaoRepository ..> Paciente
    PacienteRepository ..> Paciente
    ProcedimentoCirurgicoRepository ..> ProcedimentoCirurgico
    ProfissionalRepository ..> Profissional
    QuartoRepository ..> Quarto
    SalaCirurgicaRepository ..> SalaCirurgica
    UsuarioRepository ..> Usuario
```

## 10 | Exceções

Hierarquia de exceções e tratamento HTTP centralizado.

```mermaid
classDiagram
    direction TB
    class AtendimentoIndisponivelException {
        <<exception>>
        +AtendimentoIndisponivelException(String mensagem)
        +profissionalOcupado(LocalDate data, LocalTime horario) AtendimentoIndisponivelException$
        +pacienteOcupado(LocalDate data, LocalTime horario) AtendimentoIndisponivelException$
    }
    class GlobalExceptionHandler {
        <<exception>>
        +tratarIntegridade(org.springframework.dao.DataIntegrityViolationException exception) ResponseEntity
        +tratarIllegalArgument(IllegalArgumentException exception) ResponseEntity
        +tratarNaoEncontrado(RecursoNaoEncontradoException exception) ResponseEntity
        +tratarRegraNegocio(RegraNegocioException exception) ResponseEntity
        +tratarCorpoIlegivel(HttpMessageNotReadableException exception) ResponseEntity
        +tratarValidacoes(MethodArgumentNotValidException exception) ResponseEntity
    }
    class ProfissionalIncompativelException {
        <<exception>>
        +ProfissionalIncompativelException(String mensagem)
    }
    class QuartoSemVagasException {
        <<exception>>
        +QuartoSemVagasException(int numero)
    }
    class RecursoNaoEncontradoException {
        <<exception>>
        +RecursoNaoEncontradoException(String mensagem)
    }
    class RegraNegocioException {
        <<exception>>
        +RegraNegocioException(String mensagem)
    }
    class RuntimeException {
        <<reference>>
    }
    AtendimentoIndisponivelException --|> RegraNegocioException
    ProfissionalIncompativelException --|> RegraNegocioException
    QuartoSemVagasException --|> RegraNegocioException
    RecursoNaoEncontradoException --|> RuntimeException
    RegraNegocioException --|> RuntimeException
    GlobalExceptionHandler ..> RecursoNaoEncontradoException
    GlobalExceptionHandler ..> RegraNegocioException
```

## 11 | Enumerações

Estados, tipos, especialidades, prioridade e critérios de ordenação.

```mermaid
classDiagram
    direction TB
    class CriterioOrdenacaoConsulta {
        <<enumeration>>
        DATA_HORA
        PRIORIDADE
        PACIENTE
        PROFISSIONAL
        STATUS
    }
    class Especialidade {
        <<enumeration>>
        CARDIOLOGIA
        NEUROLOGIA
        ORTOPEDIA
        DERMATOLOGIA
        PEDIATRIA
        OFTALMOLOGIA
        PSIQUIATRIA
        ENDOCRINOLOGIA
        GINECOLOGIA
        UROLOGIA
    }
    class PrioridadeAtendimento {
        <<enumeration>>
        BAIXA
        MODERADA
        ALTA
        CRITICA
    }
    class StatusConsulta {
        <<enumeration>>
        AGENDADA
        CONFIRMADA
        EM_ATENDIMENTO
        CONCLUIDA
        CANCELADA
        NAO_COMPARECEU
    }
    class StatusProcedimento {
        <<enumeration>>
        AGENDADO
        EM_ANDAMENTO
        CONCLUIDO
        CANCELADO
    }
    class StatusQuarto {
        <<enumeration>>
        DISPONIVEL
        OCUPADO
        MANUTENCAO
    }
    class TipoCirurgia {
        <<enumeration>>
        ELETIVA
        URGENCIA
        EMERGENCIA
    }
    class TipoConsulta {
        <<enumeration>>
        ROTINA
        ESPECIALIZADA
        EMERGENCIA
    }
    class TipoQuarto {
        <<enumeration>>
        ENFERMARIA
        APARTAMENTO
        UTI
        -capacidadeMaxima int
        ~TipoQuarto(int capacidadeMaxima)
        +getCapacidadeMaxima() int
    }
    class TipoUsuario {
        <<enumeration>>
        PACIENTE
        DOUTOR
    }
```

## 12 | DTOs de consultas e indicadores

Objetos de entrada e saída da API REST.

```mermaid
classDiagram
    direction TB
    class AtendimentosPorModalidadeResponse {
        <<record>>
        +modalidade String
        +total) long
    }
    class AtendimentosPorProfissionalResponse {
        <<record>>
        +profissionalId Long
        +nome String
        +tipo String
        +total long
        +porModalidade) Map
    }
    class ConsultaRequest {
        <<record>>
        +pacienteId Long
        +profissionalId Long
        +data LocalDate
        +horario LocalTime
        +motivo String
        +observacoesMedicas String
        +tipo TipoConsulta
        +especialidade Especialidade
        +prioridade) PrioridadeAtendimento
    }
    class ConsultaResponse {
        <<record>>
        +id Long
        +pacienteId Long
        +pacienteNome String
        +profissionalId Long
        +profissionalNome String
        +data LocalDate
        +horario LocalTime
        +motivo String
        +observacoesMedicas String
        +status StatusConsulta
        +tipo TipoConsulta
        +especialidade Especialidade
        +prioridade PrioridadeAtendimento
        +especialidadeEncaminhada) Especialidade
        +de(Consulta consulta) ConsultaResponse$
    }
    class ConsultasRealizadasResponse {
        <<record>>
        +de LocalDate
        +ate LocalDate
        +total long
        +porTipo) Map
    }
    class EncaminhamentoRequest {
        <<record>>
        +especialidade) Especialidade
    }
    class ObservacoesRequest {
        <<record>>
        +observacoes) String
    }
```

## 13 | DTOs de pacientes e profissionais

Objetos de entrada, respostas e histórico.

```mermaid
classDiagram
    direction TB
    class HistoricoMedicoResponse {
        <<record>>
        +pacienteId Long
        +pacienteNome String
        +informacoesRelevantes String
        +consultas List
        +internacoes List
        +procedimentos) List
    }
    class InformacaoRequest {
        <<record>>
        +informacao) String
    }
    class PacienteRequest {
        <<record>>
        +nome String
        +cpf String
        +dataNascimento LocalDate
        +telefone String
        +endereco String
        +email) String
    }
    class PacienteResponse {
        <<record>>
        +id Long
        +nome String
        +cpf String
        +dataNascimento LocalDate
        +telefone String
        +endereco String
        +email) String
        +cpfFormatado() String
        +de(Paciente p) PacienteResponse$
    }
    class ProfissionalDTO {
        <<DTO>>
        -tipo String
        -nome String
        -cpf String
        -email String
        -telefone String
        -crm String
        -especialidade Especialidade
        +ProfissionalDTO()
        +getTipo() String
        +setTipo(String tipo) void
        +getNome() String
        +setNome(String nome) void
        +getCpf() String
        +setCpf(String cpf) void
        +getEmail() String
        +setEmail(String email) void
        +getTelefone() String
        +setTelefone(String telefone) void
        +getCrm() String
        +setCrm(String crm) void
        +getEspecialidade() Especialidade
        +setEspecialidade(Especialidade especialidade) void
    }
    class ProfissionalResponse {
        <<record>>
        +id Long
        +tipo String
        +nome String
        +cpf String
        +email String
        +telefone String
        +crm String
        +especialidade) Especialidade
        +de(Profissional profissional) ProfissionalResponse$
    }
    class ProfissionalResumoResponse {
        <<record>>
        +id Long
        +nome String
        +crm) String
        +de(Profissional p) ProfissionalResumoResponse$
    }
```

## 14 | DTOs hospitalares

Internações, procedimentos, salas, quartos e altas.

```mermaid
classDiagram
    direction TB
    class AltaRequest {
        <<record>>
        +dataAlta) LocalDate
    }
    class InternacaoRequest {
        <<record>>
        +pacienteId Long
        +profissionalId Long
        +quartoId Long
        +dataEntrada LocalDate
        +dataPrevistaAlta LocalDate
        +observacoes) String
    }
    class InternacaoResponse {
        <<record>>
        +id Long
        +pacienteId Long
        +pacienteNome String
        +profissionalId Long
        +profissionalNome String
        +quartoId Long
        +quartoNumero int
        +dataEntrada LocalDate
        +dataPrevistaAlta LocalDate
        +dataEfetivaAlta LocalDate
        +ativa boolean
        +observacoes) String
        +de(Internacao i) InternacaoResponse$
    }
    class OcupacaoQuartosResponse {
        <<record>>
        +total long
        +disponiveis long
        +ocupados long
        +emManutencao) long
    }
    class PrevisaoAltaRequest {
        <<record>>
        +dataPrevistaAlta) LocalDate
    }
    class ProcedimentoRequest {
        <<record>>
        +internacaoId Long
        +cirurgiaoId Long
        +descricao String
        +dataHora LocalDateTime
        +observacoesPreOperatorias String
        +tipo TipoCirurgia
        +salaCirurgicaId) Long
        +ProcedimentoRequest(Long internacaoId, Long cirurgiaoId, String descricao, LocalDateTime dataHora, String observacoesPreOperatorias, TipoCirurgia tipo)
        +ProcedimentoRequest(Long internacaoId, Long cirurgiaoId, String descricao, LocalDateTime dataHora, String observacoesPreOperatorias)
    }
    class ProcedimentoResponse {
        <<record>>
        +id Long
        +internacaoId Long
        +pacienteId Long
        +pacienteNome String
        +cirurgiaoId Long
        +cirurgiaoNome String
        +salaCirurgicaId Long
        +salaCirurgicaNome String
        +descricao String
        +tipo TipoCirurgia
        +dataHora LocalDateTime
        +dataHoraInicioEfetivo LocalDateTime
        +dataHoraFimEfetivo LocalDateTime
        +status StatusProcedimento
        +observacoesPreOperatorias String
        +observacoesPosOperatorias) String
        +de(ProcedimentoCirurgico p) ProcedimentoResponse$
    }
    class QuartoRequest {
        <<record>>
        +numero int
        +andar int
        +capacidadeMaxima int
        +tipo) TipoQuarto
        +QuartoRequest(int numero, int andar, int capacidadeMaxima)
    }
    class QuartoResponse {
        <<record>>
        +id Long
        +numero int
        +andar int
        +tipo TipoQuarto
        +capacidadeMaxima int
        +ocupacaoAtual int
        +vagasDisponiveis int
        +status) StatusQuarto
        +de(Quarto q) QuartoResponse$
    }
    class QuartoStatusRequest {
        <<record>>
        +status) StatusQuarto
    }
    class SalaCirurgicaRequest {
        <<record>>
        +nome) String
    }
    class SalaCirurgicaResponse {
        <<record>>
        +id Long
        +nome String
        +ativa) boolean
        +de(SalaCirurgica sala) SalaCirurgicaResponse$
    }
```

## Apêndice — índice técnico e assinaturas completas

Dependências internas obtidas por referências a tipos no código; não representam chamadas individuais. Métodos herdados e acessores implícitos de records não foram duplicados.

### `MedTechApplication`

Pacote: `app` · Fonte: `MedTechApplication.java`

```text
+main(String[] args) : void {static}
```

Dependências internas: nenhuma identificada.

### `Rotulos`

Pacote: `config` · Fonte: `config/Rotulos.java`

```text
-TEXTOS : Map<String, String> {static}
+de(Enum<?> valor) : String
```

Dependências internas: nenhuma identificada.

### `SecurityConfig`

Pacote: `config` · Fonte: `config/SecurityConfig.java`

```text
+securityFilterChain(HttpSecurity http) : SecurityFilterChain
+passwordEncoder() : PasswordEncoder
```

Dependências internas: nenhuma identificada.

### `ConsultaController`

Pacote: `controller` · Fonte: `controller/ConsultaController.java`

```text
-consultaService : ConsultaService
+ConsultaController(ConsultaService consultaService)
+listar(StatusConsulta status, TipoConsulta tipo, Long pacienteId, Long profissionalId, PrioridadeAtendimento prioridade, LocalDate de, LocalDate ate, CriterioOrdenacaoConsulta ordenarPor, boolean inverter) : List<ConsultaResponse>
+realizadas(LocalDate de, LocalDate ate) : ConsultasRealizadasResponse
+buscar(Long id) : ConsultaResponse
+listarPorPaciente(Long pacienteId) : List<ConsultaResponse>
+listarPorProfissional(Long profissionalId) : List<ConsultaResponse>
+agendar(ConsultaRequest req) : ResponseEntity<ConsultaResponse>
+atualizar(Long id, ConsultaRequest req) : ConsultaResponse
+cancelar(Long id) : ResponseEntity<Void>
+iniciar(Long id) : ConsultaResponse
+encaminhar(Long id, EncaminhamentoRequest req) : ConsultaResponse
+confirmar(Long id) : ConsultaResponse
+registrarNaoComparecimento(Long id) : ConsultaResponse
+concluir(Long id, ObservacoesRequest req) : ConsultaResponse
```

Dependências internas: `Consulta`, `ConsultaRequest`, `ConsultaResponse`, `ConsultaService`, `ConsultasRealizadasResponse`, `CriterioOrdenacaoConsulta`, `EncaminhamentoRequest`, `FiltrosConsulta`, `ObservacoesRequest`, `OrdenacaoConsulta`, `PrioridadeAtendimento`, `StatusConsulta`, `TipoConsulta`.

### `GestaoViewController`

Pacote: `controller` · Fonte: `controller/GestaoViewController.java`

```text
+pacientes(Model model) : String
+quartos(Model model) : String
+procedimentos(Model model) : String
```

Dependências internas: nenhuma identificada.

### `IndicadoresProfissionalController`

Pacote: `controller` · Fonte: `controller/IndicadoresProfissionalController.java`

```text
-indicadoresService : IndicadoresProfissionalService
+IndicadoresProfissionalController(IndicadoresProfissionalService indicadoresService)
+porProfissional(LocalDate de, LocalDate ate, boolean apenasConcluidos) : List<AtendimentosPorProfissionalResponse>
+doProfissional(Long profissionalId, LocalDate de, LocalDate ate, boolean apenasConcluidos) : AtendimentosPorProfissionalResponse
+porModalidade(LocalDate de, LocalDate ate, boolean apenasConcluidos) : List<AtendimentosPorModalidadeResponse>
```

Dependências internas: `AtendimentosPorModalidadeResponse`, `AtendimentosPorProfissionalResponse`, `IndicadoresProfissionalService`.

### `InternacaoController`

Pacote: `controller` · Fonte: `controller/InternacaoController.java`

```text
-internacaoService : InternacaoService
+InternacaoController(InternacaoService internacaoService)
+listar() : List<InternacaoResponse>
+listarAtivas() : List<InternacaoResponse>
+listarPorPaciente(Long pacienteId) : List<InternacaoResponse>
+buscar(Long id) : InternacaoResponse
+registrarEntrada(InternacaoRequest req) : ResponseEntity<InternacaoResponse>
+alterarPrevisaoAlta(Long id, PrevisaoAltaRequest req) : InternacaoResponse
+registrarAlta(Long id, AltaRequest req) : InternacaoResponse
```

Dependências internas: `AltaRequest`, `InternacaoRequest`, `InternacaoResponse`, `InternacaoService`, `PrevisaoAltaRequest`.

### `NavbarAdvice`

Pacote: `controller` · Fonte: `controller/NavbarAdvice.java`

```text
+logado(Authentication authentication) : boolean
+ehPaciente(Authentication authentication) : boolean
+perfilUrl(Authentication authentication) : String
```

Dependências internas: nenhuma identificada.

### `PacienteController`

Pacote: `controller` · Fonte: `controller/PacienteController.java`

```text
-pacienteService : PacienteService
-historicoService : HistoricoMedicoService
+PacienteController(PacienteService pacienteService, HistoricoMedicoService historicoService)
+listar() : List<PacienteResponse>
+buscar(Long id) : PacienteResponse
+cadastrar(PacienteRequest req) : ResponseEntity<PacienteResponse>
+atualizar(Long id, PacienteRequest req) : PacienteResponse
+excluir(Long id) : ResponseEntity<Void>
+consultarHistorico(Long id) : HistoricoMedicoResponse
+adicionarInformacao(Long id, InformacaoRequest req) : ResponseEntity<HistoricoMedicoResponse>
```

Dependências internas: `HistoricoMedicoResponse`, `HistoricoMedicoService`, `InformacaoRequest`, `PacienteRequest`, `PacienteResponse`, `PacienteService`.

### `PacienteViewController`

Pacote: `controller` · Fonte: `controller/PacienteViewController.java`

```text
-pacienteService : PacienteService
-historicoService : HistoricoMedicoService
+PacienteViewController(PacienteService pacienteService, HistoricoMedicoService historicoService)
+perfil(Authentication authentication, Model model) : String
+atualizarContato(Authentication authentication, String telefone, String endereco, RedirectAttributes ra) : String
+completar(Authentication authentication, Model model) : String
+salvarCadastro(Authentication authentication, String nome, String cpf, String dataNascimento, String telefone, String endereco, RedirectAttributes ra) : String
```

Dependências internas: `AgendaConsultas`, `HistoricoMedicoService`, `PacienteResponse`, `PacienteService`, `RecursoNaoEncontradoException`, `RegraNegocioException`.

### `ProcedimentoCirurgicoController`

Pacote: `controller` · Fonte: `controller/ProcedimentoCirurgicoController.java`

```text
-procedimentoService : ProcedimentoCirurgicoService
+ProcedimentoCirurgicoController(ProcedimentoCirurgicoService procedimentoService)
+listar() : List<ProcedimentoResponse>
+listarCirurgioes() : List<ProfissionalResumoResponse>
+listarPorInternacao(Long internacaoId) : List<ProcedimentoResponse>
+listarPorPaciente(Long pacienteId) : List<ProcedimentoResponse>
+buscar(Long id) : ProcedimentoResponse
+agendar(ProcedimentoRequest req) : ResponseEntity<ProcedimentoResponse>
+registrarPreOperatorio(Long id, ObservacoesRequest req) : ProcedimentoResponse
+iniciar(Long id) : ProcedimentoResponse
+concluir(Long id, ObservacoesRequest req) : ProcedimentoResponse
+cancelar(Long id) : ProcedimentoResponse
```

Dependências internas: `ObservacoesRequest`, `ProcedimentoCirurgicoService`, `ProcedimentoRequest`, `ProcedimentoResponse`, `ProfissionalResumoResponse`.

### `ProfissionalController`

Pacote: `controller` · Fonte: `controller/ProfissionalController.java`

```text
-profissionalService : ProfissionalService
+ProfissionalController(ProfissionalService profissionalService)
+listarTodos() : List<ProfissionalResponse>
+buscarPorId(Long id) : ProfissionalResponse
+cadastrar(ProfissionalDTO dto) : ResponseEntity<ProfissionalResponse>
+atualizar(Long id, ProfissionalDTO dto) : ProfissionalResponse
+excluir(Long id) : ResponseEntity<Void>
+buscarPorEspecialidade(Especialidade especialidade) : List<ProfissionalResponse>
+procedimentosDoCirurgiao(Long id, StatusProcedimento status) : List<ProcedimentoResponse>
```

Dependências internas: `Especialidade`, `ProcedimentoResponse`, `ProfissionalDTO`, `ProfissionalFactory`, `ProfissionalResponse`, `ProfissionalService`, `RecursoNaoEncontradoException`, `StatusProcedimento`.

### `ProfissionalViewController`

Pacote: `controller` · Fonte: `controller/ProfissionalViewController.java`

```text
-profissionalService : ProfissionalService
+ProfissionalViewController(ProfissionalService profissionalService)
+listarProfissionais(Model model) : String
+indicadores(Model model) : String
+editarProfissional(Long id, Model model) : String
```

Dependências internas: `Profissional`, `ProfissionalService`.

### `QuartoController`

Pacote: `controller` · Fonte: `controller/QuartoController.java`

```text
-quartoService : QuartoService
+QuartoController(QuartoService quartoService)
+listar(StatusQuarto status, TipoQuarto tipo, Integer andar) : List<QuartoResponse>
+consultarOcupacao() : OcupacaoQuartosResponse
+listarDisponiveis() : List<QuartoResponse>
+buscar(Long id) : QuartoResponse
+cadastrar(QuartoRequest req) : ResponseEntity<QuartoResponse>
+atualizar(Long id, QuartoRequest req) : QuartoResponse
+alterarStatus(Long id, QuartoStatusRequest req) : QuartoResponse
+excluir(Long id) : ResponseEntity<Void>
```

Dependências internas: `OcupacaoQuartosResponse`, `QuartoRequest`, `QuartoResponse`, `QuartoService`, `QuartoStatusRequest`, `StatusQuarto`, `TipoQuarto`.

### `SalaCirurgicaController`

Pacote: `controller` · Fonte: `controller/SalaCirurgicaController.java`

```text
-salaService : SalaCirurgicaService
+SalaCirurgicaController(SalaCirurgicaService salaService)
+listar() : List<SalaCirurgicaResponse>
+cadastrar(SalaCirurgicaRequest request) : ResponseEntity<SalaCirurgicaResponse>
```

Dependências internas: `SalaCirurgicaRequest`, `SalaCirurgicaResponse`, `SalaCirurgicaService`.

### `SecureLoginController`

Pacote: `controller` · Fonte: `controller/SecureLoginController.java`

```text
-log : Logger {static}
-EMAIL_REGEX : String {static}
-cadastroService : CadastroService
-profissionalRepository : ProfissionalRepository
-profissionalService : ProfissionalService
-consultaService : ConsultaService
-rotulos : Rotulos
-codigoConviteDoutor : String
+SecureLoginController(CadastroService cadastroService, ProfissionalRepository profissionalRepository, ProfissionalService profissionalService, ConsultaService consultaService, Rotulos rotulos, String codigoConviteDoutor)
+login() : String
+home() : String
+register() : String
+registerPaciente() : String
+registerDoutor(Model model) : String
+handleRegisterPaciente(String nome, String cpf, String dataNascimento, String telefone, String email, String endereco, String senha, RedirectAttributes ra) : String
+handleRegisterDoutor(String nome, String cpf, String especialidade, String registroProfissional, String telefone, String email, String senha, String codigoConvite, RedirectAttributes ra) : String
-conviteValido(String informado) : boolean
+perfilDoutor(Authentication authentication, Model model) : String
+atualizarPerfilDoutor(Authentication authentication, String nome, String telefone, RedirectAttributes ra) : String
-cargo(ProfissionalResponse p) : String
-erro(RedirectAttributes ra, String mensagem, String pagina, Map<String, String> dados) : String
+consultas(Model model) : String
+internacoes(Model model) : String
+cadastrarProfissional() : String
```

Dependências internas: `AgendaConsultas`, `CadastroService`, `ConsultaService`, `Especialidade`, `Profissional`, `ProfissionalRepository`, `ProfissionalResponse`, `ProfissionalService`, `RecursoNaoEncontradoException`, `RegraNegocioException`, `Rotulos`.

### `AltaRequest`

Pacote: `dto` · Fonte: `dto/AltaRequest.java`

```text
+dataAlta) : LocalDate
```

Dependências internas: nenhuma identificada.

### `AtendimentosPorModalidadeResponse`

Pacote: `dto` · Fonte: `dto/AtendimentosPorModalidadeResponse.java`

```text
+modalidade : String
+total) : long
```

Dependências internas: nenhuma identificada.

### `AtendimentosPorProfissionalResponse`

Pacote: `dto` · Fonte: `dto/AtendimentosPorProfissionalResponse.java`

```text
+profissionalId : Long
+nome : String
+tipo : String
+total : long
+porModalidade) : Map<String, Long>
```

Dependências internas: nenhuma identificada.

### `ConsultaRequest`

Pacote: `dto` · Fonte: `dto/ConsultaRequest.java`

```text
+pacienteId : Long
+profissionalId : Long
+data : LocalDate
+horario : LocalTime
+motivo : String
+observacoesMedicas : String
+tipo : TipoConsulta
+especialidade : Especialidade
+prioridade) : PrioridadeAtendimento
```

Dependências internas: `Especialidade`, `PrioridadeAtendimento`, `TipoConsulta`.

### `ConsultaResponse`

Pacote: `dto` · Fonte: `dto/ConsultaResponse.java`

```text
+id : Long
+pacienteId : Long
+pacienteNome : String
+profissionalId : Long
+profissionalNome : String
+data : LocalDate
+horario : LocalTime
+motivo : String
+observacoesMedicas : String
+status : StatusConsulta
+tipo : TipoConsulta
+especialidade : Especialidade
+prioridade : PrioridadeAtendimento
+especialidadeEncaminhada) : Especialidade
+de(Consulta consulta) : ConsultaResponse {static}
```

Dependências internas: `AtendimentoEmergencia`, `Consulta`, `ConsultaEspecializada`, `ConsultaRotina`, `Especialidade`, `PrioridadeAtendimento`, `StatusConsulta`, `TipoConsulta`.

### `ConsultasRealizadasResponse`

Pacote: `dto` · Fonte: `dto/ConsultasRealizadasResponse.java`

```text
+de : LocalDate
+ate : LocalDate
+total : long
+porTipo) : Map<TipoConsulta, Long>
```

Dependências internas: `TipoConsulta`.

### `EncaminhamentoRequest`

Pacote: `dto` · Fonte: `dto/EncaminhamentoRequest.java`

```text
+especialidade) : Especialidade
```

Dependências internas: `Especialidade`.

### `HistoricoMedicoResponse`

Pacote: `dto` · Fonte: `dto/HistoricoMedicoResponse.java`

```text
+pacienteId : Long
+pacienteNome : String
+informacoesRelevantes : String
+consultas : List<ConsultaResponse>
+internacoes : List<InternacaoResponse>
+procedimentos) : List<ProcedimentoResponse>
```

Dependências internas: `ConsultaResponse`, `InternacaoResponse`, `ProcedimentoResponse`.

### `InformacaoRequest`

Pacote: `dto` · Fonte: `dto/InformacaoRequest.java`

```text
+informacao) : String
```

Dependências internas: nenhuma identificada.

### `InternacaoRequest`

Pacote: `dto` · Fonte: `dto/InternacaoRequest.java`

```text
+pacienteId : Long
+profissionalId : Long
+quartoId : Long
+dataEntrada : LocalDate
+dataPrevistaAlta : LocalDate
+observacoes) : String
```

Dependências internas: nenhuma identificada.

### `InternacaoResponse`

Pacote: `dto` · Fonte: `dto/InternacaoResponse.java`

```text
+id : Long
+pacienteId : Long
+pacienteNome : String
+profissionalId : Long
+profissionalNome : String
+quartoId : Long
+quartoNumero : int
+dataEntrada : LocalDate
+dataPrevistaAlta : LocalDate
+dataEfetivaAlta : LocalDate
+ativa : boolean
+observacoes) : String
+de(Internacao i) : InternacaoResponse {static}
```

Dependências internas: `Internacao`.

### `ObservacoesRequest`

Pacote: `dto` · Fonte: `dto/ObservacoesRequest.java`

```text
+observacoes) : String
```

Dependências internas: nenhuma identificada.

### `OcupacaoQuartosResponse`

Pacote: `dto` · Fonte: `dto/OcupacaoQuartosResponse.java`

```text
+total : long
+disponiveis : long
+ocupados : long
+emManutencao) : long
```

Dependências internas: nenhuma identificada.

### `PacienteRequest`

Pacote: `dto` · Fonte: `dto/PacienteRequest.java`

```text
+nome : String
+cpf : String
+dataNascimento : LocalDate
+telefone : String
+endereco : String
+email) : String
```

Dependências internas: nenhuma identificada.

### `PacienteResponse`

Pacote: `dto` · Fonte: `dto/PacienteResponse.java`

```text
+id : Long
+nome : String
+cpf : String
+dataNascimento : LocalDate
+telefone : String
+endereco : String
+email) : String
+cpfFormatado() : String
+de(Paciente p) : PacienteResponse {static}
```

Dependências internas: `Paciente`.

### `PrevisaoAltaRequest`

Pacote: `dto` · Fonte: `dto/PrevisaoAltaRequest.java`

```text
+dataPrevistaAlta) : LocalDate
```

Dependências internas: nenhuma identificada.

### `ProcedimentoRequest`

Pacote: `dto` · Fonte: `dto/ProcedimentoRequest.java`

```text
+internacaoId : Long
+cirurgiaoId : Long
+descricao : String
+dataHora : LocalDateTime
+observacoesPreOperatorias : String
+tipo : TipoCirurgia
+salaCirurgicaId) : Long
+ProcedimentoRequest(Long internacaoId, Long cirurgiaoId, String descricao, LocalDateTime dataHora, String observacoesPreOperatorias, TipoCirurgia tipo)
+ProcedimentoRequest(Long internacaoId, Long cirurgiaoId, String descricao, LocalDateTime dataHora, String observacoesPreOperatorias)
```

Dependências internas: `TipoCirurgia`.

### `ProcedimentoResponse`

Pacote: `dto` · Fonte: `dto/ProcedimentoResponse.java`

```text
+id : Long
+internacaoId : Long
+pacienteId : Long
+pacienteNome : String
+cirurgiaoId : Long
+cirurgiaoNome : String
+salaCirurgicaId : Long
+salaCirurgicaNome : String
+descricao : String
+tipo : TipoCirurgia
+dataHora : LocalDateTime
+dataHoraInicioEfetivo : LocalDateTime
+dataHoraFimEfetivo : LocalDateTime
+status : StatusProcedimento
+observacoesPreOperatorias : String
+observacoesPosOperatorias) : String
+de(ProcedimentoCirurgico p) : ProcedimentoResponse {static}
```

Dependências internas: `ProcedimentoCirurgico`, `StatusProcedimento`, `TipoCirurgia`.

### `ProfissionalDTO`

Pacote: `dto` · Fonte: `dto/ProfissionalDTO.java`

```text
-tipo : String
-nome : String
-cpf : String
-email : String
-telefone : String
-crm : String
-especialidade : Especialidade
+ProfissionalDTO()
+getTipo() : String
+setTipo(String tipo) : void
+getNome() : String
+setNome(String nome) : void
+getCpf() : String
+setCpf(String cpf) : void
+getEmail() : String
+setEmail(String email) : void
+getTelefone() : String
+setTelefone(String telefone) : void
+getCrm() : String
+setCrm(String crm) : void
+getEspecialidade() : Especialidade
+setEspecialidade(Especialidade especialidade) : void
```

Dependências internas: `Especialidade`.

### `ProfissionalResponse`

Pacote: `dto` · Fonte: `dto/ProfissionalResponse.java`

```text
+id : Long
+tipo : String
+nome : String
+cpf : String
+email : String
+telefone : String
+crm : String
+especialidade) : Especialidade
+de(Profissional profissional) : ProfissionalResponse {static}
```

Dependências internas: `Cirurgiao`, `Especialidade`, `MedicoClinicoGeral`, `MedicoEspecialista`, `Profissional`.

### `ProfissionalResumoResponse`

Pacote: `dto` · Fonte: `dto/ProfissionalResumoResponse.java`

```text
+id : Long
+nome : String
+crm) : String
+de(Profissional p) : ProfissionalResumoResponse {static}
```

Dependências internas: `Profissional`.

### `QuartoRequest`

Pacote: `dto` · Fonte: `dto/QuartoRequest.java`

```text
+numero : int
+andar : int
+capacidadeMaxima : int
+tipo) : TipoQuarto
+QuartoRequest(int numero, int andar, int capacidadeMaxima)
```

Dependências internas: `TipoQuarto`.

### `QuartoResponse`

Pacote: `dto` · Fonte: `dto/QuartoResponse.java`

```text
+id : Long
+numero : int
+andar : int
+tipo : TipoQuarto
+capacidadeMaxima : int
+ocupacaoAtual : int
+vagasDisponiveis : int
+status) : StatusQuarto
+de(Quarto q) : QuartoResponse {static}
```

Dependências internas: `Quarto`, `StatusQuarto`, `TipoQuarto`.

### `QuartoStatusRequest`

Pacote: `dto` · Fonte: `dto/QuartoStatusRequest.java`

```text
+status) : StatusQuarto
```

Dependências internas: `StatusQuarto`.

### `SalaCirurgicaRequest`

Pacote: `dto` · Fonte: `dto/SalaCirurgicaRequest.java`

```text
+nome) : String
```

Dependências internas: nenhuma identificada.

### `SalaCirurgicaResponse`

Pacote: `dto` · Fonte: `dto/SalaCirurgicaResponse.java`

```text
+id : Long
+nome : String
+ativa) : boolean
+de(SalaCirurgica sala) : SalaCirurgicaResponse {static}
```

Dependências internas: `SalaCirurgica`.

### `CriterioOrdenacaoConsulta`

Pacote: `enums` · Fonte: `enums/CriterioOrdenacaoConsulta.java`

```text
DATA_HORA
PRIORIDADE
PACIENTE
PROFISSIONAL
STATUS
```

Dependências internas: nenhuma identificada.

### `Especialidade`

Pacote: `enums` · Fonte: `enums/Especialidade.java`

```text
CARDIOLOGIA
NEUROLOGIA
ORTOPEDIA
DERMATOLOGIA
PEDIATRIA
OFTALMOLOGIA
PSIQUIATRIA
ENDOCRINOLOGIA
GINECOLOGIA
UROLOGIA
```

Dependências internas: nenhuma identificada.

### `PrioridadeAtendimento`

Pacote: `enums` · Fonte: `enums/PrioridadeAtendimento.java`

```text
BAIXA
MODERADA
ALTA
CRITICA
```

Dependências internas: nenhuma identificada.

### `StatusConsulta`

Pacote: `enums` · Fonte: `enums/StatusConsulta.java`

```text
AGENDADA
CONFIRMADA
EM_ATENDIMENTO
CONCLUIDA
CANCELADA
NAO_COMPARECEU
```

Dependências internas: nenhuma identificada.

### `StatusProcedimento`

Pacote: `enums` · Fonte: `enums/StatusProcedimento.java`

```text
AGENDADO
EM_ANDAMENTO
CONCLUIDO
CANCELADO
```

Dependências internas: nenhuma identificada.

### `StatusQuarto`

Pacote: `enums` · Fonte: `enums/StatusQuarto.java`

```text
DISPONIVEL
OCUPADO
MANUTENCAO
```

Dependências internas: nenhuma identificada.

### `TipoCirurgia`

Pacote: `enums` · Fonte: `enums/TipoCirurgia.java`

```text
ELETIVA
URGENCIA
EMERGENCIA
```

Dependências internas: nenhuma identificada.

### `TipoConsulta`

Pacote: `enums` · Fonte: `enums/TipoConsulta.java`

```text
ROTINA
ESPECIALIZADA
EMERGENCIA
```

Dependências internas: nenhuma identificada.

### `TipoQuarto`

Pacote: `enums` · Fonte: `enums/TipoQuarto.java`

```text
ENFERMARIA
APARTAMENTO
UTI
-capacidadeMaxima : int
~TipoQuarto(int capacidadeMaxima)
+getCapacidadeMaxima() : int
```

Dependências internas: nenhuma identificada.

### `TipoUsuario`

Pacote: `enums` · Fonte: `enums/TipoUsuario.java`

```text
PACIENTE
DOUTOR
```

Dependências internas: nenhuma identificada.

### `AtendimentoIndisponivelException`

Pacote: `exception` · Fonte: `exception/AtendimentoIndisponivelException.java` · Declaração: `extends RegraNegocioException`

```text
+AtendimentoIndisponivelException(String mensagem)
+profissionalOcupado(LocalDate data, LocalTime horario) : AtendimentoIndisponivelException {static}
+pacienteOcupado(LocalDate data, LocalTime horario) : AtendimentoIndisponivelException {static}
```

Dependências internas: `RegraNegocioException`.

### `GlobalExceptionHandler`

Pacote: `exception` · Fonte: `exception/GlobalExceptionHandler.java`

```text
+tratarIntegridade(org.springframework.dao.DataIntegrityViolationException exception) : ResponseEntity<String>
+tratarIllegalArgument(IllegalArgumentException exception) : ResponseEntity<String>
+tratarNaoEncontrado(RecursoNaoEncontradoException exception) : ResponseEntity<String>
+tratarRegraNegocio(RegraNegocioException exception) : ResponseEntity<String>
+tratarCorpoIlegivel(HttpMessageNotReadableException exception) : ResponseEntity<String>
+tratarValidacoes(MethodArgumentNotValidException exception) : ResponseEntity<Map<String, String>>
```

Dependências internas: `RecursoNaoEncontradoException`, `RegraNegocioException`.

### `ProfissionalIncompativelException`

Pacote: `exception` · Fonte: `exception/ProfissionalIncompativelException.java` · Declaração: `extends RegraNegocioException`

```text
+ProfissionalIncompativelException(String mensagem)
```

Dependências internas: `RegraNegocioException`.

### `QuartoSemVagasException`

Pacote: `exception` · Fonte: `exception/QuartoSemVagasException.java` · Declaração: `extends RegraNegocioException`

```text
+QuartoSemVagasException(int numero)
```

Dependências internas: `RegraNegocioException`.

### `RecursoNaoEncontradoException`

Pacote: `exception` · Fonte: `exception/RecursoNaoEncontradoException.java` · Declaração: `extends RuntimeException`

```text
+RecursoNaoEncontradoException(String mensagem)
```

Dependências internas: nenhuma identificada.

### `RegraNegocioException`

Pacote: `exception` · Fonte: `exception/RegraNegocioException.java` · Declaração: `extends RuntimeException`

```text
+RegraNegocioException(String mensagem)
```

Dependências internas: nenhuma identificada.

### `ProfissionalFactory`

Pacote: `factory` · Fonte: `factory/ProfissionalFactory.java`

```text
+criar(ProfissionalDTO dto) : Profissional {static}
```

Dependências internas: `Cirurgiao`, `MedicoClinicoGeral`, `MedicoEspecialista`, `Profissional`, `ProfissionalDTO`.

### `Atendimento`

Pacote: `model` · Fonte: `model/Atendimento.java`

```text
-id : Long
+getId() : Long
+getPaciente() : Paciente
+getProfissional() : Profissional
+getDataHoraPrevista() : LocalDateTime
+getSituacao() : String
+validarAtendimento() : void
#validarDadosComuns() : void
```

Dependências internas: `Paciente`, `Profissional`, `RegraNegocioException`.

### `AtendimentoEmergencia`

Pacote: `model` · Fonte: `model/AtendimentoEmergencia.java` · Declaração: `extends Consulta`

```text
-prioridade : PrioridadeAtendimento
+AtendimentoEmergencia()
+AtendimentoEmergencia(Paciente paciente, Profissional profissional, LocalDate data, LocalTime horario, String motivo, String observacoesMedicas, PrioridadeAtendimento prioridade)
+validarAtendimento() : void
+getPrioridade() : PrioridadeAtendimento
+setPrioridade(PrioridadeAtendimento prioridade) : void
+getTipo() : TipoConsulta
```

Dependências internas: `Consulta`, `Paciente`, `PrioridadeAtendimento`, `Profissional`, `RegraNegocioException`, `TipoConsulta`.

### `Cirurgiao`

Pacote: `model` · Fonte: `model/Cirurgiao.java` · Declaração: `extends Profissional`

```text
+Cirurgiao()
+Cirurgiao(String nome, String cpf, String email, String telefone, String crm)
```

Dependências internas: `Profissional`.

### `Consulta`

Pacote: `model` · Fonte: `model/Consulta.java` · Declaração: `extends Atendimento`

```text
+DURACAO : Duration {static}
-paciente : Paciente
-profissional : Profissional
-data : LocalDate
-horario : LocalTime
-motivo : String
-observacoesMedicas : String
-status : StatusConsulta
+Consulta()
+Consulta(Paciente paciente, Profissional profissional, LocalDate data, LocalTime horario, String motivo, String observacoesMedicas)
+getTipo() : TipoConsulta
+getPrioridade() : PrioridadeAtendimento
+ocupaAgenda() : boolean
+conflitaCom(LocalDate outraData, LocalTime outroHorario) : boolean
+getDataHoraPrevista() : LocalDateTime
+getSituacao() : String
+remarcar(LocalDate data, LocalTime horario) : void
+iniciar() : void
+confirmar() : void
+registrarNaoComparecimento() : void
+cancelar() : void
+concluir(String observacoes) : void
+validarAtendimento() : void
-verificarAguardando() : void
+verificarAgendada() : void
+getPaciente() : Paciente
+setPaciente(Paciente paciente) : void
+getProfissional() : Profissional
+setProfissional(Profissional profissional) : void
+getData() : LocalDate
+getHorario() : LocalTime
+getMotivo() : String
+setMotivo(String motivo) : void
+getObservacoesMedicas() : String
+setObservacoesMedicas(String observacoesMedicas) : void
+getStatus() : StatusConsulta
```

Dependências internas: `Atendimento`, `IntervalosAgenda`, `Paciente`, `PrioridadeAtendimento`, `Profissional`, `RegraNegocioException`, `StatusConsulta`, `TipoConsulta`.

### `ConsultaEspecializada`

Pacote: `model` · Fonte: `model/ConsultaEspecializada.java` · Declaração: `extends Consulta`

```text
-especialidade : Especialidade
+ConsultaEspecializada()
+ConsultaEspecializada(Paciente paciente, Profissional profissional, LocalDate data, LocalTime horario, String motivo, String observacoesMedicas, Especialidade especialidade)
+validarAtendimento() : void
+getEspecialidade() : Especialidade
+setEspecialidade(Especialidade especialidade) : void
+getTipo() : TipoConsulta
```

Dependências internas: `CompatibilidadeProfissional`, `Consulta`, `Especialidade`, `Paciente`, `Profissional`, `RegraNegocioException`, `TipoConsulta`.

### `ConsultaRotina`

Pacote: `model` · Fonte: `model/ConsultaRotina.java` · Declaração: `extends Consulta`

```text
-especialidadeEncaminhada : Especialidade
+ConsultaRotina()
+ConsultaRotina(Paciente paciente, Profissional profissional, LocalDate data, LocalTime horario, String motivo, String observacoesMedicas)
+validarAtendimento() : void
+getTipo() : TipoConsulta
+encaminhar(Especialidade especialidade) : void
+getEspecialidadeEncaminhada() : Especialidade
```

Dependências internas: `CompatibilidadeProfissional`, `Consulta`, `Especialidade`, `Paciente`, `Profissional`, `RegraNegocioException`, `StatusConsulta`, `TipoConsulta`.

### `HistoricoMedico`

Pacote: `model` · Fonte: `model/HistoricoMedico.java`

```text
-FORMATO : DateTimeFormatter {static}
-id : Long
-paciente : Paciente
-informacoesRelevantes : String
+HistoricoMedico()
+HistoricoMedico(Paciente paciente)
+adicionarInformacao(String informacao) : void
+getId() : Long
+getPaciente() : Paciente
+getInformacoesRelevantes() : String
```

Dependências internas: `Paciente`.

### `Internacao`

Pacote: `model` · Fonte: `model/Internacao.java`

```text
-id : Long
-paciente : Paciente
-profissional : Profissional
-quarto : Quarto
-dataEntrada : LocalDate
-dataPrevistaAlta : LocalDate
-dataEfetivaAlta : LocalDate
-observacoes : String
+Internacao()
+Internacao(Paciente paciente, Profissional profissional, Quarto quarto, LocalDate dataEntrada, LocalDate dataPrevistaAlta, String observacoes)
+estaAtiva() : boolean
+registrarAlta(LocalDate dataAlta) : void
+alterarPrevisaoAlta(LocalDate data) : void
+setObservacoes(String observacoes) : void
+getId() : Long
+getPaciente() : Paciente
+getProfissional() : Profissional
+getQuarto() : Quarto
+getDataEntrada() : LocalDate
+getDataPrevistaAlta() : LocalDate
+getDataEfetivaAlta() : LocalDate
+getObservacoes() : String
```

Dependências internas: `Paciente`, `Profissional`, `Quarto`, `RegraNegocioException`.

### `MedicoClinicoGeral`

Pacote: `model` · Fonte: `model/MedicoClinicoGeral.java` · Declaração: `extends Profissional`

```text
+MedicoClinicoGeral()
+MedicoClinicoGeral(String nome, String cpf, String email, String telefone, String crm)
```

Dependências internas: `Profissional`.

### `MedicoEspecialista`

Pacote: `model` · Fonte: `model/MedicoEspecialista.java` · Declaração: `extends Profissional`

```text
-especialidade : Especialidade
+MedicoEspecialista()
+MedicoEspecialista(String nome, String cpf, String email, String telefone, String crm, Especialidade especialidade)
+getEspecialidade() : Especialidade
+setEspecialidade(Especialidade especialidade) : void
```

Dependências internas: `Especialidade`, `Profissional`.

### `Paciente`

Pacote: `model` · Fonte: `model/Paciente.java`

```text
-id : Long
-nome : String
-cpf : String
-dataNascimento : LocalDate
-telefone : String
-endereco : String
-email : String
-historicoMedico : HistoricoMedico
+Paciente()
+Paciente(String nome, String cpf, LocalDate dataNascimento, String telefone, String endereco, String email)
+atualizarContato(String telefone, String email) : void
+getId() : Long
+getNome() : String
+setNome(String nome) : void
+getCpf() : String
+setCpf(String cpf) : void
+getDataNascimento() : LocalDate
+setDataNascimento(LocalDate dataNascimento) : void
+getTelefone() : String
+setTelefone(String telefone) : void
+getEndereco() : String
+setEndereco(String endereco) : void
+getEmail() : String
+setEmail(String email) : void
+getHistoricoMedico() : HistoricoMedico
```

Dependências internas: `HistoricoMedico`.

### `ProcedimentoCirurgico`

Pacote: `model` · Fonte: `model/ProcedimentoCirurgico.java` · Declaração: `extends Atendimento`

```text
-internacao : Internacao
-cirurgiao : Cirurgiao
-salaCirurgica : SalaCirurgica
-descricao : String
-tipo : TipoCirurgia
-dataHora : LocalDateTime
-dataHoraInicioEfetivo : LocalDateTime
-dataHoraFimEfetivo : LocalDateTime
-status : StatusProcedimento
-observacoesPreOperatorias : String
-observacoesPosOperatorias : String
+ProcedimentoCirurgico()
+ProcedimentoCirurgico(Internacao internacao, Cirurgiao cirurgiao, String descricao, LocalDateTime dataHora, String observacoesPreOperatorias)
+ProcedimentoCirurgico(Internacao internacao, Cirurgiao cirurgiao, String descricao, TipoCirurgia tipo, LocalDateTime dataHora, String observacoesPreOperatorias)
+ProcedimentoCirurgico(Internacao internacao, Cirurgiao cirurgiao, SalaCirurgica salaCirurgica, String descricao, TipoCirurgia tipo, LocalDateTime dataHora, String observacoesPreOperatorias)
+validarAtendimento() : void
+estaAtivo() : boolean
+registrarObservacoesPreOperatorias(String observacoes) : void
+iniciar() : void
+concluir(String observacoesPos) : void
+cancelar() : void
+getPaciente() : Paciente
+getProfissional() : Profissional
+getInternacao() : Internacao
+getCirurgiao() : Cirurgiao
+getSalaCirurgica() : SalaCirurgica
+getDescricao() : String
+getTipo() : TipoCirurgia
+getDataHora() : LocalDateTime
+getDataHoraPrevista() : LocalDateTime
+getSituacao() : String
+getDataHoraInicioEfetivo() : LocalDateTime
+getDataHoraFimEfetivo() : LocalDateTime
+getStatus() : StatusProcedimento
+getObservacoesPreOperatorias() : String
+getObservacoesPosOperatorias() : String
```

Dependências internas: `Atendimento`, `Cirurgiao`, `Internacao`, `Paciente`, `Profissional`, `RegraNegocioException`, `SalaCirurgica`, `StatusProcedimento`, `TipoCirurgia`.

### `Profissional`

Pacote: `model` · Fonte: `model/Profissional.java`

```text
-id : Long
-nome : String
-cpf : String
-email : String
-telefone : String
-crm : String
+Profissional()
+Profissional(String nome, String cpf, String email, String telefone, String crm)
+getId() : Long
+setId(Long id) : void
+getNome() : String
+setNome(String nome) : void
+getCpf() : String
+setCpf(String cpf) : void
+getEmail() : String
+setEmail(String email) : void
+getTelefone() : String
+setTelefone(String telefone) : void
+getCrm() : String
+setCrm(String crm) : void
```

Dependências internas: nenhuma identificada.

### `Quarto`

Pacote: `model` · Fonte: `model/Quarto.java`

```text
-id : Long
-numero : int
-andar : int
-tipo : TipoQuarto
-capacidadeMaxima : int
-ocupacaoAtual : int
-status : StatusQuarto
+Quarto()
+Quarto(int numero, int andar, int capacidadeMaxima)
+Quarto(int numero, int andar, TipoQuarto tipo, int capacidadeMaxima)
-validarCapacidade(int capacidade, TipoQuarto categoria, int ocupacao) : void
+verificarDisponibilidade() : boolean
+adicionarPaciente() : void
+removerPaciente() : void
+atualizarStatus() : void
+colocarEmManutencao() : void
+sairDeManutencao() : void
+vagasDisponiveis() : int
+atualizarDados(int numero, int andar, int capacidadeMaxima) : void
+atualizarDados(int numero, int andar, TipoQuarto tipo, int capacidadeMaxima) : void
+getId() : Long
+getNumero() : int
+getAndar() : int
+getTipo() : TipoQuarto
+getCapacidadeMaxima() : int
+getOcupacaoAtual() : int
+getStatus() : StatusQuarto
```

Dependências internas: `QuartoSemVagasException`, `RegraNegocioException`, `StatusQuarto`, `TipoQuarto`.

### `SalaCirurgica`

Pacote: `model` · Fonte: `model/SalaCirurgica.java`

```text
-id : Long
-nome : String
-ativa : boolean
+SalaCirurgica()
+SalaCirurgica(String nome)
+getId() : Long
+getNome() : String
+isAtiva() : boolean
```

Dependências internas: `RegraNegocioException`.

### `Usuario`

Pacote: `model` · Fonte: `model/Usuario.java`

```text
-id : Long
-email : String
-senha : String
-tipoUsuario : TipoUsuario
+Usuario()
+Usuario(String email, String senha, TipoUsuario tipoUsuario)
+getTipoUsuario() : TipoUsuario
+getId() : Long
+getEmail() : String
+setEmail(String email) : void
+getSenha() : String
+setSenha(String senha) : void
```

Dependências internas: `TipoUsuario`.

### `CirurgiaoRepository`

Pacote: `repository` · Fonte: `repository/CirurgiaoRepository.java` · Declaração: `extends JpaRepository<Cirurgiao, Long>`

```text
+findAllByOrderByNomeAsc() : List<Cirurgiao>
```

Dependências internas: `Cirurgiao`.

### `ConsultaRepository`

Pacote: `repository` · Fonte: `repository/ConsultaRepository.java` · Declaração: `extends JpaRepository<Consulta, Long>`

```text
+findByPacienteIdOrderByDataDescHorarioDesc(Long pacienteId) : List<Consulta>
+findByProfissionalIdOrderByDataDescHorarioDesc(Long profissionalId) : List<Consulta>
+findByStatus(StatusConsulta status) : List<Consulta>
+findAllComProfissional() : List<Consulta>
+existsByPacienteId(Long pacienteId) : boolean
+existsByProfissionalId(Long profissionalId) : boolean
+findByProfissionalIdAndData(Long profissionalId, LocalDate data) : List<Consulta>
+findByPacienteIdAndData(Long pacienteId, LocalDate data) : List<Consulta>
+buscarProfissionalParaAgendar(Long id) : Optional<Profissional>
+buscarPacienteParaAgendar(Long id) : Optional<Paciente>
+buscarParaAtualizar(Long id) : Optional<Consulta>
```

Dependências internas: `Consulta`, `Paciente`, `Profissional`, `StatusConsulta`.

### `HistoricoMedicoRepository`

Pacote: `repository` · Fonte: `repository/HistoricoMedicoRepository.java` · Declaração: `extends JpaRepository<HistoricoMedico, Long>`

```text
+findByPacienteId(Long pacienteId) : Optional<HistoricoMedico>
```

Dependências internas: `HistoricoMedico`.

### `InternacaoRepository`

Pacote: `repository` · Fonte: `repository/InternacaoRepository.java` · Declaração: `extends JpaRepository<Internacao, Long>`

```text
+existsByPacienteId(Long pacienteId) : boolean
+existsByQuartoId(Long quartoId) : boolean
+existsByProfissionalId(Long profissionalId) : boolean
+existsByPacienteIdAndDataEfetivaAltaIsNull(Long pacienteId) : boolean
+findByDataEfetivaAltaIsNullOrderByDataEntradaDesc() : List<Internacao>
+findByPacienteIdOrderByDataEntradaDesc(Long pacienteId) : List<Internacao>
+buscarPacienteParaInternar(Long id) : Optional<Paciente>
+buscarParaAtualizar(Long id) : Optional<Internacao>
```

Dependências internas: `Internacao`, `Paciente`.

### `PacienteRepository`

Pacote: `repository` · Fonte: `repository/PacienteRepository.java` · Declaração: `extends JpaRepository<Paciente, Long>`

```text
+findByEmail(String email) : Optional<Paciente>
+existsByCpf(String cpf) : boolean
+existsByEmail(String email) : boolean
+existsByCpfAndIdNot(String cpf, Long id) : boolean
+existsByEmailAndIdNot(String email, Long id) : boolean
```

Dependências internas: `Paciente`.

### `ProcedimentoCirurgicoRepository`

Pacote: `repository` · Fonte: `repository/ProcedimentoCirurgicoRepository.java` · Declaração: `extends JpaRepository<ProcedimentoCirurgico, Long>`

```text
+buscarParaAtualizar(Long id) : Optional<ProcedimentoCirurgico>
+findByInternacaoIdOrderByDataHoraDesc(Long internacaoId) : List<ProcedimentoCirurgico>
+findByInternacaoPacienteIdOrderByDataHoraDesc(Long pacienteId) : List<ProcedimentoCirurgico>
+findByCirurgiaoIdOrderByDataHoraDesc(Long cirurgiaoId) : List<ProcedimentoCirurgico>
+findAllComCirurgiao() : List<ProcedimentoCirurgico>
+existsByCirurgiaoId(Long cirurgiaoId) : boolean
+existsByInternacaoIdAndStatusIn(Long internacaoId, Collection<StatusProcedimento> status) : boolean
+contarConflitosDoCirurgiao(Long cirurgiaoId, Collection<StatusProcedimento> status, LocalDateTime inicio, LocalDateTime fim) : long
+contarConflitosDaSala(Long salaId, Collection<StatusProcedimento> status, LocalDateTime inicio, LocalDateTime fim) : long
+contarConflitosDoPaciente(Long pacienteId, Collection<StatusProcedimento> status, LocalDateTime inicio, LocalDateTime fim) : long
```

Dependências internas: `ProcedimentoCirurgico`, `StatusProcedimento`.

### `ProfissionalRepository`

Pacote: `repository` · Fonte: `repository/ProfissionalRepository.java` · Declaração: `extends JpaRepository<Profissional, Long>`

```text
+findByEspecialidade(Especialidade especialidade) : List<Profissional>
+findByEmail(String email) : Optional<Profissional>
+existsByCrm(String crm) : boolean
+existsByEmail(String email) : boolean
+existsByCpf(String cpf) : boolean
+existsByEmailAndIdNot(String email, Long id) : boolean
+existsByCpfAndIdNot(String cpf, Long id) : boolean
+existsByCrmAndIdNot(String crm, Long id) : boolean
```

Dependências internas: `Especialidade`, `Profissional`.

### `QuartoRepository`

Pacote: `repository` · Fonte: `repository/QuartoRepository.java` · Declaração: `extends JpaRepository<Quarto, Long>`

```text
+existsByNumero(int numero) : boolean
+existsByNumeroAndIdNot(int numero, Long id) : boolean
+findByIdParaAtualizar(Long id) : Optional<Quarto>
```

Dependências internas: `Quarto`.

### `SalaCirurgicaRepository`

Pacote: `repository` · Fonte: `repository/SalaCirurgicaRepository.java` · Declaração: `extends JpaRepository<SalaCirurgica, Long>`

```text
+buscarParaReservar(Long id) : Optional<SalaCirurgica>
+existsByNomeIgnoreCase(String nome) : boolean
+findByAtivaTrueOrderByNomeAsc() : List<SalaCirurgica>
```

Dependências internas: `SalaCirurgica`.

### `UsuarioRepository`

Pacote: `repository` · Fonte: `repository/UsuarioRepository.java` · Declaração: `extends JpaRepository<Usuario, Long>`

```text
+findByEmail(String email) : Optional<Usuario>
+existsByEmail(String email) : boolean
```

Dependências internas: `Usuario`.

### `CadastroService`

Pacote: `service` · Fonte: `service/CadastroService.java`

```text
-usuarioRepository : UsuarioRepository
-profissionalRepository : ProfissionalRepository
-pacienteRepository : PacienteRepository
-passwordEncoder : PasswordEncoder
+CadastroService(UsuarioRepository usuarioRepository, ProfissionalRepository profissionalRepository, PacienteRepository pacienteRepository, PasswordEncoder passwordEncoder)
+cadastrarDoutor(String nome, String cpf, String especialidade, String crm, String telefone, String email, String senha) : void
+cadastrarPaciente(String nome, String cpf, LocalDate dataNascimento, String telefone, String endereco, String email, String senha) : void
```

Dependências internas: `Especialidade`, `MedicoEspecialista`, `Paciente`, `PacienteRepository`, `ProfissionalRepository`, `TipoUsuario`, `Usuario`, `UsuarioRepository`.

### `ConsultaService`

Pacote: `service` · Fonte: `service/ConsultaService.java`

```text
-consultaRepository : ConsultaRepository
-pacienteRepository : PacienteRepository
-profissionalRepository : ProfissionalRepository
-disponibilidade : DisponibilidadeAtendimento
+ConsultaService(ConsultaRepository consultaRepository, PacienteRepository pacienteRepository, ProfissionalRepository profissionalRepository, DisponibilidadeAtendimento disponibilidade)
+listar() : List<ConsultaResponse>
+listar(Predicate<Consulta> filtro, Comparator<Consulta> ordem) : List<ConsultaResponse>
+consultasRealizadas(LocalDate de, LocalDate ate) : ConsultasRealizadasResponse
+listarPorPaciente(Long pacienteId) : List<ConsultaResponse>
+listarPorProfissional(Long profissionalId) : List<ConsultaResponse>
+buscar(Long id) : ConsultaResponse
+agendar(ConsultaRequest req) : ConsultaResponse
+atualizar(Long id, ConsultaRequest req) : ConsultaResponse
+iniciar(Long id) : ConsultaResponse
+encaminhar(Long id, Especialidade especialidade) : ConsultaResponse
+confirmar(Long id) : ConsultaResponse
+registrarNaoComparecimento(Long id) : ConsultaResponse
+concluir(Long id, String observacoes) : ConsultaResponse
+cancelar(Long id) : ConsultaResponse
-obterPaciente(Long id) : Paciente
-obterPacienteParaAgendar(Long id) : Paciente
-obterProfissional(Long id) : Profissional
-obterParaAtualizar(Long id) : Consulta
-verificarData(ConsultaRequest req) : void
-verificarDisponibilidade(ConsultaRequest req, Long consultaId) : void
-preencher(Consulta consulta, ConsultaRequest req, Paciente paciente, Profissional profissional) : void
-converter(List<Consulta> consultas) : List<ConsultaResponse>
```

Dependências internas: `AtendimentoEmergencia`, `Consulta`, `ConsultaEspecializada`, `ConsultaRepository`, `ConsultaRequest`, `ConsultaResponse`, `ConsultaRotina`, `ConsultasRealizadasResponse`, `DisponibilidadeAtendimento`, `Especialidade`, `IndicadoresConsulta`, `Paciente`, `PacienteRepository`, `Profissional`, `ProfissionalRepository`, `RecursoNaoEncontradoException`, `RegraNegocioException`, `TipoConsulta`.

### `CustomUserDetailsService`

Pacote: `service` · Fonte: `service/CustomUserDetailsService.java` · Declaração: `implements UserDetailsService`

```text
-usuarioRepository : UsuarioRepository
+CustomUserDetailsService(UsuarioRepository usuarioRepository)
+loadUserByUsername(String email) : UserDetails
```

Dependências internas: `Usuario`, `UsuarioRepository`.

### `DisponibilidadeAtendimento`

Pacote: `service` · Fonte: `service/DisponibilidadeAtendimento.java`

```text
-consultas : ConsultaRepository
-procedimentos : ProcedimentoCirurgicoRepository
+DisponibilidadeAtendimento(ConsultaRepository consultas, ProcedimentoCirurgicoRepository procedimentos)
+verificar(Long pacienteId, Long profissionalId, LocalDateTime inicio, Duration duracao, Long consultaIgnorada) : void
```

Dependências internas: `AtendimentoIndisponivelException`, `Consulta`, `ConsultaRepository`, `IntervalosAgenda`, `ProcedimentoCirurgico`, `ProcedimentoCirurgicoRepository`, `StatusProcedimento`.

### `HistoricoMedicoService`

Pacote: `service` · Fonte: `service/HistoricoMedicoService.java`

```text
-historicoRepository : HistoricoMedicoRepository
-consultaRepository : ConsultaRepository
-internacaoRepository : InternacaoRepository
-procedimentoRepository : ProcedimentoCirurgicoRepository
+HistoricoMedicoService(HistoricoMedicoRepository historicoRepository, ConsultaRepository consultaRepository, InternacaoRepository internacaoRepository, ProcedimentoCirurgicoRepository procedimentoRepository)
+consultar(Long pacienteId) : HistoricoMedicoResponse
```

Dependências internas: `ConsultaRepository`, `ConsultaResponse`, `HistoricoMedico`, `HistoricoMedicoRepository`, `HistoricoMedicoResponse`, `InternacaoRepository`, `InternacaoResponse`, `ProcedimentoCirurgicoRepository`, `ProcedimentoResponse`, `RecursoNaoEncontradoException`.

### `IndicadoresProfissionalService`

Pacote: `service` · Fonte: `service/IndicadoresProfissionalService.java`

```text
-consultaRepository : ConsultaRepository
-procedimentoRepository : ProcedimentoCirurgicoRepository
-profissionalRepository : ProfissionalRepository
+IndicadoresProfissionalService(ConsultaRepository consultaRepository, ProcedimentoCirurgicoRepository procedimentoRepository, ProfissionalRepository profissionalRepository)
+atendimentosPorProfissional(LocalDate de, LocalDate ate, boolean apenasConcluidos) : List<AtendimentosPorProfissionalResponse>
+atendimentosDoProfissional(Long profissionalId, LocalDate de, LocalDate ate, boolean apenasConcluidos) : AtendimentosPorProfissionalResponse
+atendimentosPorModalidade(LocalDate de, LocalDate ate, boolean apenasConcluidos) : List<AtendimentosPorModalidadeResponse>
-todosOsAtendimentos() : List<Atendimento>
```

Dependências internas: `Atendimento`, `AtendimentosPorModalidadeResponse`, `AtendimentosPorProfissionalResponse`, `ConsultaRepository`, `IndicadoresAtendimento`, `ProcedimentoCirurgicoRepository`, `ProfissionalRepository`, `RecursoNaoEncontradoException`.

### `InternacaoService`

Pacote: `service` · Fonte: `service/InternacaoService.java`

```text
-internacaoRepository : InternacaoRepository
-profissionalRepository : ProfissionalRepository
-quartoRepository : QuartoRepository
-procedimentoRepository : ProcedimentoCirurgicoRepository
+InternacaoService(InternacaoRepository internacaoRepository, ProfissionalRepository profissionalRepository, QuartoRepository quartoRepository, ProcedimentoCirurgicoRepository procedimentoRepository)
+listar() : List<InternacaoResponse>
+listarAtivas() : List<InternacaoResponse>
+listarPorPaciente(Long pacienteId) : List<InternacaoResponse>
+buscar(Long id) : InternacaoResponse
+registrarEntrada(InternacaoRequest req) : InternacaoResponse
+alterarPrevisaoAlta(Long id, LocalDate novaData) : InternacaoResponse
+registrarAlta(Long id, LocalDate dataAlta) : InternacaoResponse
-obter(Long id) : Internacao
-obterParaAtualizar(Long id) : Internacao
```

Dependências internas: `Internacao`, `InternacaoRepository`, `InternacaoRequest`, `InternacaoResponse`, `Paciente`, `ProcedimentoCirurgicoRepository`, `Profissional`, `ProfissionalRepository`, `Quarto`, `QuartoRepository`, `RecursoNaoEncontradoException`, `RegraNegocioException`, `StatusProcedimento`.

### `PacienteService`

Pacote: `service` · Fonte: `service/PacienteService.java`

```text
-pacienteRepository : PacienteRepository
-historicoRepository : HistoricoMedicoRepository
-internacaoRepository : InternacaoRepository
-consultaRepository : ConsultaRepository
-profissionalRepository : ProfissionalRepository
-usuarioRepository : UsuarioRepository
+PacienteService(PacienteRepository pacienteRepository, HistoricoMedicoRepository historicoRepository, InternacaoRepository internacaoRepository, ConsultaRepository consultaRepository, ProfissionalRepository profissionalRepository, UsuarioRepository usuarioRepository)
+listar() : List<PacienteResponse>
+buscar(Long id) : PacienteResponse
+cadastrar(PacienteRequest req) : PacienteResponse
+atualizar(Long id, PacienteRequest req) : PacienteResponse
+atualizarContatoPorEmail(String email, String telefone, String endereco) : PacienteResponse
+buscarPorEmail(String email) : PacienteResponse
+completarCadastro(String email, String nome, String cpf, LocalDate dataNascimento, String telefone, String endereco) : PacienteResponse
+excluir(Long id) : void
+adicionarInformacao(Long pacienteId, InformacaoRequest req) : void
~obter(Long id) : Paciente
-normalizar(String email) : String
```

Dependências internas: `ConsultaRepository`, `HistoricoMedico`, `HistoricoMedicoRepository`, `InformacaoRequest`, `InternacaoRepository`, `Paciente`, `PacienteRepository`, `PacienteRequest`, `PacienteResponse`, `ProfissionalRepository`, `RecursoNaoEncontradoException`, `RegraNegocioException`, `UsuarioRepository`.

### `ProcedimentoCirurgicoService`

Pacote: `service` · Fonte: `service/ProcedimentoCirurgicoService.java`

```text
~DURACAO_PADRAO : Duration {static}
-ATIVOS : List<StatusProcedimento> {static}
-procedimentoRepository : ProcedimentoCirurgicoRepository
-internacaoRepository : InternacaoRepository
-consultaRepository : ConsultaRepository
-disponibilidade : DisponibilidadeAtendimento
-cirurgiaoRepository : CirurgiaoRepository
-salaRepository : SalaCirurgicaRepository
+ProcedimentoCirurgicoService(ProcedimentoCirurgicoRepository procedimentoRepository, InternacaoRepository internacaoRepository, ConsultaRepository consultaRepository, CirurgiaoRepository cirurgiaoRepository, SalaCirurgicaRepository salaRepository, DisponibilidadeAtendimento disponibilidade)
+listarCirurgioes() : List<ProfissionalResumoResponse>
+listar() : List<ProcedimentoResponse>
+listarPorInternacao(Long internacaoId) : List<ProcedimentoResponse>
+listarPorPaciente(Long pacienteId) : List<ProcedimentoResponse>
+buscar(Long id) : ProcedimentoResponse
+agendar(ProcedimentoRequest req) : ProcedimentoResponse
+registrarObservacoesPreOperatorias(Long id, String observacoes) : ProcedimentoResponse
+iniciar(Long id) : ProcedimentoResponse
+concluir(Long id, String observacoesPos) : ProcedimentoResponse
+cancelar(Long id) : ProcedimentoResponse
-obterParaAtualizar(Long id) : ProcedimentoCirurgico
-obter(Long id) : ProcedimentoCirurgico
```

Dependências internas: `AtendimentoIndisponivelException`, `Cirurgiao`, `CirurgiaoRepository`, `CompatibilidadeProfissional`, `ConsultaRepository`, `DisponibilidadeAtendimento`, `Internacao`, `InternacaoRepository`, `IntervalosAgenda`, `ProcedimentoCirurgico`, `ProcedimentoCirurgicoRepository`, `ProcedimentoRequest`, `ProcedimentoResponse`, `Profissional`, `ProfissionalResumoResponse`, `RecursoNaoEncontradoException`, `RegraNegocioException`, `SalaCirurgica`, `SalaCirurgicaRepository`, `StatusProcedimento`, `TipoCirurgia`.

### `ProfissionalService`

Pacote: `service` · Fonte: `service/ProfissionalService.java`

```text
-profissionalRepository : ProfissionalRepository
-consultaRepository : ConsultaRepository
-internacaoRepository : InternacaoRepository
-procedimentoRepository : ProcedimentoCirurgicoRepository
-pacienteRepository : PacienteRepository
-usuarioRepository : UsuarioRepository
+ProfissionalService(ProfissionalRepository profissionalRepository, ConsultaRepository consultaRepository, InternacaoRepository internacaoRepository, ProcedimentoCirurgicoRepository procedimentoRepository, PacienteRepository pacienteRepository, UsuarioRepository usuarioRepository)
+listarTodos() : List<Profissional>
+buscarPorId(Long id) : Optional<Profissional>
+buscarPorEspecialidade(Especialidade especialidade) : List<Profissional>
+salvar(Profissional profissional) : Profissional
+atualizar(Long id, ProfissionalDTO dto) : Profissional
+atualizarContatoPorEmail(String email, String nome, String telefone) : Profissional
+excluir(Long id) : void
+listarProcedimentosDoCirurgiao(Long id, StatusProcedimento status) : List<ProcedimentoResponse>
```

Dependências internas: `Cirurgiao`, `ConsultaRepository`, `Especialidade`, `InternacaoRepository`, `MedicoEspecialista`, `PacienteRepository`, `ProcedimentoCirurgicoRepository`, `ProcedimentoResponse`, `Profissional`, `ProfissionalDTO`, `ProfissionalRepository`, `RecursoNaoEncontradoException`, `RegraNegocioException`, `StatusProcedimento`, `UsuarioRepository`.

### `QuartoService`

Pacote: `service` · Fonte: `service/QuartoService.java`

```text
-quartoRepository : QuartoRepository
-internacaoRepository : InternacaoRepository
+QuartoService(QuartoRepository quartoRepository, InternacaoRepository internacaoRepository)
+listar() : List<QuartoResponse>
+listar(StatusQuarto status, TipoQuarto tipo, Integer andar) : List<QuartoResponse>
+listarDisponiveis() : List<QuartoResponse>
+consultarOcupacao() : OcupacaoQuartosResponse
-filtrar(Predicate<Quarto> criterio) : List<QuartoResponse>
+buscar(Long id) : QuartoResponse
+cadastrar(QuartoRequest req) : QuartoResponse
+atualizar(Long id, QuartoRequest req) : QuartoResponse
+alterarStatus(Long id, StatusQuarto novoStatus) : QuartoResponse
+excluir(Long id) : void
-obter(Long id) : Quarto
-obterParaAtualizar(Long id) : Quarto
```

Dependências internas: `FiltrosQuarto`, `InternacaoRepository`, `OcupacaoQuartosResponse`, `Quarto`, `QuartoRepository`, `QuartoRequest`, `QuartoResponse`, `RecursoNaoEncontradoException`, `RegraNegocioException`, `StatusQuarto`, `TipoQuarto`.

### `SalaCirurgicaService`

Pacote: `service` · Fonte: `service/SalaCirurgicaService.java`

```text
-salaRepository : SalaCirurgicaRepository
+SalaCirurgicaService(SalaCirurgicaRepository salaRepository)
+listarAtivas() : List<SalaCirurgicaResponse>
+cadastrar(SalaCirurgicaRequest request) : SalaCirurgicaResponse
```

Dependências internas: `RegraNegocioException`, `SalaCirurgica`, `SalaCirurgicaRepository`, `SalaCirurgicaRequest`, `SalaCirurgicaResponse`.

### `AgendaConsultas`

Pacote: `util` · Fonte: `util/AgendaConsultas.java`

```text
+proximas : List<ConsultaResponse>
+anteriores) : List<ConsultaResponse>
-EM_ABERTO : Set<StatusConsulta> {static}
+de(List<ConsultaResponse> consultas) : AgendaConsultas {static}
```

Dependências internas: `ConsultaResponse`, `StatusConsulta`.

### `FiltrosConsulta`

Pacote: `util` · Fonte: `util/FiltrosConsulta.java`

```text
-EM_ABERTO : Set<StatusConsulta> {static}
+REALIZADA : Predicate<Consulta> {static}
+EM_ABERTO_AGORA : Predicate<Consulta> {static}
+todas() : Predicate<Consulta> {static}
+porStatus(StatusConsulta status) : Predicate<Consulta> {static}
+porTipo(TipoConsulta tipo) : Predicate<Consulta> {static}
+doPaciente(Long pacienteId) : Predicate<Consulta> {static}
+doProfissional(Long profissionalId) : Predicate<Consulta> {static}
+comPrioridade(PrioridadeAtendimento prioridade) : Predicate<Consulta> {static}
+comPrioridadeMinima(PrioridadeAtendimento minima) : Predicate<Consulta> {static}
+noPeriodo(LocalDate de, LocalDate ate) : Predicate<Consulta> {static}
+realizadasNoPeriodo(LocalDate de, LocalDate ate) : Predicate<Consulta> {static}
+montar(StatusConsulta status, TipoConsulta tipo, Long pacienteId, Long profissionalId, LocalDate de, LocalDate ate, PrioridadeAtendimento prioridade) : Predicate<Consulta> {static}
-FiltrosConsulta()
```

Dependências internas: `Consulta`, `PrioridadeAtendimento`, `StatusConsulta`, `TipoConsulta`.

### `FiltrosQuarto`

Pacote: `util` · Fonte: `util/FiltrosQuarto.java`

```text
+porStatus(StatusQuarto status) : Predicate<Quarto> {static}
+porTipo(TipoQuarto tipo) : Predicate<Quarto> {static}
+porAndar(Integer andar) : Predicate<Quarto> {static}
+disponiveis() : Predicate<Quarto> {static}
+montar(StatusQuarto status, TipoQuarto tipo, Integer andar) : Predicate<Quarto> {static}
```

Dependências internas: `Quarto`, `StatusQuarto`, `TipoQuarto`.

### `IndicadoresAtendimento`

Pacote: `util` · Fonte: `util/IndicadoresAtendimento.java`

```text
+CIRURGIA : String {static}
+MODALIDADES : List<String> {static}
-NAO_REALIZADOS : Set<String> {static}
-CONCLUIDOS : Set<String> {static}
+MODALIDADE : Function<Atendimento, String> {static}
+PROFISSIONAL : Function<Atendimento, ChaveProfissional> {static}
+REALIZAVEL : Predicate<Atendimento> {static}
+CONCLUIDO : Predicate<Atendimento> {static}
+filtro(LocalDate de, LocalDate ate, boolean apenasConcluidos) : Predicate<Atendimento> {static}
+porProfissional(Collection<? extends Atendimento> atendimentos, Predicate<Atendimento> filtro) : List<AtendimentosPorProfissionalResponse> {static}
+porModalidade(Collection<? extends Atendimento> atendimentos, Predicate<Atendimento> filtro) : List<AtendimentosPorModalidadeResponse> {static}
+semAtendimentos(Profissional profissional) : AtendimentosPorProfissionalResponse {static}
-completarModalidades(Map<String, Long> contagem) : Map<String, Long> {static}
-IndicadoresAtendimento()
```

Dependências internas: `Atendimento`, `AtendimentosPorModalidadeResponse`, `AtendimentosPorProfissionalResponse`, `ChaveProfissional`, `Consulta`, `Profissional`, `ProfissionalResponse`, `TipoConsulta`.

### `ChaveProfissional`

Pacote: `util` · Fonte: `util/IndicadoresAtendimento.java`

```text
+id : Long
+nome : String
+tipo) : String
```

Dependências internas: nenhuma identificada.

### `IndicadoresConsulta`

Pacote: `util` · Fonte: `util/IndicadoresConsulta.java`

```text
+realizadasNoPeriodo(Collection<? extends Consulta> consultas, LocalDate de, LocalDate ate) : ConsultasRealizadasResponse {static}
-IndicadoresConsulta()
```

Dependências internas: `Consulta`, `ConsultasRealizadasResponse`, `FiltrosConsulta`, `TipoConsulta`.

### `IntervalosAgenda`

Pacote: `util` · Fonte: `util/IntervalosAgenda.java`

```text
+CONSULTA : Duration {static}
+CIRURGIA : Duration {static}
-IntervalosAgenda()
+sobrepostos(LocalDateTime inicioA, Duration duracaoA, LocalDateTime inicioB, Duration duracaoB) : boolean {static}
```

Dependências internas: nenhuma identificada.

### `OrdenacaoConsulta`

Pacote: `util` · Fonte: `util/OrdenacaoConsulta.java`

```text
+DATA_HORA : Comparator<Consulta> {static}
+PRIORIDADE_MAIS_URGENTE : Comparator<Consulta> {static}
+PACIENTE : Comparator<Consulta> {static}
+PROFISSIONAL : Comparator<Consulta> {static}
+STATUS : Comparator<Consulta> {static}
+FILA_EMERGENCIA : Comparator<Consulta> {static}
+de(CriterioOrdenacaoConsulta criterio, boolean inverter) : Comparator<Consulta> {static}
-OrdenacaoConsulta()
```

Dependências internas: `Consulta`, `CriterioOrdenacaoConsulta`, `PrioridadeAtendimento`.

### `CompatibilidadeProfissional`

Pacote: `validation` · Fonte: `validation/CompatibilidadeProfissional.java`

```text
-CompatibilidadeProfissional()
+exigirClinicoGeral(Profissional profissional) : MedicoClinicoGeral {static}
+exigirEspecialista(Profissional profissional, Especialidade especialidade) : MedicoEspecialista {static}
+exigirCirurgiao(Profissional profissional) : Cirurgiao {static}
-desproxiar(Profissional profissional) : Object {static}
```

Dependências internas: `Cirurgiao`, `Especialidade`, `MedicoClinicoGeral`, `MedicoEspecialista`, `Profissional`, `ProfissionalIncompativelException`.

