package dev.decoder.rejectr;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ShredFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    private final List<UUID> created = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        created.forEach(id -> jdbc.update("DELETE FROM shreds WHERE id = ?", id));
        created.clear();
    }

    @Test
    void validShredReturns201AndSavesOneRowWithoutText() throws Exception {
        long before = countShreds();

        MvcResult result = mockMvc.perform(post("/shreds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"stage":"APPLIED_NEVER_HEARD_BACK","outcome":"GHOSTED","text":"my secret story"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.stage").value("APPLIED_NEVER_HEARD_BACK"))
                .andExpect(jsonPath("$.outcome").value("GHOSTED"))
                .andExpect(jsonPath("$.text").doesNotExist())
                .andReturn();

        assertEquals(before + 1, countShreds());

        String location = result.getResponse().getHeader("Location");
        UUID id = UUID.fromString(location.substring("/shreds/".length()));
        created.add(id);

        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM shreds WHERE id = ?", Integer.class, id));
        assertEquals(0, jdbc.queryForObject("""
                SELECT COUNT(*) FROM information_schema.columns
                WHERE table_name = 'shreds'
                  AND column_name IN ('text', 'message', 'body', 'story')
                """, Integer.class));
    }

    @Test
    void unknownOutcomeReturns400WithStandardErrorBody() throws Exception {
        long before = countShreds();

        mockMvc.perform(post("/shreds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"stage":"APPLIED_NEVER_HEARD_BACK","outcome":"NOT_AN_OUTCOME"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Malformed request body"))
                .andExpect(jsonPath("$.errors").isMap())
                .andExpect(jsonPath("$.errors").isEmpty());

        assertEquals(before, countShreds());
    }

    @Test
    void databaseRejectsOutcomeOutsideEnum() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                INSERT INTO shreds (stage, outcome)
                VALUES ('APPLIED_NEVER_HEARD_BACK', 'NOT_AN_OUTCOME')
                """));
    }

    private long countShreds() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM shreds", Long.class);
    }
}
