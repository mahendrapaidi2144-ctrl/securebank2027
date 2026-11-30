package com.securebank.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.seed-demo-data=false")
@AutoConfigureMockMvc
class AccountApiControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void openAccountReturns201() throws Exception {
        String body = """
                {"holderName":"Api User","email":"api@example.com","accountType":"SAVINGS","initialDeposit":1500.00}
                """;

        mvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountNumber").exists())
                .andExpect(jsonPath("$.balance").value(1500.00));
    }

    @Test
    void invalidRequestReturns400() throws Exception {
        String body = """
                {"holderName":"","email":"not-an-email","accountType":"SAVINGS"}
                """;

        mvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownAccountReturns404() throws Exception {
        mvc.perform(get("/api/accounts/SB0000000000"))
                .andExpect(status().isNotFound());
    }

    @Test
    void healthEndpointIsUp() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void homePageRenders() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk());
    }
}
