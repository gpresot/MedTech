package com.example.MedTech.dto;

import java.util.Map;

public record AtendimentosPorProfissionalResponse(
        Long profissionalId,
        String nome,
        String tipo,
        long total,
        Map<String, Long> porModalidade) {
}
