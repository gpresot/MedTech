package com.example.MedTech.unit;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.function.Predicate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.MedTech.enums.Especialidade;
import com.example.MedTech.enums.PrioridadeAtendimento;
import com.example.MedTech.enums.StatusConsulta;
import com.example.MedTech.enums.TipoConsulta;
import com.example.MedTech.model.AtendimentoEmergencia;
import com.example.MedTech.model.Consulta;
import com.example.MedTech.model.ConsultaEspecializada;
import com.example.MedTech.model.ConsultaRotina;
import com.example.MedTech.model.MedicoClinicoGeral;
import com.example.MedTech.model.MedicoEspecialista;
import com.example.MedTech.model.Paciente;
import com.example.MedTech.model.Profissional;
import com.example.MedTech.util.FiltrosConsulta;

import static org.junit.jupiter.api.Assertions.*;

/** Filtros genéricos de consulta (Predicate), sem Spring e sem banco. */
class FiltrosConsultaTest {

    private static final LocalDate DIA = LocalDate.of(2027, 3, 10);

    private Paciente maria;
    private Paciente joao;
    private Profissional clinico;
    private Profissional cardiologista;

    private Consulta rotinaDaMaria;
    private Consulta rotinaConcluidaDoJoao;
    private Consulta especializadaDaMaria;
    private Consulta emergenciaCritica;
    private Consulta emergenciaBaixaCancelada;
    private List<Consulta> todas;

    @BeforeEach
    void criarCenario() {
        maria = new Paciente("Maria", "44444444444", LocalDate.of(1990, 1, 1), "31944444444", "Rua A", "m@teste.com");
        definirId(maria, 1L);
        joao = new Paciente("João", "55555555555", LocalDate.of(1985, 5, 5), "31955555555", "Rua B", "j@teste.com");
        definirId(joao, 2L);
        clinico = new MedicoClinicoGeral("Dr. Clínico", "11111111111", "c@teste.com", "31911111111", "CRM1");
        clinico.setId(10L);
        cardiologista = new MedicoEspecialista("Dra. Cardio", "22222222222", "e@teste.com",
                "31922222222", "CRM2", Especialidade.CARDIOLOGIA);
        cardiologista.setId(20L);

        rotinaDaMaria = new ConsultaRotina(maria, clinico, DIA, LocalTime.of(9, 0), "Revisão", null);
        rotinaConcluidaDoJoao = new ConsultaRotina(joao, clinico, DIA.plusDays(2), LocalTime.of(9, 0), "Revisão", null);
        rotinaConcluidaDoJoao.iniciar();
        rotinaConcluidaDoJoao.concluir("ok");
        especializadaDaMaria = new ConsultaEspecializada(maria, cardiologista, DIA.plusDays(5),
                LocalTime.of(10, 0), "Coração", null, Especialidade.CARDIOLOGIA);
        emergenciaCritica = new AtendimentoEmergencia(joao, clinico, DIA, LocalTime.of(11, 0),
                "Dor no peito", null, PrioridadeAtendimento.CRITICA);
        emergenciaBaixaCancelada = new AtendimentoEmergencia(maria, clinico, DIA.plusDays(1), LocalTime.of(12, 0),
                "Febre", null, PrioridadeAtendimento.BAIXA);
        emergenciaBaixaCancelada.cancelar();

        todas = List.of(rotinaDaMaria, rotinaConcluidaDoJoao, especializadaDaMaria,
                emergenciaCritica, emergenciaBaixaCancelada);
    }

