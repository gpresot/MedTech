package com.example.MedTech.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.MedTech.dto.SalaCirurgicaRequest;
import com.example.MedTech.dto.SalaCirurgicaResponse;
import com.example.MedTech.enums.StatusProcedimento;
import com.example.MedTech.exception.RecursoNaoEncontradoException;
import com.example.MedTech.exception.RegraNegocioException;
import com.example.MedTech.model.SalaCirurgica;
import com.example.MedTech.repository.ProcedimentoCirurgicoRepository;
import com.example.MedTech.repository.SalaCirurgicaRepository;

@Service
@Transactional
public class SalaCirurgicaService {

    /** Procedimentos que ainda vão ocupar (ou estão ocupando) a sala. */
    private static final List<StatusProcedimento> PENDENTES =
            List.of(StatusProcedimento.AGENDADO, StatusProcedimento.EM_ANDAMENTO);

    private final SalaCirurgicaRepository salaRepository;
    private final ProcedimentoCirurgicoRepository procedimentoRepository;

    public SalaCirurgicaService(SalaCirurgicaRepository salaRepository,
            ProcedimentoCirurgicoRepository procedimentoRepository) {
        this.salaRepository = salaRepository;
        this.procedimentoRepository = procedimentoRepository;
    }

    @Transactional(readOnly = true)
    public List<SalaCirurgicaResponse> listarAtivas() {
        return salaRepository.findByAtivaTrueOrderByNomeAsc().stream()
                .map(SalaCirurgicaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<SalaCirurgicaResponse> listarTodas() {
        return salaRepository.findAllByOrderByNomeAsc().stream()
                .map(SalaCirurgicaResponse::de).toList();
    }

    public SalaCirurgicaResponse cadastrar(SalaCirurgicaRequest request) {
        String nome = request.nome().trim();
        if (salaRepository.existsByNomeIgnoreCase(nome)) {
            throw new RegraNegocioException("Já existe uma sala cirúrgica com esse nome.");
        }
        return SalaCirurgicaResponse.de(salaRepository.save(new SalaCirurgica(nome)));
    }

    public SalaCirurgicaResponse atualizar(Long id, SalaCirurgicaRequest request) {
        SalaCirurgica sala = obterParaAtualizar(id);
        String nome = request.nome().trim();
        if (salaRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new RegraNegocioException("Já existe uma sala cirúrgica com esse nome.");
        }
        sala.renomear(nome);
        return SalaCirurgicaResponse.de(sala);
    }

    public SalaCirurgicaResponse desativar(Long id) {
        SalaCirurgica sala = obterParaAtualizar(id);
        if (procedimentoRepository.existsBySalaCirurgicaIdAndStatusIn(id, PENDENTES)) {
            throw new RegraNegocioException(
                    "A sala possui cirurgia agendada ou em andamento e não pode ser desativada.");
        }
        sala.desativar();
        return SalaCirurgicaResponse.de(sala);
    }

    public SalaCirurgicaResponse ativar(Long id) {
        SalaCirurgica sala = obterParaAtualizar(id);
        sala.ativar();
        return SalaCirurgicaResponse.de(sala);
    }

    /** Usa o mesmo bloqueio do agendamento, para não desativar a sala durante uma reserva. */
    private SalaCirurgica obterParaAtualizar(Long id) {
        return salaRepository.buscarParaReservar(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sala cirúrgica não encontrada."));
    }
}
