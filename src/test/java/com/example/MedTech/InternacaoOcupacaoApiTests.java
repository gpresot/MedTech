package com.example.MedTech;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.example.MedTech.dto.InternacaoRequest;
import com.example.MedTech.enums.TipoQuarto;
import com.example.MedTech.exception.QuartoSemVagasException;
import com.example.MedTech.model.MedicoClinicoGeral;
import com.example.MedTech.model.Paciente;
import com.example.MedTech.model.Quarto;
import com.example.MedTech.repository.PacienteRepository;
import com.example.MedTech.repository.ProfissionalRepository;
import com.example.MedTech.repository.QuartoRepository;
import com.example.MedTech.service.InternacaoService;

import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:ocupacao;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.show-sql=false",
    "logging.level.org.springframework.security=WARN"
})
@Transactional
@WithMockUser(roles = "DOUTOR")
class InternacaoOcupacaoApiTests {

    @Autowired
    private WebApplicationContext contexto;

    @Autowired
    private PacienteRepository pacienteRepository;

    @Autowired
    private ProfissionalRepository profissionalRepository;

    @Autowired
    private QuartoRepository quartoRepository;

    @Autowired
    private InternacaoService internacaoService;

    private MockMvc mvc;
    private Paciente paciente;
    private Paciente outroPaciente;
    private MedicoClinicoGeral medico;
    private Quarto quarto;
    private Quarto outroQuarto;
    private final LocalDate entrada = LocalDate.of(2026, 12, 1);
    private final LocalDate alta = LocalDate.of(2026, 12, 5);

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        paciente = pacienteRepository.save(new Paciente("Paciente teste", "11111111111",
                LocalDate.of(1990, 1, 1), "31999990001", "Rua A", "um@teste.com"));
        outroPaciente = pacienteRepository.save(new Paciente("Outro paciente", "22222222222",
                LocalDate.of(1992, 1, 1), "31999990002", "Rua B", "dois@teste.com"));
        medico = profissionalRepository.save(new MedicoClinicoGeral("Médico teste", "33333333333",
                "medico@teste.com", "31999990003", "CRM111"));
        quarto = quartoRepository.save(new Quarto(101, 1, TipoQuarto.UTI, 1));
        outroQuarto = quartoRepository.save(new Quarto(201, 2, TipoQuarto.APARTAMENTO, 2));
    }

    @Test
    void quartoSemVagasRetorna409ComExcecaoPersonalizada() throws Exception {
        internacaoService.registrarEntrada(requisicao(paciente, quarto));

        mvc.perform(post("/internacoes").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(corpo(outroPaciente, quarto)))
                .andExpect(status().isConflict())
                .andExpect(content().string("O quarto 101 não possui vaga disponível."))
                .andExpect(resultado -> assertInstanceOf(QuartoSemVagasException.class,
                        resultado.getResolvedException()));

        assertEquals(1, quartoRepository.findById(quarto.getId()).orElseThrow().getOcupacaoAtual());
    }

    @Test
    void impedirPacienteEmDoisQuartosAoMesmoTempo() throws Exception {
        internacaoService.registrarEntrada(requisicao(paciente, quarto));

        mvc.perform(post("/internacoes").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(corpo(paciente, outroQuarto)))
                .andExpect(status().isConflict());

        assertEquals(0, outroQuarto.getOcupacaoAtual());
    }

    @Test
    void altaPreservaHistoricoEPermiteNovaInternacao() throws Exception {
        Long id = internacaoService.registrarEntrada(requisicao(paciente, quarto)).id();
        internacaoService.registrarAlta(id, alta);
        internacaoService.registrarEntrada(requisicao(paciente, outroQuarto));

        mvc.perform(get("/internacoes/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataEntrada").value(entrada.toString()))
                .andExpect(jsonPath("$.dataEfetivaAlta").value(alta.toString()))
                .andExpect(jsonPath("$.quartoId").value(quarto.getId()))
                .andExpect(jsonPath("$.quartoNumero").value(101))
                .andExpect(jsonPath("$.ativa").value(false));
        mvc.perform(get("/internacoes/paciente/{id}", paciente.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        assertEquals(0, quarto.getOcupacaoAtual());
        assertEquals(1, outroQuarto.getOcupacaoAtual());
    }

    @Test
    void altaRepetidaNaoLiberaVagaDeOutroPaciente() throws Exception {
        Long id = internacaoService.registrarEntrada(requisicao(paciente, outroQuarto)).id();
        internacaoService.registrarEntrada(requisicao(outroPaciente, outroQuarto));
        internacaoService.registrarAlta(id, alta);

        mvc.perform(post("/internacoes/{id}/alta", id).with(csrf()))
                .andExpect(status().isConflict());

        assertEquals(1, outroQuarto.getOcupacaoAtual());
    }

    @Test
    void altaAnteriorAEntradaNaoAlteraOcupacao() throws Exception {
        Long id = internacaoService.registrarEntrada(requisicao(paciente, quarto)).id();

        mvc.perform(post("/internacoes/{id}/alta", id).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"dataAlta\":\"2026-11-30\"}"))
                .andExpect(status().isConflict());

        assertEquals(1, quarto.getOcupacaoAtual());
    }

    @Test
    void filtrosPodemSerCombinadosSemAlterarIndicadoresGerais() throws Exception {
        internacaoService.registrarEntrada(requisicao(paciente, quarto));
        Quarto manutencao = new Quarto(301, 3, 3);
        manutencao.colocarEmManutencao();
        quartoRepository.save(manutencao);

        mvc.perform(get("/quartos").param("tipo", "APARTAMENTO")
                .param("andar", "2").param("status", "DISPONIVEL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].numero").value(201));
        mvc.perform(get("/quartos/disponiveis"))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/quartos/ocupacao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.disponiveis").value(1))
                .andExpect(jsonPath("$.ocupados").value(1))
                .andExpect(jsonPath("$.emManutencao").value(1));
    }

    @Test
    void quartoParcialmenteOcupadoContinuaDisponivelEAAltaAtualizaIndicadores() throws Exception {
        Long id = internacaoService.registrarEntrada(requisicao(paciente, outroQuarto)).id();

        mvc.perform(get("/quartos/ocupacao"))
                .andExpect(jsonPath("$.disponiveis").value(2))
                .andExpect(jsonPath("$.ocupados").value(0));
        internacaoService.registrarEntrada(requisicao(outroPaciente, outroQuarto));
        mvc.perform(get("/quartos/ocupacao"))
                .andExpect(jsonPath("$.disponiveis").value(1))
                .andExpect(jsonPath("$.ocupados").value(1));
        internacaoService.registrarAlta(id, alta);
        mvc.perform(get("/quartos/ocupacao"))
                .andExpect(jsonPath("$.disponiveis").value(2))
                .andExpect(jsonPath("$.ocupados").value(0));
    }

    @Test
    void indicadoresSemQuartosRetornamZero() throws Exception {
        quartoRepository.deleteAll();

        mvc.perform(get("/quartos/ocupacao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.disponiveis").value(0))
                .andExpect(jsonPath("$.ocupados").value(0))
                .andExpect(jsonPath("$.emManutencao").value(0));
    }

    @Test
    void paginaExibeContagensEFiltros() throws Exception {
        mvc.perform(get("/quartos/pagina"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("quartosDisponiveis")))
                .andExpect(content().string(containsString("filtroAndar")));
        mvc.perform(get("/quartos").param("status", "INVALIDO"))
                .andExpect(status().isBadRequest());
    }

    private InternacaoRequest requisicao(Paciente p, Quarto q) {
        return new InternacaoRequest(p.getId(), medico.getId(), q.getId(),
                entrada, entrada.plusDays(10), "Observações de teste");
    }

    private String corpo(Paciente p, Quarto q) {
        return """
                {"pacienteId":%d,"profissionalId":%d,"quartoId":%d,
                "dataEntrada":"2026-12-01","dataPrevistaAlta":"2026-12-11"}
                """.formatted(p.getId(), medico.getId(), q.getId());
    }
}
