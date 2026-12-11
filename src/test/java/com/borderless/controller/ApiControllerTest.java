package com.borderless.controller;

import com.borderless.support.UnrestrictedHttpTestConfig;
import org.springframework.context.annotation.Import;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.borderless.persistence.CandidateProfileRepository;
import com.borderless.persistence.JobPostingRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sends real HTTP requests (through MockMvc) to the controllers and checks the JSON.
 * Each test is rolled back, so the seed data stays the same for other tests.
 */
@Import(UnrestrictedHttpTestConfig.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CandidateProfileRepository candidates;

    @Autowired
    private JobPostingRepository jobs;

    // ---------- candidates ----------

    @Test
    void listsCandidates() throws Exception {
        mvc.perform(get("/api/candidates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].fullName").value("Lucia Martin"))
                .andExpect(jsonPath("$[0].skills[0]").value("Git"));
    }

    @Test
    void getsOneCandidate() throws Exception {
        mvc.perform(get("/api/candidates/{id}", candidateId("Emma Clarke")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.citizenship").value("GB"))
                .andExpect(jsonPath("$.workRights[0]").value("GB"));
    }

    @Test
    void unknownCandidateGives404() throws Exception {
        mvc.perform(get("/api/candidates/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Candidate with id 999 was not found"))
                .andExpect(jsonPath("$.path").value("/api/candidates/999"));
    }

    @Test
    void createsCandidate() throws Exception {
        String body = """
                {"fullName": "Ana Silva", "citizenship": "pt",
                 "workRights": ["PT"], "skills": ["Java", "SQL"]}
                """;
        mvc.perform(post("/api/candidates").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/candidates/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.citizenship").value("PT"))
                .andExpect(jsonPath("$.visaPathways", hasSize(0)));
    }

    @Test
    void invalidCandidateGives400WithFieldErrors() throws Exception {
        String body = """
                {"fullName": " ", "citizenship": "Spain", "workRights": ["ES", "Germany"]}
                """;
        mvc.perform(post("/api/candidates").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.details", hasItem("fullName: must not be blank")))
                .andExpect(jsonPath("$.details", hasItem(
                        "citizenship: must be a two-letter country code, for example ES")))
                .andExpect(jsonPath("$.details", hasItem(startsWithWorkRights())));
    }

    @Test
    void duplicateCandidateNameGives409() throws Exception {
        String body = """
                {"fullName": "Lucia Martin", "citizenship": "ES"}
                """;
        mvc.perform(post("/api/candidates").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Candidate with full name 'Lucia Martin' already exists"));
    }

    @Test
    void assessesCandidateAgainstAllJobs() throws Exception {
        mvc.perform(get("/api/candidates/{id}/assessments", candidateId("Lucia Martin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].jobTitle").value("Junior Java Developer"))
                .andExpect(jsonPath("$[0].status").value("ELIGIBLE"))
                .andExpect(jsonPath("$[1].status").value("INELIGIBLE"))
                .andExpect(jsonPath("$[2].status").value("INELIGIBLE"));
    }

    // ---------- jobs ----------

    @Test
    void listsAndFiltersJobs() throws Exception {
        mvc.perform(get("/api/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(get("/api/jobs").param("country", "es"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Junior Java Developer"))
                .andExpect(jsonPath("$[0].sponsors").value(true));
    }

    @Test
    void createsJob() throws Exception {
        String body = """
                {"title": "Java Intern", "employer": "Lisbon Labs", "country": "PT",
                 "sponsors": false, "requiredSkills": ["Java"]}
                """;
        mvc.perform(post("/api/jobs").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Java Intern"))
                .andExpect(jsonPath("$.requiredSkills[0]").value("Java"));
    }

    @Test
    void jobWithoutSponsorsFieldGives400() throws Exception {
        String body = """
                {"title": "Java Intern", "employer": "Lisbon Labs", "country": "PT"}
                """;
        mvc.perform(post("/api/jobs").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasItem("sponsors: must not be null")));
    }

    @Test
    void nonNumericIdGives400() throws Exception {
        mvc.perform(get("/api/jobs/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Parameter 'id' has an invalid value: abc"));
    }

    // ---------- assessments ----------

    @Test
    void assessmentReturnsStatusAndReasons() throws Exception {
        String body = """
                {"candidateId": %d, "jobId": %d}
                """.formatted(candidateId("Diego Ramirez"), jobId("Junior Java Developer"));
        mvc.perform(post("/api/assessments").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidateName").value("Diego Ramirez"))
                .andExpect(jsonPath("$.jobTitle").value("Junior Java Developer"))
                .andExpect(jsonPath("$.country").value("ES"))
                .andExpect(jsonPath("$.status").value("CONDITIONAL"))
                .andExpect(jsonPath("$.reasons", hasSize(3)))
                .andExpect(jsonPath("$.reasons[0]", containsString("Visa approval is required")));
    }

    @Test
    void assessmentWithUnknownJobGives404() throws Exception {
        String body = """
                {"candidateId": %d, "jobId": 999}
                """.formatted(candidateId("Lucia Martin"));
        mvc.perform(post("/api/assessments").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Job with id 999 was not found"));
    }

    @Test
    void assessmentWithMissingIdsGives400() throws Exception {
        mvc.perform(post("/api/assessments").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasSize(2)));
    }

    @Test
    void brokenJsonGives400() throws Exception {
        mvc.perform(post("/api/assessments").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is missing or is not valid JSON"));
    }

    // ---------- Spring errors keep their own status ----------

    @Test
    void wrongMethodGives405AndWrongContentTypeGives415() throws Exception {
        mvc.perform(delete("/api/jobs"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
        mvc.perform(post("/api/assessments").contentType(MediaType.TEXT_PLAIN).content("hi"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void unknownUrlGives404() throws Exception {
        mvc.perform(get("/api/nothing-here"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private static org.hamcrest.Matcher<String> startsWithWorkRights() {
        return org.hamcrest.Matchers.allOf(
                containsString("workRights"),
                endsWith("must be a two-letter country code, for example ES"));
    }

    private Long candidateId(String name) {
        return candidates.findByFullName(name).orElseThrow().getId();
    }

    private Long jobId(String title) {
        return jobs.findByTitle(title).orElseThrow().getId();
    }
}
