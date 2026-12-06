package com.example.MedTech.dto;

import java.time.LocalDateTime;

import com.example.MedTech.enums.StatusProcedimento;
import com.example.MedTech.enums.TipoCirurgia;
import com.example.MedTech.model.ProcedimentoCirurgico;

public record ProcedimentoResponse(
        Long id,
        Long internacaoId,
        Long pacienteId,
        String pacienteNome,
        Long cirurgiaoId,
        String cirurgiaoNome,
        Long salaCirurgicaId,
        String salaCirurgicaNome,
        String descricao,
        TipoCirurgia tipo,
        LocalDateTime dataHora,
        LocalDateTime dataHoraInicioEfetivo,
        LocalDateTime dataHoraFimEfetivo,
        StatusProcedimento status,
        String observacoesPreOperatorias,
        String observacoesPosOperatorias) {

    public static ProcedimentoResponse de(ProcedimentoCirurgico p) {
        var paciente = p.getPaciente();
        return new ProcedimentoResponse(
                p.getId(), p.getInternacao().getId(),
                paciente.getId(), paciente.getNome(),
                p.getCirurgiao().getId(), p.getCirurgiao().getNome(),
                p.getSalaCirurgica() != null ? p.getSalaCirurgica().getId() : null,
                p.getSalaCirurgica() != null ? p.getSalaCirurgica().getNome() : null,
                p.getDescricao(), p.getTipo(), p.getDataHora(),
                p.getDataHoraInicioEfetivo(), p.getDataHoraFimEfetivo(), p.getStatus(),
                p.getObservacoesPreOperatorias(), p.getObservacoesPosOperatorias());
    }
}
