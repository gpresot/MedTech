package com.example.MedTech.dto;

import java.time.LocalDateTime;

import com.example.MedTech.enums.TipoCirurgia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ProcedimentoRequest(
        @NotNull(message = "A internação é obrigatória.") Long internacaoId,
        @NotNull(message = "O cirurgião é obrigatório.") Long cirurgiaoId,
        @NotBlank(message = "A descrição é obrigatória.") String descricao,
        @NotNull(message = "A data e hora são obrigatórias.") LocalDateTime dataHora,
        String observacoesPreOperatorias,
        TipoCirurgia tipo,
        @NotNull(message = "A sala cirúrgica é obrigatória.") Long salaCirurgicaId) {

    public ProcedimentoRequest(Long internacaoId, Long cirurgiaoId, String descricao,
            LocalDateTime dataHora, String observacoesPreOperatorias, TipoCirurgia tipo) {
        this(internacaoId, cirurgiaoId, descricao, dataHora, observacoesPreOperatorias, tipo, null);
    }

    public ProcedimentoRequest(Long internacaoId, Long cirurgiaoId, String descricao,
            LocalDateTime dataHora, String observacoesPreOperatorias) {
        this(internacaoId, cirurgiaoId, descricao, dataHora, observacoesPreOperatorias,
                TipoCirurgia.ELETIVA, null);
    }
}
