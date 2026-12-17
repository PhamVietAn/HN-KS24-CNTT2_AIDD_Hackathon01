package com.pawcare;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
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

    @Test void reschedulesForFreeAndPersistsOrderedHistoryWithTwoChangeLimit() throws Exception {
        postJson("/api/stays/1/reschedule", Map.of("newDate", "2026-12-29"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.fee").value(0))
            .andExpect(jsonPath("$.stay.rescheduleCount").value(1))
            .andExpect(jsonPath("$.history[0].oldDate").value("2026-12-25"))
            .andExpect(jsonPath("$.history[0].daysBefore").value(5))
            .andExpect(jsonPath("$.history[0].performedOn").value("2026-12-20"));
        postJson("/api/stays/1/reschedule", Map.of("newDate", "2026-12-30"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.history", hasSize(2)));
        postJson("/api/stays/1/reschedule", Map.of("newDate", "2026-12-31"))
            .andExpect(status().isConflict());
        mvc.perform(get("/api/stays/1/history")).andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2))).andExpect(jsonPath("$[1].newDate").value("2026-12-30"));
        assertEquals(2, jdbc.queryForObject("SELECT reschedule_count FROM stays WHERE id=1", Integer.class));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM reschedule_logs WHERE stay_id=1", Integer.class));
    }

    @Test void chargesNoticeBasedOnTodayAndOldDate() throws Exception {
        postJson("/api/stays/2/reschedule", Map.of("newDate", "2026-12-29"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.fee").value(90000))
            .andExpect(jsonPath("$.stay.totalFee").value(90000));
        postJson("/api/stays/3/reschedule", Map.of("newDate", "2026-12-29"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.fee").value(150000))
            .andExpect(jsonPath("$.history[0].daysBefore").value(0));
    }

    @Test void accumulatesFeesWithoutChangingBasePrice() throws Exception {
        postJson("/api/stays/2/reschedule", Map.of("newDate", "2026-12-21"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.fee").value(90000));
        postJson("/api/stays/2/reschedule", Map.of("newDate", "2026-12-20"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.fee").value(90000))
            .andExpect(jsonPath("$.stay.totalFee").value(180000))
            .andExpect(jsonPath("$.stay.totalPrice").value(600000));
    }

    @Test void rejectsBadNewDatesWithoutChangingStayOrHistory() throws Exception {
        for (String date : new String[]{"2026-02-31", "2026-12-19", "2026-12-25", "2026-2-25", ""}) {
            postJson("/api/stays/1/reschedule", Map.of("newDate", date))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error", not(emptyOrNullString())));
        }
        postJson("/api/stays/1/reschedule", Map.of()).andExpect(status().isBadRequest());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM reschedule_logs", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT reschedule_count FROM stays WHERE id=1", Integer.class));
        assertEquals("2026-12-25", jdbc.queryForObject("SELECT check_in_date FROM stays WHERE id=1", String.class));
    }

    @Test void rejectsPastOldDateAndWrongStatusOrMissingStay() throws Exception {
        jdbc.update("UPDATE stays SET check_in_date='2026-12-19' WHERE id=1");
        for (int id : new int[]{1, 4, 5}) {
            postJson("/api/stays/" + id + "/reschedule", Map.of("newDate", "2026-12-29"))
                .andExpect(status().isConflict());
        }
        postJson("/api/stays/999/reschedule", Map.of("newDate", "2026-12-29"))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/stays/999/history")).andExpect(status().isNotFound());
    }

    @Test void rescheduleCapacityIsPerTypeAndFailureIsAtomic() throws Exception {
        postJson("/api/stays/1/reschedule", Map.of("newDate", "2026-12-26"))
            .andExpect(status().isConflict());
        assertEquals(0, jdbc.queryForObject("SELECT reschedule_count FROM stays WHERE id=1", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM reschedule_logs", Integer.class));
        postJson("/api/stays/3/reschedule", Map.of("newDate", "2026-12-26"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.fee").value(150000));
    }

    @Test void concurrentCreatesCannotOverbookAnInitiallyEmptyDate() throws Exception {
        var pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<Integer>> jobs = new ArrayList<>();
            for (int i = 0; i < 8; i++) jobs.add(() -> postJson("/api/stays", booking("SMALL", "2027-01-05", 1))
                .andReturn().getResponse().getStatus());
            var results = pool.invokeAll(jobs);
            List<Integer> statuses = new ArrayList<>();
            for (var result : results) statuses.add(result.get());
            assertEquals(4L, statuses.stream().filter(code -> code == 201).count(), statuses.toString());
            assertEquals(4L, statuses.stream().filter(code -> code == 409).count(), statuses.toString());
            assertEquals(4, jdbc.queryForObject("SELECT COUNT(*) FROM stays WHERE check_in_date='2027-01-05'", Integer.class));
        } finally { pool.shutdownNow(); }
    }

    @Test void concurrentReschedulesCannotExceedTwoChanges() throws Exception {
        var pool = Executors.newFixedThreadPool(3);
        try {
            List<Callable<Integer>> jobs = new ArrayList<>();
            for (String date : List.of("2026-12-29", "2026-12-30", "2026-12-31")) {
                jobs.add(() -> postJson("/api/stays/1/reschedule", Map.of("newDate", date))
                    .andReturn().getResponse().getStatus());
            }
            List<Integer> statuses = new ArrayList<>();
            for (var result : pool.invokeAll(jobs)) statuses.add(result.get());
            assertEquals(2L, statuses.stream().filter(code -> code == 200).count(), statuses.toString());
            assertEquals(1L, statuses.stream().filter(code -> code == 409).count(), statuses.toString());
            assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM reschedule_logs WHERE stay_id=1", Integer.class));
        } finally { pool.shutdownNow(); }
    }

    @Test void completesWithDiscountAndRescheduleFeesPersisted() throws Exception {
        postJson("/api/stays/2/reschedule", Map.of("newDate", "2026-12-29")).andExpect(status().isOk());
        postJson("/api/stays/2/complete", Map.of("loyaltyCode", "PAW10"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"))
            .andExpect(jsonPath("$.discount").value(60000)).andExpect(jsonPath("$.totalFee").value(90000))
            .andExpect(jsonPath("$.finalAmount").value(630000));
        assertEquals(630000, jdbc.queryForObject("SELECT final_amount FROM stays WHERE id=2", Integer.class));
        mvc.perform(post("/api/stays/2/cancel")).andExpect(status().isConflict());
        postJson("/api/stays/2/reschedule", Map.of("newDate", "2026-12-30")).andExpect(status().isConflict());
        postJson("/api/stays/2/complete", Map.of()).andExpect(status().isConflict());
    }

    @Test void capsLoyaltyDiscountAtOneHundredThousand() throws Exception {
        String created = postJson("/api/stays", booking("LARGE", "2026-12-29", 30))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = json.readTree(created).get("id").asLong();
        postJson("/api/stays/" + id + "/complete", Map.of("loyaltyCode", "PAW10"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.discount").value(100000))
            .andExpect(jsonPath("$.finalAmount").value(7400000));
    }

    @Test void completesWithoutCodeAndRejectsInvalidCodesAtomically() throws Exception {
        postJson("/api/stays/1/complete", Map.of("loyaltyCode", "INVALID")).andExpect(status().isBadRequest());
        postJson("/api/stays/6/complete", Map.of("loyaltyCode", "PAW10")).andExpect(status().isBadRequest());
        assertEquals("BOOKED", jdbc.queryForObject("SELECT status FROM stays WHERE id=6", String.class));
        assertNull(jdbc.queryForObject("SELECT final_amount FROM stays WHERE id=6", Integer.class));
        mvc.perform(post("/api/stays/1/complete")).andExpect(status().isOk())
            .andExpect(jsonPath("$.discount").value(0)).andExpect(jsonPath("$.finalAmount").value(400000));
        postJson("/api/stays/6/complete", Map.of("loyaltyCode", "  ")).andExpect(status().isOk())
            .andExpect(jsonPath("$.finalAmount").value(200000));
    }

    @Test void rejectsCompletionForMissingAndTerminalStays() throws Exception {
        for (int id : new int[]{4, 5}) postJson("/api/stays/" + id + "/complete", Map.of())
            .andExpect(status().isConflict());
        postJson("/api/stays/999/complete", Map.of()).andExpect(status().isNotFound());
    }

    @Test void reportsSeparateCapacityAndRevenueAfterCompletion() throws Exception {
        mvc.perform(get("/api/reports/daily").param("date", "2026-12-26"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.capacity.SMALL.used").value(4))
            .andExpect(jsonPath("$.capacity.SMALL.available").value(0))
            .andExpect(jsonPath("$.capacity.LARGE.used").value(0))
            .andExpect(jsonPath("$.capacity.LARGE.available").value(4));
        postJson("/api/stays/2/reschedule", Map.of("newDate", "2026-12-29")).andExpect(status().isOk());
        postJson("/api/stays/2/complete", Map.of("loyaltyCode", "PAW10")).andExpect(status().isOk());
        mvc.perform(get("/api/reports/daily").param("date", "2026-12-29"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.completedCount").value(1))
            .andExpect(jsonPath("$.baseRevenue").value(600000)).andExpect(jsonPath("$.totalFees").value(90000))
            .andExpect(jsonPath("$.totalDiscount").value(60000)).andExpect(jsonPath("$.netRevenue").value(630000))
            .andExpect(jsonPath("$.capacity.SMALL.used").value(0));
    }

    @Test void reportsExistingCompletedSeedAndEmptyDay() throws Exception {
        mvc.perform(get("/api/reports/daily").param("date", "2026-12-15"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.completedCount").value(1))
            .andExpect(jsonPath("$.netRevenue").value(500000));
        mvc.perform(get("/api/reports/daily").param("date", "2027-02-01"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.completedCount").value(0))
            .andExpect(jsonPath("$.netRevenue").value(0));
    }

    @Test void rejectsMissingMalformedAndImpossibleReportDate() throws Exception {
        mvc.perform(get("/api/reports/daily")).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error", not(emptyOrNullString())));
        for (String date : new String[]{"", "2026-02-31", "2026-2-20", "invalid"}) {
            mvc.perform(get("/api/reports/daily").param("date", date)).andExpect(status().isBadRequest());
        }
    }

    @Test void rejectsWhitespaceOnlyStatusRatherThanTreatingItAsOmitted() throws Exception {
        mvc.perform(get("/api/stays").param("status", "   ")).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error", not(emptyOrNullString())));
        mvc.perform(get("/api/stays").param("status", "")).andExpect(status().isOk());
    }

    @Test void preservesRoutingAndProtocolErrorsAsJsonClientErrors() throws Exception {
        mvc.perform(get("/api/not-a-route")).andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error", not(emptyOrNullString())));
        mvc.perform(get("/api/stays/1/cancel")).andExpect(status().isMethodNotAllowed())
            .andExpect(jsonPath("$.error", not(emptyOrNullString())));
        mvc.perform(post("/api/stays").contentType(MediaType.TEXT_PLAIN).content("invalid"))
            .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.error", not(emptyOrNullString())));
    }
}
