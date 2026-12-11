package com.borderless.integration;

import com.borderless.support.UnrestrictedHttpTestConfig;
import org.springframework.context.annotation.Import;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.borderless.persistence.CandidateProfile;
import com.borderless.persistence.CandidateProfileRepository;
import com.borderless.persistence.JobPostingRepository;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integration tests for the awkward cases: addresses typed by hand, requests no browser
 * form would send, and input at the limits of what the forms accept. The pages must answer
 * each one with a clear HTML page and the right status, and must never save bad data.
 * Each test is rolled back, so the seed data stays the same for the other tests.
 */
@Import(UnrestrictedHttpTestConfig.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WebEdgeCaseTest {

    private static final String HTML = "text/html;charset=UTF-8";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CandidateProfileRepository candidates;

    @Autowired
    private JobPostingRepository jobs;

    // ---------- addresses typed by hand ----------

    @ParameterizedTest
    @ValueSource(strings = {"/candidates/0", "/candidates/-1", "/jobs/0", "/jobs/-7"})
    void idThatNoRecordHasGivesTheHtml404Page(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(HTML))
                .andExpect(view().name("error"))
                .andExpect(content().string(containsString("We could not find that record")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/candidates/99999999999999999999", "/candidates/1.5", "/jobs/one", "/jobs/1e3"})
    void idThatIsNotAWholeNumberGivesTheHtml400Page(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(HTML))
                .andExpect(view().name("error"))
                .andExpect(content().string(containsString("That address is not valid")));
    }

    @Test
    void checkPageWithEmptyChoicesShowsOnlyTheForm_asWhenTheFormIsSentUntouched() throws Exception {
        mvc.perform(get("/assessment").param("candidateId", "").param("jobId", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("assessment"))
                .andExpect(model().attributeDoesNotExist("result"));
    }

    @Test
    void checkPageWithAnUnknownJobGivesTheHtml404Page() throws Exception {
        mvc.perform(get("/assessment").param("candidateId", "1").param("jobId", "999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(HTML))
                .andExpect(content().string(containsString("Job with id 999 was not found.")));
    }

    @Test
    void checkPageWithAnIdTooLargeToBeANumberGivesTheHtml400Page() throws Exception {
        mvc.perform(get("/assessment").param("candidateId", "99999999999999999999").param("jobId", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(HTML))
                .andExpect(view().name("error"));
    }

    // ---------- requests no page link or form would send ----------

    @Test
    void wrongHttpMethodOnAPageGivesTheHtml405Page() throws Exception {
        mvc.perform(delete("/candidates/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(content().contentType(HTML))
                .andExpect(view().name("error"))
                .andExpect(header().string("Allow", containsString("GET")))
                .andExpect(content().string(containsString("This page cannot be used that way")))
                .andExpect(content().string(containsString("It does not accept DELETE requests.")));

        mvc.perform(put("/jobs"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(content().contentType(HTML));

        mvc.perform(post("/"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(content().contentType(HTML));

        // Nothing was deleted or changed by any of them.
        assertEquals(3, candidates.count());
        assertEquals(3, jobs.count());
    }

    @Test
    void wrongHttpMethodOnTheRestApiStaysJson() throws Exception {
        mvc.perform(delete("/api/candidates/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.path").value("/api/candidates/1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/css/missing.css", "/missing.js", "/nothing.json", "/favicon.ico"})
    void notFoundPageIsLabelledAsHtml_evenWhenTheAddressEndsLikeAnotherKindOfFile(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(HTML))
                .andExpect(content().string(containsString("This page does not exist")));
    }

    @Test
    void invalidIdPageIsLabelledAsHtml_evenWhenTheAddressEndsLikeAnotherKindOfFile() throws Exception {
        mvc.perform(get("/candidates/1.json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(HTML));
    }

    @Test
    void realStylesheetIsStillServedAsCss() throws Exception {
        mvc.perform(get("/css/borderless.css"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/css"));
    }

    @Test
    void jsonSentToTheFormAddressIsTreatedAsAnEmptyForm_notAsAServerError() throws Exception {
        mvc.perform(post("/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\": \"Ana Silva\", \"citizenship\": \"PT\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("candidates/form"))
                .andExpect(model().attributeHasFieldErrors("candidateForm", "fullName", "citizenship"));

        assertEquals(3, candidates.count());
    }

    @Test
    void fieldsTheFormDoesNotHaveAreIgnored() throws Exception {
        mvc.perform(post("/candidates")
                        .param("fullName", "Ana Silva")
                        .param("citizenship", "PT")
                        .param("id", "1")
                        .param("admin", "true"))
                .andExpect(status().is3xxRedirection());

        // A new record was added; the made-up id did not overwrite candidate 1.
        assertEquals(4, candidates.count());
        assertEquals("Lucia Martin", candidates.findById(1L).orElseThrow().getFullName());
    }

    // ---------- input at the limits of the candidate form ----------

    @Test
    void nameOfExactlyOneHundredCharactersIsAccepted_andOneMoreIsRejected() throws Exception {
        String longestAllowed = "A".repeat(100);

        mvc.perform(post("/candidates").param("fullName", longestAllowed).param("citizenship", "PT"))
                .andExpect(status().is3xxRedirection());
        assertTrue(candidates.findByFullName(longestAllowed).isPresent());

        mvc.perform(post("/candidates").param("fullName", longestAllowed + "A").param("citizenship", "PT"))
                .andExpect(status().isBadRequest())
                .andExpect(model().attributeHasFieldErrors("candidateForm", "fullName"))
                .andExpect(content().string(containsString("size must be between 0 and 100")));
        assertEquals(4, candidates.count());
    }

    @Test
    void untidyListsAreCleanedUpBeforeSaving() throws Exception {
        mvc.perform(post("/candidates")
                        .param("fullName", "Ana Silva")
                        .param("citizenship", " pt ")
                        .param("workRights", "es,,  gb , es,")
                        .param("visaPathways", " , ")
                        .param("skills", "Java ,  SQL,,Java,"))
                .andExpect(status().is3xxRedirection());

        CandidateProfile saved = candidates.findByFullName("Ana Silva").orElseThrow();
        assertEquals("PT", saved.getCitizenship());
        assertEquals(Set.of("ES", "GB"), saved.getWorkRights());
        assertEquals(Set.of(), saved.getVisaPathways());
        assertEquals(Set.of("Java", "SQL"), saved.getSkills());
    }

    @Test
    void nameWithAccentsAndOtherAlphabetsIsSavedAndShownUnchanged() throws Exception {
        String name = "José Ñandú 李雷";

        mvc.perform(post("/candidates").param("fullName", name).param("citizenship", "MX"))
                .andExpect(status().is3xxRedirection());

        Long id = candidates.findByFullName(name).orElseThrow().getId();
        mvc.perform(get("/candidates/{id}", id))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(name)))
                .andExpect(content().string(containsString("Mexico (MX)")));
    }

    @Test
    void takenNameIsStillRefused_whenTypedWithSpacesAroundIt() throws Exception {
        mvc.perform(post("/candidates").param("fullName", "  Lucia Martin  ").param("citizenship", "ES"))
                .andExpect(status().isConflict())
                .andExpect(view().name("candidates/form"))
                .andExpect(model().attributeHasFieldErrors("candidateForm", "fullName"));

        assertEquals(3, candidates.count());
    }

    @Test
    void wrongItemInAListIsNamedInTheMessage_andTheGoodOnesAreNotBlamed() throws Exception {
        mvc.perform(post("/candidates")
                        .param("fullName", "Ana Silva")
                        .param("citizenship", "PT")
                        .param("workRights", "ES, Germany, 1"))
                .andExpect(status().isBadRequest())
                .andExpect(model().attributeHasFieldErrors("candidateForm", "workRights"))
                .andExpect(content().string(containsString("&#39;Germany&#39; must be a two-letter country code")))
                .andExpect(content().string(containsString("&#39;1&#39; must be a two-letter country code")))
                .andExpect(content().string(not(containsString("&#39;ES&#39; must be"))));

        assertEquals(3, candidates.count());
    }

    @Test
    void skillLongerThanFiftyCharactersIsRejected() throws Exception {
        mvc.perform(post("/candidates")
                        .param("fullName", "Ana Silva")
                        .param("citizenship", "PT")
                        .param("skills", "Java, " + "k".repeat(51)))
                .andExpect(status().isBadRequest())
                .andExpect(model().attributeHasFieldErrors("candidateForm", "skills"));

        assertEquals(3, candidates.count());
    }

    // ---------- input at the limits of the job form ----------

    @Test
    void sponsorshipValueThatIsNotYesOrNoIsRefusedWithAPlainMessage() throws Exception {
        mvc.perform(post("/jobs")
                        .param("title", "Java Intern")
                        .param("employer", "Lisbon Labs")
                        .param("country", "PT")
                        .param("sponsors", "banana"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("jobs/form"))
                .andExpect(model().attributeHasFieldErrors("jobForm", "sponsors"))
                .andExpect(content().string(containsString("must be ticked or left empty")))
                // Spring's own technical wording must not reach the page.
                .andExpect(content().string(not(containsString("Failed to convert"))))
                .andExpect(content().string(not(containsString("java.lang"))));

        assertEquals(3, jobs.count());
    }

    @Test
    void jobWithoutRequiredSkillsIsAccepted_andEveryCandidateMeetsItsSkillRule() throws Exception {
        mvc.perform(post("/jobs")
                        .param("title", "Office Assistant")
                        .param("employer", "Lisbon Labs")
                        .param("country", "es")
                        .param("sponsors", "true")
                        .param("requiredSkills", " , "))
                .andExpect(status().is3xxRedirection());

        Long id = jobs.findByTitle("Office Assistant").orElseThrow().getId();
        assertEquals(Set.of(), jobs.findById(id).orElseThrow().getRequiredSkills());
        mvc.perform(get("/jobs/{id}", id))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Spain (ES)")))
                .andExpect(content().string(not(containsString("Missing required skills"))));
    }

    // ---------- the country filter on the job list ----------

    @Test
    void countryFilterAcceptsLowerCaseAndSpaces() throws Exception {
        mvc.perform(get("/jobs").param("country", " es "))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Junior Java Developer")))
                .andExpect(content().string(not(containsString("Data Analyst"))));
    }

    @Test
    void countryFilterForACodeThatIsNotACountrySaysThereAreNoJobs_withoutAMadeUpCountryName() throws Exception {
        mvc.perform(get("/jobs").param("country", "ZZ"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No jobs in ZZ.")))
                .andExpect(content().string(not(containsString("Unknown Region"))));
    }

    @Test
    void countryFilterEscapesWhatWasTyped() throws Exception {
        mvc.perform(get("/jobs").param("country", "<script>alert(1)</script>"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<script>alert(1)"))))
                .andExpect(content().string(not(containsString("<SCRIPT>ALERT(1)"))));
    }
}
