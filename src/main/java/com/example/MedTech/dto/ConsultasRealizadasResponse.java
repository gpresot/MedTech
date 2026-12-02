package com.example.MedTech.dto;

import java.time.LocalDate;
import java.util.Map;

import com.example.MedTech.enums.TipoConsulta;

/**
 * Consultas realizadas (concluídas) num período. {@code de} e {@code ate} são
 * inclusivos e podem ser nulos (sem limite); {@code porTipo} traz todos os
 * tipos, com 0 onde não houve consulta.
 */
public record ConsultasRealizadasResponse(
        LocalDate de,
        LocalDate ate,
        long total,
        Map<TipoConsulta, Long> porTipo) {
}
