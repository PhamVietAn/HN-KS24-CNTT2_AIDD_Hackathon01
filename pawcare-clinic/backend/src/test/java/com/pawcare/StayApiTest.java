package com.pawcare;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Sql("/schema-test.sql")
class StayApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;

    Map<String, Object> booking(String type, String date, Object nights) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("petName", "  Mochi  ");
        body.put("ownerName", "  Test Owner  ");
        body.put("kennelType", type);
        body.put("checkInDate", date);
        body.put("nights", nights);
        return body;
    }

    ResultActions postJson(String path, Object body) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    @Test void listsNineSeedsInAscendingOrder() throws Exception {
        mvc.perform(get("/api/stays")).andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(9))).andExpect(jsonPath("$[0].id").value(1))
            .andExpect(jsonPath("$[8].id").value(9));
    }

    @Test void filtersTrimmedCaseInsensitiveSubstringAndStatus() throws Exception {
        mvc.perform(get("/api/stays").param("petName", " mIL ").param("status", "BOOKED"))
            .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].petName").value("Milo"));
        mvc.perform(get("/api/stays").param("status", "INVALID"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error", not(emptyOrNullString())));
    }

    @Test void createsTrimmedBookingWithServerCalculatedPrice() throws Exception {
        Map<String, Object> body = booking("LARGE", "2026-12-20", 3);
        body.put("totalPrice", 1);
        body.put("status", "COMPLETED");
        postJson("/api/stays", body).andExpect(status().isCreated())
            .andExpect(jsonPath("$.petName").value("Mochi"))
            .andExpect(jsonPath("$.ownerName").value("Test Owner"))
            .andExpect(jsonPath("$.totalPrice").value(750000))
            .andExpect(jsonPath("$.status").value("BOOKED"));
        assertEquals(10, jdbc.queryForObject("SELECT COUNT(*) FROM stays", Integer.class));
    }

    @Test void rejectsImpossiblePastAndMalformedDates() throws Exception {
        for (String date : new String[]{"2026-02-31", "2026-12-19", "2026-2-20", "not-date", "2026-12-20T00:00:00"}) {
            postJson("/api/stays", booking("SMALL", date, 2))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error", not(emptyOrNullString())));
        }
    }

    @Test void rejectsInvalidNamesTypeAndNonIntegerNights() throws Exception {
        for (Object nights : new Object[]{0, 31, 1.5, "abc"}) {
            postJson("/api/stays", booking("SMALL", "2026-12-24", nights)).andExpect(status().isBadRequest());
        }
        Map<String, Object> blank = booking("SMALL", "2026-12-24", 1);
        blank.put("petName", "   ");
        postJson("/api/stays", blank).andExpect(status().isBadRequest());
        postJson("/api/stays", booking("MEDIUM", "2026-12-24", 1)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/stays").contentType(MediaType.APPLICATION_JSON).content("{"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error", not(emptyOrNullString())));
    }

    @Test void enforcesCapacitySeparatelyForEachType() throws Exception {
        postJson("/api/stays", booking("SMALL", "2026-12-26", 1)).andExpect(status().isConflict());
        postJson("/api/stays", booking("LARGE", "2026-12-26", 1)).andExpect(status().isCreated());
    }

    @Test void cancelsWithoutDeletingAndRejectsTerminalStates() throws Exception {
        mvc.perform(post("/api/stays/1/cancel")).andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));
        assertEquals(9, jdbc.queryForObject("SELECT COUNT(*) FROM stays", Integer.class));
        for (int id : new int[]{1, 4, 5}) {
            mvc.perform(post("/api/stays/" + id + "/cancel")).andExpect(status().isConflict());
        }
        mvc.perform(post("/api/stays/999/cancel")).andExpect(status().isNotFound());
    }
}
