package com.example.MedTech.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.MedTech.dto.ProcedimentoRequest;
import com.example.MedTech.dto.ProfissionalResumoResponse;
import com.example.MedTech.dto.ProcedimentoResponse;
import com.example.MedTech.enums.StatusProcedimento;
import com.example.MedTech.enums.TipoCirurgia;
import com.example.MedTech.exception.RecursoNaoEncontradoException;
import com.example.MedTech.exception.RegraNegocioException;
import com.example.MedTech.model.Cirurgiao;
import com.example.MedTech.model.Profissional;
import com.example.MedTech.validation.CompatibilidadeProfissional;
import com.example.MedTech.model.Internacao;
import com.example.MedTech.model.ProcedimentoCirurgico;
import com.example.MedTech.model.SalaCirurgica;
import com.example.MedTech.repository.CirurgiaoRepository;
import com.example.MedTech.repository.InternacaoRepository;
import com.example.MedTech.repository.ProcedimentoCirurgicoRepository;
import com.example.MedTech.repository.SalaCirurgicaRepository;
import com.example.MedTech.repository.ConsultaRepository;
import com.example.MedTech.exception.AtendimentoIndisponivelException;
import com.example.MedTech.util.IntervalosAgenda;

@Service
@Transactional
public class ProcedimentoCirurgicoService {

    static final Duration DURACAO_PADRAO = IntervalosAgenda.CIRURGIA;
    private static final List<StatusProcedimento> ATIVOS =
            List.of(StatusProcedimento.AGENDADO, StatusProcedimento.EM_ANDAMENTO, StatusProcedimento.CONCLUIDO);

    private final ProcedimentoCirurgicoRepository procedimentoRepository;
    private final InternacaoRepository internacaoRepository;
    private final ConsultaRepository consultaRepository;
    private final DisponibilidadeAtendimento disponibilidade;
    private final CirurgiaoRepository cirurgiaoRepository;
    private final SalaCirurgicaRepository salaRepository;

    public ProcedimentoCirurgicoService(ProcedimentoCirurgicoRepository procedimentoRepository,
            InternacaoRepository internacaoRepository,
            ConsultaRepository consultaRepository,
            CirurgiaoRepository cirurgiaoRepository,
            SalaCirurgicaRepository salaRepository, DisponibilidadeAtendimento disponibilidade) {
        this.procedimentoRepository = procedimentoRepository;
        this.internacaoRepository = internacaoRepository;
        this.consultaRepository = consultaRepository;
        this.disponibilidade = disponibilidade;
        this.cirurgiaoRepository = cirurgiaoRepository;
        this.salaRepository = salaRepository;
    }

    @Transactional(readOnly = true)
    public List<ProfissionalResumoResponse> listarCirurgioes() {
        return cirurgiaoRepository.findAllByOrderByNomeAsc().stream()
                .map(ProfissionalResumoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<ProcedimentoResponse> listar() {
        return procedimentoRepository.findAll().stream().map(ProcedimentoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<ProcedimentoResponse> listarPorInternacao(Long internacaoId) {
        return procedimentoRepository.findByInternacaoIdOrderByDataHoraDesc(internacaoId)
                .stream().map(ProcedimentoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<ProcedimentoResponse> listarPorPaciente(Long pacienteId) {
        return procedimentoRepository.findByInternacaoPacienteIdOrderByDataHoraDesc(pacienteId)
                .stream().map(ProcedimentoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public ProcedimentoResponse buscar(Long id) {
        return ProcedimentoResponse.de(obter(id));
    }

    public ProcedimentoResponse agendar(ProcedimentoRequest req) {
        Internacao internacao = internacaoRepository.buscarParaAtualizar(req.internacaoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Internação " + req.internacaoId() + " não encontrada."));

        if (!internacao.estaAtiva()) {
            throw new RegraNegocioException(
                    "A cirurgia exige que o paciente tenha uma internação ativa.");
        }

        consultaRepository.buscarPacienteParaAgendar(internacao.getPaciente().getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente não encontrado."));
        Profissional profissional = consultaRepository.buscarProfissionalParaAgendar(req.cirurgiaoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Profissional " + req.cirurgiaoId() + " não encontrado."));

        Cirurgiao cirurgiao = CompatibilidadeProfissional.exigirCirurgiao(profissional);

        if (!req.dataHora().isAfter(LocalDateTime.now())) {
            throw new RegraNegocioException("A cirurgia deve ser agendada para uma data futura.");
        }

        if (req.salaCirurgicaId() == null) {
            throw new IllegalArgumentException("A sala cirúrgica é obrigatória.");
        }
        SalaCirurgica sala = salaRepository.buscarParaReservar(req.salaCirurgicaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sala cirúrgica não encontrada."));
        if (!sala.isAtiva()) {
            throw new RegraNegocioException("A sala cirúrgica selecionada está inativa.");
        }

        disponibilidade.verificar(internacao.getPaciente().getId(), cirurgiao.getId(),
                req.dataHora(), DURACAO_PADRAO, null);
        LocalDateTime inicio = req.dataHora().minus(DURACAO_PADRAO);
        LocalDateTime fim = req.dataHora().plus(DURACAO_PADRAO);

        if (procedimentoRepository.contarConflitosDaSala(sala.getId(), ATIVOS, inicio, fim) > 0) {
            throw new AtendimentoIndisponivelException("A sala cirúrgica já possui outro procedimento nesse horário.");
        }

        TipoCirurgia tipo = req.tipo() != null ? req.tipo() : TipoCirurgia.ELETIVA;
        ProcedimentoCirurgico procedimento = new ProcedimentoCirurgico(internacao, cirurgiao, sala,
                req.descricao().trim(), tipo, req.dataHora(), req.observacoesPreOperatorias());

        return ProcedimentoResponse.de(procedimentoRepository.save(procedimento));
    }

    public ProcedimentoResponse registrarObservacoesPreOperatorias(Long id, String observacoes) {
        ProcedimentoCirurgico procedimento = obterParaAtualizar(id);
        procedimento.registrarObservacoesPreOperatorias(observacoes);
        return ProcedimentoResponse.de(procedimento);
    }

    public ProcedimentoResponse iniciar(Long id) {
        ProcedimentoCirurgico procedimento = obterParaAtualizar(id);
        procedimento.iniciar();
        return ProcedimentoResponse.de(procedimento);
    }

    public ProcedimentoResponse concluir(Long id, String observacoesPos) {
        ProcedimentoCirurgico procedimento = obterParaAtualizar(id);
        procedimento.concluir(observacoesPos);
        return ProcedimentoResponse.de(procedimento);
    }

    public ProcedimentoResponse cancelar(Long id) {
        ProcedimentoCirurgico procedimento = obterParaAtualizar(id);
        procedimento.cancelar();
        return ProcedimentoResponse.de(procedimento);
    }

    private ProcedimentoCirurgico obterParaAtualizar(Long id) {
        return procedimentoRepository.buscarParaAtualizar(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Procedimento " + id + " não encontrado."));
    }

    private ProcedimentoCirurgico obter(Long id) {
        return procedimentoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Procedimento " + id + " não encontrado."));
    }
}
