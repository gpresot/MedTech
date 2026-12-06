package com.example.MedTech.dto;

public record OcupacaoQuartosResponse(
        long total,
        long disponiveis,
        long ocupados,
        long emManutencao) {
}
