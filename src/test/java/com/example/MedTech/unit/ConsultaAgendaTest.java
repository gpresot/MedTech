package com.example.MedTech.unit;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.MedTech.exception.AtendimentoIndisponivelException;
import com.example.MedTech.exception.RegraNegocioException;
import com.example.MedTech.model.Consulta;
import com.example.MedTech.model.ConsultaRotina;
import com.example.MedTech.model.MedicoClinicoGeral;
import com.example.MedTech.model.Paciente;
import com.example.MedTech.model.Profissional;

import static org.junit.jupiter.api.Assertions.*;

/** Regras de agenda da própria consulta: janela de conflito e quando ela libera o horário (sem Spring). */
class ConsultaAgendaTest {

    private static final LocalDate DIA = LocalDate.of(2027, 3, 10);

    private Consulta consulta;

    @BeforeEach
    void criarConsulta() {
        Paciente paciente = new Paciente("Maria", "44444444444", LocalDate.of(1990, 1, 1),
                "31944444444", "Rua A", "maria@teste.com");
        Profissional medico = new MedicoClinicoGeral("Dr. Clínico", "11111111111",
                "c@teste.com", "31911111111", "CRM1");
        consulta = new ConsultaRotina(paciente, medico, DIA, LocalTime.of(14, 0), "Revisão", null);
    }

    @Test
    void mesmoHorarioEJanelaDeTrintaMinutosConflitam() {
        assertTrue(consulta.conflitaCom(DIA, LocalTime.of(14, 0)));
        assertTrue(consulta.conflitaCom(DIA, LocalTime.of(14, 29)));
        assertTrue(consulta.conflitaCom(DIA, LocalTime.of(13, 31)));
    }

    @Test
    void consultasColadasNaoConflitam() {
        assertFalse(consulta.conflitaCom(DIA, LocalTime.of(14, 30)));
        assertFalse(consulta.conflitaCom(DIA, LocalTime.of(13, 30)));
        assertFalse(consulta.conflitaCom(DIA, LocalTime.of(15, 0)));
    }

    @Test
    void outroDiaNaoConflita() {
        assertFalse(consulta.conflitaCom(DIA.plusDays(1), LocalTime.of(14, 0)));
        assertFalse(consulta.conflitaCom(null, LocalTime.of(14, 0)));
        assertFalse(consulta.conflitaCom(DIA, null));
    }

    @Test
    void agendadaConfirmadaEmAtendimentoEConcluidaOcupamAAgenda() {
        assertTrue(consulta.ocupaAgenda());
        consulta.confirmar();
        assertTrue(consulta.ocupaAgenda());
        consulta.iniciar();
        assertTrue(consulta.ocupaAgenda());
        consulta.concluir("ok");
        assertTrue(consulta.ocupaAgenda());
    }

    @Test
    void canceladaEFaltaLiberamOHorario() {
        consulta.cancelar();
        assertFalse(consulta.ocupaAgenda());

        consulta = new ConsultaRotina(consulta.getPaciente(), consulta.getProfissional(),
                DIA, LocalTime.of(14, 0), "Revisão", null);
        consulta.registrarNaoComparecimento();
        assertFalse(consulta.ocupaAgenda());
    }

    @Test
    void consultaSemPrioridadeDevolveNulo() {
        assertNull(consulta.getPrioridade());
    }

    @Test
    void excecaoDeIndisponibilidadeContinuaSendoRegraDeNegocio() {
        var profissional = AtendimentoIndisponivelException.profissionalOcupado(DIA, LocalTime.of(14, 0));
        var paciente = AtendimentoIndisponivelException.pacienteOcupado(DIA, LocalTime.of(14, 0));

        assertInstanceOf(RegraNegocioException.class, profissional);
        assertInstanceOf(RegraNegocioException.class, paciente);
        assertTrue(profissional.getMessage().contains("profissional"));
        assertTrue(paciente.getMessage().contains("paciente"));
        assertTrue(profissional.getMessage().contains("14:00"));
    }
}
