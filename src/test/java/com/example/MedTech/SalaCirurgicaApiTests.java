package com.example.MedTech;

import java.time.LocalDate;
import java.time.LocalDateTime;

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

import com.example.MedTech.enums.TipoQuarto;
import com.example.MedTech.model.Cirurgiao;
import com.example.MedTech.model.Paciente;
import com.example.MedTech.model.Quarto;
import com.example.MedTech.model.SalaCirurgica;
import com.example.MedTech.repository.PacienteRepository;
import com.example.MedTech.repository.ProfissionalRepository;
import com.example.MedTech.repository.QuartoRepository;
import com.example.MedTech.repository.SalaCirurgicaRepository;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Edição, desativação e reativação de salas cirúrgicas. */
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:salas_cirurgicas;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.show-sql=false",
    "logging.level.org.springframework.security=WARN"
})
@Transactional
@WithMockUser(roles = "DOUTOR")
class SalaCirurgicaApiTests {

    @Autowired private WebApplicationContext contexto;
    @Autowired private SalaCirurgicaRepository salaRepository;
    @Autowired private PacienteRepository pacienteRepository;
    @Autowired private ProfissionalRepository profissionalRepository;
    @Autowired private QuartoRepository quartoRepository;

    private MockMvc mvc;
    private SalaCirurgica sala;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        sala = salaRepository.save(new SalaCirurgica("Sala A"));
    }

    @Test
    void renomeiaSala() throws Exception {
        mvc.perform(put("/salas-cirurgicas/{id}", sala.getId()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"  Sala Principal \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Sala Principal"));
    }

    @Test
    void renomearParaNomeDeOutraSalaRetornaConflito() throws Exception {
        salaRepository.save(new SalaCirurgica("Sala B"));
        mvc.perform(put("/salas-cirurgicas/{id}", sala.getId()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"sala b\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void manterOProprioNomeNaoEhConflito() throws Exception {
        mvc.perform(put("/salas-cirurgicas/{id}", sala.getId()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Sala A\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void salaInexistenteRetorna404() throws Exception {
        mvc.perform(put("/salas-cirurgicas/{id}", 999999L).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"X\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/salas-cirurgicas/{id}/desativar", 999999L).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void desativaEReativaSala() throws Exception {
        mvc.perform(post("/salas-cirurgicas/{id}/desativar", sala.getId()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativa").value(false));

        mvc.perform(get("/salas-cirurgicas")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/salas-cirurgicas").param("todas", "true"))
                .andExpect(jsonPath("$.length()").value(1));

        mvc.perform(post("/salas-cirurgicas/{id}/desativar", sala.getId()).with(csrf()))
                .andExpect(status().isConflict());

        mvc.perform(post("/salas-cirurgicas/{id}/ativar", sala.getId()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativa").value(true));
        mvc.perform(get("/salas-cirurgicas")).andExpect(jsonPath("$.length()").value(1));

        mvc.perform(post("/salas-cirurgicas/{id}/ativar", sala.getId()).with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    void salaInativaNaoRecebeCirurgia() throws Exception {
        long internacao = registrarInternacao();
        Cirurgiao cirurgiao = cirurgiao();
        mvc.perform(post("/salas-cirurgicas/{id}/desativar", sala.getId()).with(csrf()))
                .andExpect(status().isOk());

        mvc.perform(post("/procedimentos").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(corpoCirurgia(internacao, cirurgiao.getId(), LocalDateTime.now().plusDays(10))))
                .andExpect(status().isConflict());
    }

    @Test
    void salaComCirurgiaAgendadaNaoPodeSerDesativada() throws Exception {
        long internacao = registrarInternacao();
        Cirurgiao cirurgiao = cirurgiao();
        mvc.perform(post("/procedimentos").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(corpoCirurgia(internacao, cirurgiao.getId(), LocalDateTime.now().plusDays(10))))
                .andExpect(status().isCreated());

        mvc.perform(post("/salas-cirurgicas/{id}/desativar", sala.getId()).with(csrf()))
                .andExpect(status().isConflict());
        mvc.perform(get("/salas-cirurgicas")).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void semCsrfAsAcoesSaoBarradas() throws Exception {
        mvc.perform(put("/salas-cirurgicas/{id}", sala.getId())
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"X\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/salas-cirurgicas/{id}/desativar", sala.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PACIENTE")
    void pacienteNaoAlteraSalas() throws Exception {
        mvc.perform(put("/salas-cirurgicas/{id}", sala.getId()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"X\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/salas-cirurgicas/{id}/desativar", sala.getId()).with(csrf()))
                .andExpect(status().isForbidden());
    }

    private Cirurgiao cirurgiao() {
        return profissionalRepository.save(new Cirurgiao("Cirurgião", "44444444444",
                "cirurgiao@teste.com", "31999990004", "CRM222"));
    }

    private long registrarInternacao() throws Exception {
        Paciente paciente = pacienteRepository.save(new Paciente("Paciente", "11111111111",
                LocalDate.of(1990, 1, 1), "31999990001", "Rua A", "paciente@teste.com"));
        Quarto quarto = quartoRepository.save(new Quarto(101, 1, TipoQuarto.UTI, 1));
        var medico = profissionalRepository.save(new com.example.MedTech.model.MedicoClinicoGeral(
                "Médico", "33333333333", "medico@teste.com", "31999990003", "CRM111"));
        String corpo = "{\"pacienteId\":" + paciente.getId() + ",\"profissionalId\":" + medico.getId()
                + ",\"quartoId\":" + quarto.getId() + ",\"dataPrevistaAlta\":\""
                + LocalDate.now().plusDays(30) + "\"}";
        String json = mvc.perform(post("/internacoes").with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return Long.parseLong(json.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    private String corpoCirurgia(long internacaoId, Long cirurgiaoId, LocalDateTime quando) {
        return "{\"internacaoId\":" + internacaoId + ",\"salaCirurgicaId\":" + sala.getId()
                + ",\"cirurgiaoId\":" + cirurgiaoId + ",\"descricao\":\"Procedimento\""
                + ",\"dataHora\":\"" + quando + "\"}";
    }
}
