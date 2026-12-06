package com.example.MedTech.dto;

import java.time.LocalDate;
import java.util.Map;

import com.example.MedTech.enums.TipoConsulta;

public record ConsultasRealizadasResponse(
        LocalDate de,
        LocalDate ate,
        long total,
        Map<TipoConsulta, Long> porTipo) {
}
