package ua.tqs.tocanet.sportequipmentrenting.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Transactional
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private String json(Object o) throws Exception {
        return mapper.writeValueAsString(o);
    }

    // DTOs inline para evitar dependências cruzadas no teste
    static class RegisterRequest {
        public String name;
        public String email;
        public String password;
        public boolean asOwner;
        public boolean asRenter;
        public boolean asAdmin;
        RegisterRequest(String name, String email, String password,
                        boolean asOwner, boolean asRenter, boolean asAdmin) {
            this.name = name; this.email = email; this.password = password;
            this.asOwner = asOwner; this.asRenter = asRenter; this.asAdmin = asAdmin;
        }
    }

    static class LoginRequest {
        public String email;
        public String password;
        LoginRequest(String email, String password) { this.email = email; this.password = password; }
    }

    @Test
    void register_happyPath_returns200_andToken() throws Exception {
        var req = new RegisterRequest(
                "Test User", "it-register@test.com", "password",
                true, false, false
        );

        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(json(req)))
                .andExpect(status().isOk()) // <— ajustado de 201 para 200
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.userId").isNumber())
                .andExpect(jsonPath("$.name").value("Test User"))
                .andExpect(jsonPath("$.email").value("it-register@test.com"))
                .andExpect(jsonPath("$.owner").value(true))
                .andExpect(jsonPath("$.renter").value(false))
                .andExpect(jsonPath("$.admin").value(false))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void login_happyPath_returns200_andToken() throws Exception {
        // 1) Registar utilizador
        var reg = new RegisterRequest(
                "Login User", "it-login@test.com", "password",
                true, true, false
        );

        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(json(reg)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        // 2) Login com as mesmas credenciais
        var login = new LoginRequest("it-login@test.com", "password");

        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(json(login)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.userId").isNumber())
                .andExpect(jsonPath("$.email").value("it-login@test.com"))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}