    /** Paciente não tem setId (o id vem do banco); aqui basta preencher o campo. */
    private static void definirId(Paciente paciente, Long id) {
        try {
            var campo = Paciente.class.getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(paciente, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private List<Consulta> filtrar(Predicate<Consulta> filtro) {
        return todas.stream().filter(filtro).toList();
    }

    @Test
    void parametroNuloNaoFiltraNada() {
        assertEquals(5, filtrar(FiltrosConsulta.porStatus(null)).size());
        assertEquals(5, filtrar(FiltrosConsulta.porTipo(null)).size());
        assertEquals(5, filtrar(FiltrosConsulta.doPaciente(null)).size());
        assertEquals(5, filtrar(FiltrosConsulta.doProfissional(null)).size());
        assertEquals(5, filtrar(FiltrosConsulta.comPrioridade(null)).size());
        assertEquals(5, filtrar(FiltrosConsulta.noPeriodo(null, null)).size());
        assertEquals(5, filtrar(FiltrosConsulta.montar(null, null, null, null, null, null, null)).size());
    }

    @Test
    void filtraPorStatusETipo() {
        assertEquals(List.of(rotinaDaMaria, especializadaDaMaria, emergenciaCritica),
                filtrar(FiltrosConsulta.porStatus(StatusConsulta.AGENDADA)));
        assertEquals(List.of(emergenciaCritica, emergenciaBaixaCancelada),
                filtrar(FiltrosConsulta.porTipo(TipoConsulta.EMERGENCIA)));
        assertEquals(List.of(emergenciaCritica), filtrar(
                FiltrosConsulta.porTipo(TipoConsulta.EMERGENCIA).and(FiltrosConsulta.porStatus(StatusConsulta.AGENDADA))));
    }

    @Test
    void filtraPorPacienteEProfissional() {
        assertEquals(List.of(rotinaDaMaria, especializadaDaMaria, emergenciaBaixaCancelada),
                filtrar(FiltrosConsulta.doPaciente(1L)));
        assertEquals(List.of(especializadaDaMaria), filtrar(FiltrosConsulta.doProfissional(20L)));
        assertTrue(filtrar(FiltrosConsulta.doPaciente(99L)).isEmpty());
    }

    @Test
    void filtraPorPrioridadeExataEMinima() {
        assertEquals(List.of(emergenciaCritica), filtrar(FiltrosConsulta.comPrioridade(PrioridadeAtendimento.CRITICA)));
        // Consultas sem prioridade nunca passam pelo filtro de prioridade.
        assertEquals(List.of(emergenciaCritica), filtrar(FiltrosConsulta.comPrioridadeMinima(PrioridadeAtendimento.ALTA)));
        assertEquals(List.of(emergenciaCritica, emergenciaBaixaCancelada),
                filtrar(FiltrosConsulta.comPrioridadeMinima(PrioridadeAtendimento.BAIXA)));
    }

    @Test
    void periodoEInclusivoNosDoisLimites() {
        assertEquals(List.of(rotinaDaMaria, emergenciaCritica, emergenciaBaixaCancelada),
                filtrar(FiltrosConsulta.noPeriodo(DIA, DIA.plusDays(1))));
        assertEquals(List.of(rotinaConcluidaDoJoao, especializadaDaMaria),
                filtrar(FiltrosConsulta.noPeriodo(DIA.plusDays(2), null)));
        assertEquals(List.of(rotinaDaMaria, emergenciaCritica),
                filtrar(FiltrosConsulta.noPeriodo(null, DIA)));
    }

    @Test
    void periodoInvertidoEInvalido() {
        assertThrows(IllegalArgumentException.class, () -> FiltrosConsulta.noPeriodo(DIA.plusDays(1), DIA));
    }

    @Test
    void realizadasSaoSoAsConcluidasDentroDoPeriodo() {
        assertEquals(List.of(rotinaConcluidaDoJoao), filtrar(FiltrosConsulta.REALIZADA));
        assertEquals(List.of(rotinaConcluidaDoJoao),
                filtrar(FiltrosConsulta.realizadasNoPeriodo(DIA, DIA.plusDays(2))));
        assertTrue(filtrar(FiltrosConsulta.realizadasNoPeriodo(DIA, DIA.plusDays(1))).isEmpty());
    }

    @Test
    void emAbertoExcluiEncerradas() {
        assertEquals(List.of(rotinaDaMaria, especializadaDaMaria, emergenciaCritica),
                filtrar(FiltrosConsulta.EM_ABERTO_AGORA));
    }

    @Test
    void montarCombinaTodosOsFiltros() {
        var filtro = FiltrosConsulta.montar(StatusConsulta.AGENDADA, null, 1L, null,
                DIA, DIA.plusDays(1), null);
        assertEquals(List.of(rotinaDaMaria), filtrar(filtro));

        var soEmergencia = FiltrosConsulta.montar(null, TipoConsulta.EMERGENCIA, null, 10L,
                null, null, PrioridadeAtendimento.CRITICA);
        assertEquals(List.of(emergenciaCritica), filtrar(soEmergencia));
    }
}
