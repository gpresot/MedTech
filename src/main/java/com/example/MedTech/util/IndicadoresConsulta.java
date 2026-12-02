package com.example.MedTech.util;

import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import com.example.MedTech.dto.ConsultasRealizadasResponse;
import com.example.MedTech.enums.TipoConsulta;
import com.example.MedTech.model.Consulta;

/**
 * Indicadores calculados só sobre consultas. Não acessa banco: recebe a lista
 * pronta, então é testável sem Spring.
 */
public final class IndicadoresConsulta {

    /**
     * Quantas consultas foram realizadas (concluídas) entre {@code de} e
     * {@code ate}, inclusive, no total e por tipo. Limites nulos = sem limite.
     */
    public static ConsultasRealizadasResponse realizadasNoPeriodo(
            Collection<? extends Consulta> consultas, LocalDate de, LocalDate ate) {

        Predicate<Consulta> filtro = FiltrosConsulta.realizadasNoPeriodo(de, ate);

        Map<TipoConsulta, Long> contagem = consultas.stream()
                .map(c -> (Consulta) c)
                .filter(filtro)
                .collect(Collectors.groupingBy(Consulta::getTipo,
                        () -> new EnumMap<>(TipoConsulta.class), Collectors.counting()));

        // Todos os tipos aparecem, mesmo com 0.
        Map<TipoConsulta, Long> porTipo = new EnumMap<>(TipoConsulta.class);
        for (TipoConsulta tipo : TipoConsulta.values()) {
            porTipo.put(tipo, contagem.getOrDefault(tipo, 0L));
        }
        long total = porTipo.values().stream().mapToLong(Long::longValue).sum();
        return new ConsultasRealizadasResponse(de, ate, total, porTipo);
    }

    private IndicadoresConsulta() {
    }
}
