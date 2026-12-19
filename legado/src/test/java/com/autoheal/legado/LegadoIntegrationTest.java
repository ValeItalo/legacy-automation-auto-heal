package com.autoheal.legado;

import com.autoheal.legado.repository.EquipamentoRepository;
import com.autoheal.legado.service.LayoutStateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LegadoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EquipamentoRepository repository;

    @Autowired
    private LayoutStateService layoutStateService;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        layoutStateService.restaurar();
    }

    private MockHttpSession loginAsAdmin() throws Exception {
        MvcResult result = mockMvc.perform(post("/login")
                        .param("username", "admin")
                        .param("password", "admin123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipamentos"))
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void shouldRedirectUnauthenticatedUserToLogin() throws Exception {
        mockMvc.perform(get("/equipamentos"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void shouldRenderNormalAndBrokenFormLayouts() throws Exception {
        MockHttpSession session = loginAsAdmin();

        mockMvc.perform(get("/equipamentos/novo").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"hostname\"")))
                .andExpect(content().string(containsString("id=\"ip\"")))
                .andExpect(content().string(containsString("id=\"btn-salvar\"")));

        mockMvc.perform(post("/admin/quebrar").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.broken").value(true));

        mockMvc.perform(get("/equipamentos/novo").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"campo_host_02\"")))
                .andExpect(content().string(containsString("id=\"btn-gravar\"")))
                .andExpect(content().string(containsString("Gravar equipamento")));

        mockMvc.perform(post("/admin/restaurar").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.broken").value(false));
    }

    @Test
    void shouldRenderGecadCorporateBrandingWithoutDemoLabels() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("GECAD v1.4")))
                .andExpect(content().string(containsString("Painel de Administração")))
                .andExpect(content().string(containsString("Gerencie a estrutura do formulário de cadastro de equipamentos.")))
                .andExpect(content().string(not(containsString("(Demo)"))));

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("GECAD v1.4")))
                .andExpect(content().string(not(containsString("SIGER"))));
    }

    @Test
    void shouldRegisterEquipmentInNormalAndBrokenModesAndPaginate() throws Exception {
        MockHttpSession session = loginAsAdmin();

        // Register 11 items in normal mode to test 10-per-page pagination
        for (int i = 1; i <= 11; i++) {
            mockMvc.perform(post("/equipamentos").session(session)
                            .param("hostname", "sw-edge-" + i)
                            .param("ip", "192.168.1." + i)
                            .param("modelo", "Juniper EX4300")
                            .param("localizacao", "Rack-" + i)
                            .param("status", "ATIVO"))
                    .andExpect(status().is3xxRedirection());
        }

        // Duplicate hostname shows error
        mockMvc.perform(post("/equipamentos").session(session)
                        .param("hostname", "sw-edge-1")
                        .param("ip", "192.168.1.99")
                        .param("modelo", "Juniper EX4300")
                        .param("localizacao", "Rack-99")
                        .param("status", "ATIVO"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("hostname")));

        // Broken mode submission also saves properly
        layoutStateService.quebrar();
        mockMvc.perform(post("/equipamentos").session(session)
                        .param("campo_host_02", "rt-broken-01")
                        .param("campo_ip_rede", "10.10.10.1")
                        .param("campo_modelo_eq", "MikroTik CCR")
                        .param("campo_local_eq", "POP-RJ")
                        .param("campo_status_eq", "MANUTENCAO"))
                .andExpect(status().is3xxRedirection());

        // Page 0 has newest items and next page link; Page 1 has remaining items
        mockMvc.perform(get("/equipamentos").param("page", "0").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("rt-broken-01")))
                .andExpect(content().string(containsString("id=\"btn-proxima-pagina\"")));

        mockMvc.perform(get("/equipamentos").param("page", "1").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("sw-edge-1")));
    }
}
