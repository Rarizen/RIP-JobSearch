package ru.bmstu.jobs;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CatalogTest {
    @Autowired MockMvc api;
    @Autowired ObjectMapper json;

    static final String COMPANY = """
        {"name":"Orbit","description":"Software","website":"https://example.org"}
        """;

    String vacancy(long company, String state) {
        return """
            {"title":"Java Developer","description":"Backend","requirements":"Spring",
             "companyId":%d,"salary":120000,"status":"%s"}
            """.formatted(company, state);
    }

    long create(String path, String body) throws Exception {
        byte[] response = api.perform(post("/api/" + path).contentType("application/json").content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsByteArray();
        return json.readTree(response).required("id").asLong();
    }

    @Test void catalog() throws Exception {
        long company = create("companies", COMPANY);
        long id = create("vacancies", vacancy(company, "ACTIVE"));
        api.perform(get("/api/vacancies/" + id)).andExpect(status().isOk());
        var result = api.perform(get("/api/vacancies?q=jAvA&status=ACTIVE"))
                .andExpect(status().isOk()).andReturn().getResponse();
        assertTrue(json.readTree(result.getContentAsByteArray()).size() > 0);
        api.perform(delete("/api/companies/" + company)).andExpect(status().isConflict());
    }

    @Test void removeEmptyCompany() throws Exception {
        long id = create("companies", COMPANY);
        api.perform(delete("/api/companies/" + id)).andExpect(status().isNoContent());
        api.perform(post("/api/vacancies").contentType("application/json").content(vacancy(id,"ACTIVE")))
                .andExpect(status().isNotFound());
    }

    @Test void validation() throws Exception {
        api.perform(post("/api/companies").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        api.perform(get("/api/vacancies/99999")).andExpect(status().isNotFound());
    }
}
