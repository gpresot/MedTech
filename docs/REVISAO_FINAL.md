# Revisão final — MedTech

Esta revisão preserva a autoria acadêmica, a organização em camadas e a identidade visual existentes. Os PDFs e diagramas de sprints anteriores permanecem como registros históricos; o fonte `diagrama-classes-final.mmd` complementa a modelagem atual.

## Conferência dos requisitos

| Exigência do enunciado | Local no projeto |
| --- | --- |
| Compatibilidade profissional/modalidade e especialidade | `validation/CompatibilidadeProfissional.java`, subclasses de Consulta, ProcedimentoCirurgicoService |
| Impedir atendimentos simultâneos de paciente e profissional | `DisponibilidadeAtendimento`, `IntervalosAgenda`, travas transacionais de ConsultaRepository |
| Reserva da sala cirúrgica | ProcedimentoCirurgicoService, SalaCirurgicaRepository, tela de procedimentos |
| Vagas, capacidade, alta e histórico de internação | Quarto, Internacao, HistoricoMedico e serviços correspondentes |
| Filtrar paciente, profissional, situação, prioridade e período | ConsultaController, FiltrosConsulta, tela de consultas |
| Quartos disponíveis | QuartoController e tela de quartos |
| Ordem de emergência | OrdenacaoConsulta, filtro de emergência na tela |
| Indicadores de consultas concluídas por período | GET /consultas/indicadores/realizadas, tela Indicadores |
| Indicadores por modalidade, profissional e ocupação | IndicadoresProfissionalService, IndicadoresAtendimento e QuartoService |
| Interfaces funcionais | Predicate, Comparator, operações de Stream, utilitários de filtros e indicadores |
| Exceções personalizadas | AtendimentoIndisponivelException, ProfissionalIncompativelException, QuartoSemVagasException e GlobalExceptionHandler |
| Testes JUnit | src/test/java (unitários, integração e concorrência) |
| Integração front-end, API e persistência | Templates Thymeleaf, JS compartilhado, controllers, serviços e repositórios JPA |
| Justificativa do banco de dados | README.md |

## Decisões de implementação

- Consultas reservam 30 minutos e cirurgias 2 horas; são durações convencionadas pela equipe no modelo, não tempos clínicos universais.
- Intervalos contíguos são permitidos; sobreposições inclusive entre dias e modalidades são recusadas. Cancelamento libera a agenda; faltas também liberam consultas.
- O agendamento cirúrgico exige sala ativa, paciente internado e cirurgião. O bloqueio pessimista de sala, paciente e profissional serializa novas reservas concorrentes.
- O cadastro de doutor exige código de convite do ambiente. A autorização é determinada pelo papel armazenado na conta, não pela existência de um registro profissional com o mesmo e-mail.
- O token CSRF acompanha as ações dos formulários e chamadas REST feitas pelo navegador.
- Remarcação e encaminhamento de consulta ganharam ações na interface.
- E-mails vinculados a contas e registros com atendimentos não podem ser excluídos ou desvinculados inadvertidamente.
- O antigo widget reCAPTCHA não possuía verificação no servidor: foi removido para não oferecer uma falsa proteção.
- O banco e as contas existentes não foram alterados. Leia MIGRACAO_CONTAS.md antes de executar sobre dados antigos.

## Roteiro de demonstração (somente dados fictícios)

1. Crie um cadastro de paciente e um de doutor com convite. Faça login nos dois perfis separadamente e confira as permissões.
2. Como doutor, cadastre um clínico geral, um cirurgião, um especialista, um quarto e uma sala cirúrgica.
3. Agende uma consulta de rotina. Tente outra com o mesmo paciente ou profissional em horário sobreposto; espere rejeição. Teste também horários consecutivos e especialidade incompatível.
4. Registre internação, preencha as vagas de um quarto e tente ultrapassar a capacidade. Registre alta de um paciente sem cirurgia pendente; confira a vaga liberada e o histórico.
5. Agende cirurgia para paciente internado. Tente reservar a mesma sala com outro paciente e cirurgião durante a janela de duas horas. Tente agendar uma consulta do primeiro paciente durante a cirurgia.
6. Confirme, inicie e conclua uma consulta. Encaminhe uma consulta de rotina para uma especialidade. Na tela Indicadores, escolha o período e confira as consultas concluídas, os atendimentos por modalidade/profissional e a ocupação.
7. Use os filtros combinados e a fila de emergência. Como paciente, confirme que não é permitido acessar as páginas de gestão.
8. Execute `./mvnw test` (Linux/macOS) ou `.\mvnw.cmd test` (Windows) antes da entrega.

## Validação desta revisão

Foram identificados 153 métodos anotados com @Test, 58 no pacote unit. O Maven foi tentado com e sem acesso ao repositório de dependências, mas o ambiente de revisão não conseguiu resolver repo.maven.apache.org e tem Java 21, enquanto o projeto usa JDK 25. A verificação de sintaxe dos 12 scripts JavaScript passou sem erros. Portanto, a compilação, os testes JUnit e a execução ponta a ponta não foram confirmados neste ambiente. Rode os testes no computador da equipe com a versão correta do JDK e acesso ao Maven Central. A revisão não é uma certificação para uso hospitalar real.

Em uma implantação real, seria necessário separar os privilégios administrativos dos clínicos, limitar o acesso ao prontuário por vínculo assistencial, definir auditoria, políticas de retenção e backup, proteção contra abuso de login/convites e assegurar HTTPS. Não utilize dados reais de pacientes nesta demonstração acadêmica.
