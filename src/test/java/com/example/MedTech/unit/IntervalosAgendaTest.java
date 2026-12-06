package com.example.MedTech.unit;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import com.example.MedTech.util.IntervalosAgenda;
import static org.junit.jupiter.api.Assertions.*;

class IntervalosAgendaTest {
    private final LocalDateTime inicio = LocalDateTime.of(2027, 3, 10, 23, 45);

    @Test
    void consultaCruzaMeiaNoite() {
        assertTrue(IntervalosAgenda.sobrepostos(inicio, IntervalosAgenda.CONSULTA,
                inicio.plusMinutes(20), IntervalosAgenda.CONSULTA));
    }

    @Test
    void cirurgiaEConsultaConflitamComDuracoesDiferentes() {
        assertTrue(IntervalosAgenda.sobrepostos(inicio, IntervalosAgenda.CIRURGIA,
                inicio.plusMinutes(100), IntervalosAgenda.CONSULTA));
        assertTrue(IntervalosAgenda.sobrepostos(inicio.plusMinutes(100), IntervalosAgenda.CONSULTA,
                inicio, IntervalosAgenda.CIRURGIA));
    }

    @Test
    void intervalosContiguosSaoPermitidos() {
        assertFalse(IntervalosAgenda.sobrepostos(inicio, IntervalosAgenda.CIRURGIA,
                inicio.plusHours(2), IntervalosAgenda.CONSULTA));
    }
}
