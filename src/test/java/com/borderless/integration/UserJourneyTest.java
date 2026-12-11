package com.borderless.integration;

import com.borderless.support.UnrestrictedHttpTestConfig;
import org.springframework.context.annotation.Import;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import org.htmlunit.WebClient;
import org.htmlunit.html.DomNode;
import org.htmlunit.html.HtmlAnchor;
import org.htmlunit.html.HtmlButton;
import org.htmlunit.html.HtmlCheckBoxInput;
import org.htmlunit.html.HtmlForm;
import org.htmlunit.html.HtmlPage;
import org.htmlunit.html.HtmlSelect;
import org.htmlunit.html.HtmlTextInput;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.htmlunit.MockMvcWebClientBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Uses the interface the way a person does: opens pages, follows links, fills in the real
 * HTML forms and reads the result. HtmlUnit acts as the browser and talks to the whole
 * application through MockMvc, so a mismatch between a template and its controller fails here.
 * Each test is rolled back.
 */
@Import(UnrestrictedHttpTestConfig.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserJourneyTest {

    private static final String SITE = "http://localhost";

    @Autowired
    private MockMvc mvc;

    private WebClient browser;

    @BeforeEach
    void openBrowser() {
        browser = MockMvcWebClientBuilder.mockMvcSetup(mvc).build();
        browser.getOptions().setJavaScriptEnabled(false);
        browser.getOptions().setCssEnabled(false);
        // Error pages are part of what a person sees, so read them instead of throwing.
        browser.getOptions().setThrowExceptionOnFailingStatusCode(false);
    }

    @AfterEach
    void closeBrowser() {
        browser.close();
    }

    @ParameterizedTest(name = "{0} for {1}: {2}")
    @CsvSource({
            "Lucia Martin,  'Junior Java Developer, Retiro Software (ES)', Eligible,               Meets every requirement for this job.",
            "Diego Ramirez, 'Junior Java Developer, Retiro Software (ES)', Conditionally eligible, Subject to visa approval.",
            "Emma Clarke,   'Junior Java Developer, Retiro Software (ES)', Ineligible,             Does not meet the requirements for this job."
    })
    void visitorChecksEligibilityFromTheHomePageAndGetsEachOfTheThreeOutcomes(
            String candidate, String job, String outcome, String summary) throws IOException {
        HtmlPage home = open("/");

        HtmlPage result = check(home, candidate, job);

        assertEquals(200, result.getWebResponse().getStatusCode());
        assertEquals(outcome, text(result, ".verdict__status"));
        assertEquals(summary, text(result, ".verdict__summary"));
        assertEquals(3, result.querySelectorAll(".verdict .reasons li").size());
        // The form still shows what was chosen, ready for the next check.
        assertEquals(candidate, selected(result, "candidateId"));
        assertEquals(job, selected(result, "jobId"));
    }

    @Test
    void conditionalResultExplainsEveryRuleInTheOrderTheEngineRanThem() throws IOException {
        HtmlPage result = check(open("/assessment"), "Diego Ramirez", "Junior Java Developer, Retiro Software (ES)");

        assertEquals(List.of("Work authorization", "Sponsorship", "Qualifications"),
                texts(result, ".verdict .reasons__rule"));
        assertEquals(List.of(
                "A visa pathway is recorded for ES. Visa approval is required.",
                "The employer offers sponsorship for this job.",
                "The candidate meets the job's skill requirements."),
                texts(result, ".verdict .reasons__message"));
        assertTrue(result.getTitleText().startsWith("Conditionally eligible: Diego Ramirez"));
    }

    @Test
    void recruiterAddsACandidateThroughTheFormAndSeesWhereTheyCanWork() throws IOException {
        HtmlPage list = open("/candidates");
        HtmlPage formPage = link(list, "Add a candidate").click();

        HtmlForm form = formPage.querySelector("main form");
        type(form, "fullName", "Ana Silva");
        type(form, "citizenship", "pt");
        type(form, "workRights", "PT");
        type(form, "visaPathways", "ES");
        type(form, "skills", "Java, SQL");
        HtmlPage profile = submit(form);

        assertEquals("Ana Silva was added.", text(profile, ".notice"));
        assertEquals("Ana Silva", text(profile, "h1"));
        assertTrue(profile.getUrl().getPath().matches("/candidates/\\d+"));
        assertTrue(profile.asNormalizedText().contains("Portugal (PT)"));
        // Visa pathway to Spain + sponsoring employer + Java: conditional, and listed first.
        assertEquals(List.of("Junior Java Developer", "Data Analyst", "Backend Engineer"),
                texts(profile, ".result__title"));
        assertEquals(List.of("Conditionally eligible", "Ineligible", "Ineligible"),
                texts(profile, ".result .badge__label"));
        assertTrue(text(profile, ".summary").contains("3 jobs checked"));

        // The confirmation is shown once: it is gone after a reload.
        HtmlPage reloaded = open(profile.getUrl().getPath());
        assertTrue(reloaded.querySelectorAll(".notice").isEmpty());

        // And the new candidate can be picked on the check page.
        HtmlPage result = check(open("/assessment"), "Ana Silva", "Data Analyst, Thames Insights (GB)");
        assertEquals("Ineligible", text(result, ".verdict__status"));
    }

    @Test
    void employerAddsAJobThroughTheFormAndSeesWhoCanTakeIt() throws IOException {
        HtmlPage formPage = link(open("/jobs"), "Add a job").click();

        HtmlForm form = formPage.querySelector("main form");
        type(form, "title", "Java Intern");
        type(form, "employer", "Madrid Labs");
        type(form, "country", "ES");
        type(form, "requiredSkills", "Java");
        HtmlPage jobPage = submit(form);

        assertEquals("Java Intern was added.", text(jobPage, ".notice"));
        assertTrue(jobPage.asNormalizedText().contains("Not offered"));
        // No sponsorship: Lucia (works in Spain) is eligible, Diego's visa pathway is not enough.
        assertEquals(List.of("Lucia Martin", "Diego Ramirez", "Emma Clarke"), texts(jobPage, ".result__title"));
        assertEquals(List.of("Eligible", "Ineligible", "Ineligible"), texts(jobPage, ".result .badge__label"));
    }

    @Test
    void tickingSponsorshipOnTheJobFormChangesTheDecisionForACandidateWithAVisaPathway() throws IOException {
        HtmlForm form = open("/jobs/new").querySelector("main form");
        type(form, "title", "Java Intern");
        type(form, "employer", "Madrid Labs");
        type(form, "country", "ES");
        type(form, "requiredSkills", "Java");
        HtmlCheckBoxInput sponsors = form.getInputByName("sponsors");
        sponsors.setChecked(true);
        HtmlPage jobPage = submit(form);

        assertTrue(jobPage.asNormalizedText().contains("Offered"));
        assertEquals(List.of("Eligible", "Conditionally eligible", "Ineligible"),
                texts(jobPage, ".result .badge__label"));
    }

    @Test
    void formKeepsWhatWasTypedAndMarksTheProblems_whenTheInputIsInvalid() throws IOException {
        HtmlForm form = open("/candidates/new").querySelector("main form");
        type(form, "citizenship", "Spain");
        type(form, "workRights", "ES, Germany");
        type(form, "skills", "Java");
        HtmlPage again = submit(form);

        assertEquals(400, again.getWebResponse().getStatusCode());
        assertEquals("The candidate was not saved. Fix the marked fields and try again.",
                text(again, ".form__problem"));
        assertEquals(List.of(
                "must not be blank",
                "must be a two-letter country code, for example ES",
                "'Germany' must be a two-letter country code, for example ES"),
                texts(again, ".field__error"));
        HtmlForm shownAgain = again.querySelector("main form");
        assertEquals("Spain", shownAgain.<HtmlTextInput>getInputByName("citizenship").getValue());
        assertEquals("ES, Germany", shownAgain.<HtmlTextInput>getInputByName("workRights").getValue());
        assertEquals("Java", shownAgain.<HtmlTextInput>getInputByName("skills").getValue());

        // Fixing the fields on that same page saves the candidate.
        type(shownAgain, "fullName", "Ana Silva");
        type(shownAgain, "citizenship", "ES");
        type(shownAgain, "workRights", "ES");
        HtmlPage profile = submit(shownAgain);

        assertEquals(200, profile.getWebResponse().getStatusCode());
        assertEquals("Ana Silva was added.", text(profile, ".notice"));
    }

    @Test
    void addingACandidateWhoseNameIsTakenExplainsTheConflictOnTheForm() throws IOException {
        HtmlForm form = open("/candidates/new").querySelector("main form");
        type(form, "fullName", "Lucia Martin");
        type(form, "citizenship", "ES");
        HtmlPage again = submit(form);

        assertEquals(409, again.getWebResponse().getStatusCode());
        assertEquals(List.of("Candidate with full name 'Lucia Martin' already exists"), texts(again, ".field__error"));
    }

    @Test
    void everyResultRowLinksToItsFullCheck() throws IOException {
        HtmlPage profile = link(open("/candidates"), "Diego Ramirez").click();

        HtmlPage result = link(profile, "Open this check").click();

        assertEquals("Conditionally eligible", text(result, ".verdict__status"));
        assertEquals("Diego Ramirez", selected(result, "candidateId"));
        HtmlPage jobPage = link(result, "See every candidate for this job").click();
        assertEquals("Junior Java Developer", text(jobPage, "h1"));
    }

    @Test
    void jobListCanBeNarrowedToOneCountry() throws IOException {
        HtmlPage jobsPage = open("/jobs");
        assertEquals(3, jobsPage.querySelectorAll("tbody tr").size());

        HtmlForm filter = jobsPage.querySelector("form.filter");
        HtmlSelect country = filter.getSelectByName("country");
        country.setSelectedAttribute(country.getOptionByText("United Kingdom (GB)"), true);
        HtmlPage filtered = submit(filter);

        assertEquals(List.of("Data Analyst"), texts(filtered, "tbody th"));
        assertEquals("United Kingdom (GB)", selected(filtered, "country"));
    }

    @Test
    void mistypedAddressShowsAPageThatLeadsBackHome() throws IOException {
        HtmlPage missing = open("/candidates/999");

        assertEquals(404, missing.getWebResponse().getStatusCode());
        assertEquals("We could not find that record", text(missing, "h1"));
        HtmlPage home = link(missing, "Go to the home page").click();
        assertEquals("Know where you can work.", text(home, "h1"));
    }

    @Test
    void everyPageCarriesTheSameNavigation() throws IOException {
        for (String path : List.of("/", "/assessment", "/candidates", "/candidates/new", "/jobs", "/jobs/new")) {
            HtmlPage page = open(path);

            assertEquals(200, page.getWebResponse().getStatusCode(), path);
            assertEquals(List.of("Check eligibility", "Candidates", "Jobs"), texts(page, ".site-nav a"), path);
            assertFalse(page.getTitleText().isBlank(), path);
        }
    }

    // ---------- small helpers that read like what a person does ----------

    private HtmlPage open(String path) throws IOException {
        return browser.getPage(SITE + path);
    }

    private static HtmlPage check(HtmlPage page, String candidate, String job) throws IOException {
        HtmlForm form = page.querySelector("form.check-form");
        HtmlSelect candidates = form.getSelectByName("candidateId");
        candidates.setSelectedAttribute(candidates.getOptionByText(candidate), true);
        HtmlSelect jobs = form.getSelectByName("jobId");
        jobs.setSelectedAttribute(jobs.getOptionByText(job), true);
        return submit(form);
    }

    private static void type(HtmlForm form, String field, String value) {
        form.<HtmlTextInput>getInputByName(field).setValue(value);
    }

    private static HtmlPage submit(HtmlForm form) throws IOException {
        HtmlButton button = form.querySelector("button[type=submit]");
        return button.click();
    }

    private static HtmlAnchor link(HtmlPage page, String text) {
        return page.getAnchors().stream()
                .filter(anchor -> anchor.getTextContent().strip().equals(text))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No link '" + text + "' on " + page.getUrl()));
    }

    private static String text(HtmlPage page, String cssSelector) {
        DomNode node = page.querySelector(cssSelector);
        if (node == null) {
            throw new AssertionError("Nothing matches '" + cssSelector + "' on " + page.getUrl());
        }
        return node.getTextContent().strip().replaceAll("\\s+", " ");
    }

    private static List<String> texts(HtmlPage page, String cssSelector) {
        return page.querySelectorAll(cssSelector).stream()
                .map(node -> node.getTextContent().strip().replaceAll("\\s+", " "))
                .toList();
    }

    private static String selected(HtmlPage page, String selectName) {
        HtmlSelect select = page.querySelector("select[name=" + selectName + "]");
        return select.getSelectedOptions().get(0).getTextContent().strip();
    }
}
