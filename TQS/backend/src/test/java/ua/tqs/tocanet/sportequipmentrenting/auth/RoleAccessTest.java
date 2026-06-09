package ua.tqs.tocanet.sportequipmentrenting.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc // filtros ON 
class RoleAccessTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void ownerEndpoint_whenNotLoggedIn_returns401or403DependingOnConfig() throws Exception {
        mockMvc.perform(get("/owner/bookings")
                        .param("userId", "1"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void ownerEndpoint_ownerAllowed_renterForbidden_adminAllowed() throws Exception {

        mockMvc.perform(get("/owner/bookings")
                        .param("ownerId", "1")
                        .with(user("owner")
                            .authorities(new SimpleGrantedAuthority("OWNER"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/owner/bookings")
                        .param("ownerId", "1")
                        .with(user("renter")
                            .authorities(new SimpleGrantedAuthority("RENTER"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/owner/bookings")
                        .param("ownerId", "1")
                        .with(user("admin")
                            .authorities(new SimpleGrantedAuthority("ADMIN"))))
                .andExpect(status().isOk());
    }


    @Test
    void renterEndpoint_authenticatedUsersAllowed() throws Exception {
        mockMvc.perform(get("/bookings/user")
                        .param("userId", "1")
                        .with(user("renter").authorities(new SimpleGrantedAuthority("RENTER"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/bookings/user")
                        .param("userId", "1")
                        .with(user("owner").authorities(new SimpleGrantedAuthority("OWNER"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/bookings/user")
                        .param("userId", "1")
                        .with(user("admin").authorities(new SimpleGrantedAuthority("ADMIN"))))
                .andExpect(status().isOk());
    }
}
