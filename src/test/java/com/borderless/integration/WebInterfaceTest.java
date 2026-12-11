package com.borderless.integration;

import com.borderless.support.UnrestrictedHttpTestConfig;
import org.springframework.context.annotation.Import;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.borderless.persistence.CandidateProfile;
import com.borderless.persistence.CandidateProfileRepository;
import com.borderless.persistence.JobPosting;
import com.borderless.persistence.JobPostingRepository;
import com.borderless.web.view.AssessmentView;
import com.borderless.web.view.Outcome;
import com.borderless.web.view.OutcomeSummary;
import java.util.Set;
import org.hamcrest.FeatureMatcher;
import org.hamcrest.Matcher;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integration tests for the web pages: a request goes through the page controller, the
 * services, the eligibility engine, JPA and H2, and the Thymeleaf template is rendered.
 * Each test is rolled back, so the seed data stays the same for the other tests.
 */
@Import(UnrestrictedHttpTestConfig.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WebInterfaceTest {

    private static final String HTML = "text/html;charset=UTF-8";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CandidateProfileRepository candidates;

    @Autowired
    private JobPostingRepository jobs;

    // ---------- home and eligibility check ----------

    @Test
    void homePageOffersEveryCandidateAndJobToCheck() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(HTML))
                .andExpect(view().name("index"))
                .andExpect(model().attribute("candidates", hasSize(3)))
                .andExpect(model().attribute("jobs", hasSize(3)))
                .andExpect(content().string(containsString("Know where you can work.")))
                .andExpect(content().string(containsString("Diego Ramirez")))
                .andExpect(content().string(containsString("Junior Java Developer, Retiro Software (ES)")));
    }

    /** Every seed candidate against every seed job: the page must show what the engine decides. */
    @ParameterizedTest(name = "{0} for {1} is {2}")
    @CsvSource({
            "Lucia Martin,  Junior Java Developer, ELIGIBLE",
            "Lucia Martin,  Data Analyst,          INELIGIBLE",
            "Lucia Martin,  Backend Engineer,      INELIGIBLE",
            "Diego Ramirez, Junior Java Developer, CONDITIONAL",
            "Diego Ramirez, Data Analyst,          INELIGIBLE",
            "Diego Ramirez, Backend Engineer,      INELIGIBLE",
            "Emma Clarke,   Junior Java Developer, INELIGIBLE",
            "Emma Clarke,   Data Analyst,          ELIGIBLE",
            "Emma Clarke,   Backend Engineer,      INELIGIBLE"
    })
    void checkPageShowsTheEngineDecisionForEachSeedPair(String candidate, String job, Outcome expected)
            throws Exception {
        mvc.perform(get("/assessment")
                        .param("candidateId", candidateId(candidate).toString())
                        .param("jobId", jobId(job).toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("assessment"))
                .andExpect(model().attribute("result", hasOutcome(expected)))
                .andExpect(content().string(containsString(
                        "<h2 id=\"verdict-title\" class=\"verdict__status\">" + expected.getLabel() + "</h2>")))
                .andExpect(content().string(containsString("verdict--" + expected.getCssClass())));
    }

    @Test
    void checkPageExplainsAConditionalDecisionRuleByRule() throws Exception {
        mvc.perform(get("/assessment")
                        .param("candidateId", candidateId("Diego Ramirez").toString())
                        .param("jobId", jobId("Junior Java Developer").toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Subject to visa approval.")))
                .andExpect(content().string(containsString("Work authorization")))
                .andExpect(content().string(containsString("A visa pathway is recorded for ES. Visa approval is required.")))
                .andExpect(content().string(containsString("The employer offers sponsorship for this job.")))
                .andExpect(content().string(containsString("Citizen of Mexico")))
                .andExpect(content().string(containsString("Spain (ES)")));
    }

    @Test
    void checkPageNamesTheMissingSkill_whenACandidateIsIneligible() throws Exception {
        mvc.perform(get("/assessment")
                        .param("candidateId", candidateId("Emma Clarke").toString())
                        .param("jobId", jobId("Junior Java Developer").toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No existing work rights or visa pathway are recorded for ES.")))
                .andExpect(content().string(containsString("Missing required skills: java.")));
    }

    @Test
    void checkPageWithoutAChoiceShowsOnlyTheForm() throws Exception {
        mvc.perform(get("/assessment"))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist("result"))
                .andExpect(content().string(containsString("Choose a candidate and a job.")));
    }

    @Test
    void checkPageAsksForTheJob_whenOnlyACandidateIsChosen() throws Exception {
        mvc.perform(get("/assessment").param("candidateId", candidateId("Lucia Martin").toString()).param("jobId", ""))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(HTML))
                .andExpect(model().attributeDoesNotExist("result"))
                .andExpect(content().string(containsString("Choose a job to check against.")))
                .andExpect(content().string(not(containsString("Choose a candidate to check."))));
    }

    @Test
    void checkPageWithAnUnknownCandidateGivesTheHtml404Page() throws Exception {
        mvc.perform(get("/assessment").param("candidateId", "999").param("jobId", jobId("Data Analyst").toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(HTML))
                .andExpect(view().name("error"))
                .andExpect(content().string(containsString("Candidate with id 999 was not found.")));
    }

    @Test
    void checkPageWithAnIdThatIsNotANumberGivesTheHtml400Page() throws Exception {
        mvc.perform(get("/assessment").param("candidateId", "abc").param("jobId", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(HTML))
                .andExpect(view().name("error"))
                .andExpect(content().string(containsString("That address is not valid")));
    }

    // ---------- candidates ----------

    @Test
    void candidateListShowsEveryCandidateWithReadableCountryNames() throws Exception {
        mvc.perform(get("/candidates"))
                .andExpect(status().isOk())
                .andExpect(view().name("candidates/list"))
                .andExpect(model().attribute("candidates", hasSize(3)))
                .andExpect(content().string(containsString("Lucia Martin")))
                .andExpect(content().string(containsString("United Kingdom (GB)")))
                .andExpect(content().string(containsString("Python")));
    }

    @Test
    void candidatePageListsEveryJobWithTheEligibleOneFirst() throws Exception {
        String page = mvc.perform(get("/candidates/{id}", candidateId("Lucia Martin")))
                .andExpect(status().isOk())
                .andExpect(view().name("candidates/detail"))
                .andExpect(model().attribute("assessments", hasSize(3)))
                .andExpect(model().attribute("summary", new OutcomeSummary(1, 0, 2)))
                .andExpect(content().string(containsString("Where Lucia Martin can work")))
                .andExpect(content().string(containsString("Existing work rights are recorded for ES.")))
                .andReturn().getResponse().getContentAsString();

        assertTrue(page.indexOf("result--eligible") < page.indexOf("result--ineligible"));
        assertTrue(page.indexOf(">Junior Java Developer<") < page.indexOf(">Data Analyst<"));
    }

    @Test
    void unknownCandidatePageGivesTheHtml404Page_notJson() throws Exception {
        mvc.perform(get("/candidates/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(HTML))
                .andExpect(view().name("error"))
                .andExpect(content().string(containsString("We could not find that record")))
                .andExpect(content().string(containsString("Go to the home page")));
    }

    @Test
    void candidatePageWithAnIdThatIsNotANumberGivesTheHtml400Page() throws Exception {
        mvc.perform(get("/candidates/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(HTML))
                .andExpect(view().name("error"));
    }

    @Test
    void newCandidatePageShowsAnEmptyForm() throws Exception {
        mvc.perform(get("/candidates/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("candidates/form"))
                .andExpect(content().string(containsString("name=\"fullName\"")))
                .andExpect(content().string(containsString("name=\"citizenship\"")))
                .andExpect(content().string(containsString("name=\"workRights\"")))
                .andExpect(content().string(containsString("name=\"visaPathways\"")))
                .andExpect(content().string(containsString("name=\"skills\"")))
                .andExpect(content().string(not(containsString("was not saved"))));
    }

    @Test
    void submittingTheCandidateFormSavesTheCandidateAndRedirectsToTheirPage() throws Exception {
        mvc.perform(post("/candidates")
                        .param("fullName", "  Ana Silva ")
                        .param("citizenship", "pt")
                        .param("workRights", "pt")
                        .param("visaPathways", "es, gb")
                        .param("skills", "Java, SQL"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("notice", "Ana Silva was added."));

        CandidateProfile saved = candidates.findByFullName("Ana Silva").orElseThrow();
        assertEquals("PT", saved.getCitizenship());
        assertEquals(Set.of("PT"), saved.getWorkRights());
        assertEquals(Set.of("ES", "GB"), saved.getVisaPathways());
        assertEquals(Set.of("Java", "SQL"), saved.getSkills());

        mvc.perform(get("/candidates/{id}", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Portugal (PT)")))
                .andExpect(model().attribute("assessments", hasSize(3)));
    }

    @Test
    void candidateFormRedirectsToTheNewCandidatesOwnAddress() throws Exception {
        String location = mvc.perform(post("/candidates").param("fullName", "Ana Silva").param("citizenship", "PT"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();

        assertEquals("/candidates/" + candidateId("Ana Silva"), location);
    }

    @Test
    void invalidCandidateFormIsShownAgainWith400AndNothingIsSaved() throws Exception {
        mvc.perform(post("/candidates")
                        .param("fullName", " ")
                        .param("citizenship", "Spain")
                        .param("workRights", "ES, Germany")
                        .param("skills", "Java"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(HTML))
                .andExpect(view().name("candidates/form"))
                .andExpect(model().attributeHasFieldErrors("candidateForm", "fullName", "citizenship", "workRights"))
                .andExpect(model().attributeErrorCount("candidateForm", 3))
                .andExpect(content().string(containsString("The candidate was not saved.")))
                .andExpect(content().string(containsString("must not be blank")))
                .andExpect(content().string(containsString("must be a two-letter country code, for example ES")))
                // What the user typed is still in the boxes.
                .andExpect(content().string(containsString("value=\"Spain\"")))
                .andExpect(content().string(containsString("value=\"ES, Germany\"")))
                .andExpect(content().string(containsString("value=\"Java\"")));

        assertEquals(3, candidates.count());
    }

    @Test
    void candidateFormWithANameThatIsTakenIsShownAgainWith409() throws Exception {
        mvc.perform(post("/candidates").param("fullName", "Lucia Martin").param("citizenship", "ES"))
                .andExpect(status().isConflict())
                .andExpect(view().name("candidates/form"))
                .andExpect(model().attributeHasFieldErrors("candidateForm", "fullName"))
                .andExpect(content().string(containsString("already exists")));

        assertEquals(3, candidates.count());
    }

    // ---------- jobs ----------

    @Test
    void jobListShowsEveryJobAndCanBeFilteredByCountry() throws Exception {
        mvc.perform(get("/jobs"))
                .andExpect(status().isOk())
                .andExpect(view().name("jobs/list"))
                .andExpect(model().attribute("jobs", hasSize(3)))
                .andExpect(content().string(containsString("Backend Engineer")))
                .andExpect(content().string(containsString("Not offered")));

        mvc.perform(get("/jobs").param("country", "es"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("jobs", hasSize(1)))
                .andExpect(model().attribute("country", "ES"))
                .andExpect(content().string(containsString("Junior Java Developer")))
                .andExpect(content().string(not(containsString("Data Analyst"))));
    }

    @Test
    void jobListSaysSo_whenACountryHasNoJobs() throws Exception {
        mvc.perform(get("/jobs").param("country", "PT"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("jobs", hasSize(0)))
                .andExpect(content().string(containsString("No jobs in Portugal (PT).")));
    }

    @Test
    void jobPageChecksEveryCandidateAndShowsAllThreeOutcomes() throws Exception {
        String page = mvc.perform(get("/jobs/{id}", jobId("Junior Java Developer")))
                .andExpect(status().isOk())
                .andExpect(view().name("jobs/detail"))
                .andExpect(model().attribute("assessments", hasSize(3)))
                .andExpect(model().attribute("summary", new OutcomeSummary(1, 1, 1)))
                .andExpect(content().string(containsString("Who can take this job")))
                .andReturn().getResponse().getContentAsString();

        // Best outcome first: Lucia (eligible), Diego (conditional), Emma (ineligible).
        assertTrue(page.indexOf(">Lucia Martin<") < page.indexOf(">Diego Ramirez<"));
        assertTrue(page.indexOf(">Diego Ramirez<") < page.indexOf(">Emma Clarke<"));
    }

    @Test
    void unknownJobPageGivesTheHtml404Page() throws Exception {
        mvc.perform(get("/jobs/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(HTML))
                .andExpect(content().string(containsString("Job with id 999 was not found.")));
    }

    @Test
    void submittingTheJobFormSavesTheJobAndRedirectsToItsPage() throws Exception {
        mvc.perform(post("/jobs")
                        .param("title", "Java Intern")
                        .param("employer", "Lisbon Labs")
                        .param("country", "pt")
                        .param("sponsors", "true")
                        .param("requiredSkills", "Java"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/jobs/" + jobId("Java Intern")))
                .andExpect(flash().attribute("notice", "Java Intern was added."));

        JobPosting saved = jobs.findByTitle("Java Intern").orElseThrow();
        assertEquals("PT", saved.getCountry());
        assertTrue(saved.isSponsors());
        assertEquals(Set.of("Java"), saved.getRequiredSkills());
    }

    @Test
    void jobFormWithoutTheSponsorshipTickSavesAJobThatDoesNotSponsor() throws Exception {
        // A browser sends nothing for an unticked box, only the hidden "_sponsors" marker.
        mvc.perform(post("/jobs")
                        .param("title", "Java Intern")
                        .param("employer", "Lisbon Labs")
                        .param("country", "PT")
                        .param("_sponsors", "on"))
                .andExpect(status().is3xxRedirection());

        assertFalse(jobs.findByTitle("Java Intern").orElseThrow().isSponsors());
    }

    @Test
    void invalidJobFormIsShownAgainWith400AndNothingIsSaved() throws Exception {
        mvc.perform(post("/jobs").param("title", "").param("employer", "").param("country", "Portugal"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("jobs/form"))
                .andExpect(model().attributeHasFieldErrors("jobForm", "title", "employer", "country"))
                .andExpect(content().string(containsString("The job was not saved.")));

        assertEquals(3, jobs.count());
    }

    @Test
    void jobFormWithATitleThatIsTakenIsShownAgainWith409() throws Exception {
        mvc.perform(post("/jobs").param("title", "Data Analyst").param("employer", "Other Ltd").param("country", "ES"))
                .andExpect(status().isConflict())
                .andExpect(view().name("jobs/form"))
                .andExpect(model().attributeHasFieldErrors("jobForm", "title"));

        assertEquals(3, jobs.count());
    }

    // ---------- the pages and the REST API work on the same data ----------

    @Test
    void candidateCreatedThroughTheRestApiAppearsOnThePages() throws Exception {
        String body = """
                {"fullName": "Ana Silva", "citizenship": "PT", "workRights": ["ES"], "skills": ["Java"]}
                """;
        mvc.perform(post("/api/candidates").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mvc.perform(get("/candidates"))
                .andExpect(model().attribute("candidates", hasSize(4)))
                .andExpect(content().string(containsString("Ana Silva")));
        mvc.perform(get("/assessment")
                        .param("candidateId", candidateId("Ana Silva").toString())
                        .param("jobId", jobId("Junior Java Developer").toString()))
                .andExpect(model().attribute("result", hasOutcome(Outcome.ELIGIBLE)));
    }

    @Test
    void jobCreatedThroughTheFormIsReturnedByTheRestApi() throws Exception {
        mvc.perform(post("/jobs")
                        .param("title", "Java Intern")
                        .param("employer", "Lisbon Labs")
                        .param("country", "PT")
                        .param("requiredSkills", "Java, Git"))
                .andExpect(status().is3xxRedirection());

        mvc.perform(get("/api/jobs/{id}", jobId("Java Intern")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employer").value("Lisbon Labs"))
                .andExpect(jsonPath("$.country").value("PT"))
                .andExpect(jsonPath("$.sponsors").value(false))
                .andExpect(jsonPath("$.requiredSkills", hasSize(2)));
    }

    // ---------- safety ----------

    @Test
    void textTypedByUsersIsEscaped_soItCanNeverRunAsScript() throws Exception {
        CandidateProfile hostile = candidates.save(new CandidateProfile(
                "<script>alert('x')</script>", "ES", Set.of("ES"), Set.of(), Set.of("<b>Java</b>")));

        mvc.perform(get("/candidates/{id}", hostile.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<script>alert"))))
                .andExpect(content().string(not(containsString("<b>Java</b>"))))
                .andExpect(content().string(containsString("&lt;script&gt;")));
    }

    @Test
    void unknownPageGivesTheHtml404Page_whileAnUnknownApiAddressStaysJson() throws Exception {
        mvc.perform(get("/nothing-here"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(HTML))
                .andExpect(view().name("error"))
                .andExpect(content().string(containsString("This page does not exist")));

        mvc.perform(get("/api/nothing-here"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/nothing-here"));
    }

    @Test
    void restApiErrorsStayJson_evenThoughThePagesHaveTheirOwnErrorHandler() throws Exception {
        mvc.perform(get("/api/candidates/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value("Candidate with id 999 was not found"));
    }

    /** Matches the "result" model attribute when it carries the expected outcome. */
    private static Matcher<AssessmentView> hasOutcome(Outcome expected) {
        return new FeatureMatcher<>(Matchers.equalTo(expected), "an assessment with outcome", "outcome") {
            @Override
            protected Outcome featureValueOf(AssessmentView actual) {
                return actual.outcome();
            }
        };
    }

    private Long candidateId(String name) {
        return candidates.findByFullName(name).orElseThrow().getId();
    }

    private Long jobId(String title) {
        return jobs.findByTitle(title).orElseThrow().getId();
    }
}
