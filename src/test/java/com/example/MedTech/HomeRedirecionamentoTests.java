package com.example.MedTech;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** A página de boas-vindas é só para visitantes; usuários logados vão para o perfil. */
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:home_redirect;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.show-sql=false",
    "logging.level.org.springframework.security=WARN"
})
class HomeRedirecionamentoTests {

    @Autowired private WebApplicationContext contexto;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    @Test
    void visitanteVeAPaginaDeBoasVindas() throws Exception {
        mvc.perform(get("/home")).andExpect(status().isOk()).andExpect(view().name("home"));
    }

    @Test
    @WithMockUser(roles = "PACIENTE")
    void pacienteLogadoVaiParaOPerfil() throws Exception {
        mvc.perform(get("/home")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/perfil/paciente"));
    }

    @Test
    @WithMockUser(roles = "DOUTOR")
    void doutorLogadoVaiParaOPerfil() throws Exception {
        mvc.perform(get("/home")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/perfil/doutor"));
    }
}
