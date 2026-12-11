package com.borderless.integration;

import com.borderless.support.UnrestrictedHttpTestConfig;
import org.springframework.context.annotation.Import;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.borderless.eligibility.Status;
import com.borderless.persistence.CandidateProfileRepository;
import com.borderless.persistence.JobPostingRepository;
import com.borderless.web.view.Outcome;
import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;

/**
 * Starts the real application on a free port and talks to it over real HTTP, exactly as a
 * browser or an API client would after deployment. This is the test that shows the four
 * parts work together: pages and REST API, service, eligibility engine, and JPA on H2.
 *
 * <p>Requests are committed here (there is no test transaction across HTTP), so everything
 * a test creates is deleted again afterwards.
 */
@Import(UnrestrictedHttpTestConfig.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class FullStackIntegrationTest {

    private static final String TEST_CANDIDATE = "Full Stack Test Candidate";
    private static final String TEST_JOB = "Full Stack Test Job";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private CandidateProfileRepository candidates;

    @Autowired
    private JobPostingRepository jobs;

    private HttpClient http;

    @BeforeEach
    void createClient() {
        // Follows redirects and keeps the session cookie, like a browser.
        http = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .cookieHandler(new CookieManager())
                .build();
    }

    @AfterEach
    void removeWhatTheTestCreated() {
        candidates.findByFullName(TEST_CANDIDATE).ifPresent(candidates::delete);
        jobs.findByTitle(TEST_JOB).ifPresent(jobs::delete);
    }

    /** The page a person reads and the JSON a program reads must give the same decision. */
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
    void pageAndRestApiGiveTheSameDecisionForEverySeedPair(String candidate, String job, Status expected)
            throws Exception {
        long candidateId = candidates.findByFullName(candidate).orElseThrow().getId();
        long jobId = jobs.findByTitle(job).orElseThrow().getId();

        HttpResponse<String> api = postJson("/api/assessments",
                "{\"candidateId\": " + candidateId + ", \"jobId\": " + jobId + "}");
        HttpResponse<String> page = get("/assessment?candidateId=" + candidateId + "&jobId=" + jobId);

        assertEquals(200, api.statusCode());
        assertTrue(api.body().contains("\"status\":\"" + expected + "\""), api.body());
        assertEquals(200, page.statusCode());
        assertTrue(page.body().contains(
                "class=\"verdict__status\">" + Outcome.of(expected).getLabel() + "</h2>"));
    }

    @Test
    void homePageIsServedAsHtmlWithItsStylesheet() throws Exception {
        HttpResponse<String> home = get("/");
        HttpResponse<String> stylesheet = get("/css/borderless.css");
        HttpResponse<String> icon = get("/favicon.svg");

        assertEquals(200, home.statusCode());
        assertTrue(contentType(home).startsWith("text/html"));
        assertTrue(home.body().contains("href=\"/css/borderless.css\""));
        assertTrue(home.body().contains("Know where you can work."));
        assertEquals(200, stylesheet.statusCode());
        assertTrue(contentType(stylesheet).startsWith("text/css"));
        assertTrue(stylesheet.body().contains(".verdict"));
        assertEquals(200, icon.statusCode());
    }

    @Test
    void everyMainPageAnswers200() throws Exception {
        for (String path : new String[] {"/", "/assessment", "/candidates", "/candidates/new", "/candidates/1",
                "/jobs", "/jobs?country=ES", "/jobs/new", "/jobs/1"}) {
            HttpResponse<String> response = get(path);

            assertEquals(200, response.statusCode(), path);
            assertTrue(contentType(response).startsWith("text/html"), path);
            assertTrue(response.body().contains("</html>"), path);
        }
    }

    @Test
    void candidateAddedOnThePageIsStoredAndVisibleThroughTheRestApi() throws Exception {
        // 1. A person fills in the form. The browser follows the redirect to the new profile.
        HttpResponse<String> profile = postForm("/candidates", Map.of(
                "fullName", TEST_CANDIDATE,
                "citizenship", "pt",
                "workRights", "PT",
                "visaPathways", "ES",
                "skills", "Java, SQL"));

        assertEquals(200, profile.statusCode());
        long candidateId = candidates.findByFullName(TEST_CANDIDATE).orElseThrow().getId();
        assertEquals("/candidates/" + candidateId, profile.uri().getPath());
        assertTrue(profile.body().contains(TEST_CANDIDATE + " was added."));

        // 2. The REST API returns the same candidate, cleaned up by the service.
        HttpResponse<String> api = get("/api/candidates/" + candidateId);
        assertEquals(200, api.statusCode());
        assertTrue(contentType(api).startsWith("application/json"));
        assertTrue(api.body().contains("\"fullName\":\"" + TEST_CANDIDATE + "\""), api.body());
        assertTrue(api.body().contains("\"citizenship\":\"PT\""), api.body());
        assertTrue(api.body().contains("\"visaPathways\":[\"ES\"]"), api.body());

        // 3. A program adds a job through the REST API...
        HttpResponse<String> created = postJson("/api/jobs", "{\"title\": \"" + TEST_JOB + "\","
                + " \"employer\": \"Madrid Labs\", \"country\": \"ES\", \"sponsors\": true,"
                + " \"requiredSkills\": [\"Java\"]}");
        assertEquals(201, created.statusCode());
        long jobId = jobs.findByTitle(TEST_JOB).orElseThrow().getId();

        // 4. ...and the pages show it and can assess the new candidate against it.
        assertTrue(get("/jobs").body().contains(TEST_JOB));
        HttpResponse<String> result = get("/assessment?candidateId=" + candidateId + "&jobId=" + jobId);
        assertEquals(200, result.statusCode());
        assertTrue(result.body().contains("class=\"verdict__status\">Conditionally eligible</h2>"));
        assertTrue(result.body().contains("A visa pathway is recorded for ES. Visa approval is required."));

        // 5. The decision the REST API gives for the same pair is the same.
        HttpResponse<String> apiResult = postJson("/api/assessments",
                "{\"candidateId\": " + candidateId + ", \"jobId\": " + jobId + "}");
        assertTrue(apiResult.body().contains("\"status\":\"CONDITIONAL\""), apiResult.body());
    }

    @Test
    void invalidFormOverRealHttpGives400AndSavesNothing() throws Exception {
        HttpResponse<String> response = postForm("/candidates", Map.of(
                "fullName", TEST_CANDIDATE,
                "citizenship", "Portugal"));

        assertEquals(400, response.statusCode());
        assertTrue(contentType(response).startsWith("text/html"));
        assertTrue(response.body().contains("must be a two-letter country code, for example ES"));
        assertTrue(candidates.findByFullName(TEST_CANDIDATE).isEmpty());
    }

    @Test
    void errorsAreHtmlForPeopleAndJsonForPrograms() throws Exception {
        HttpResponse<String> missingPage = get("/candidates/999");
        HttpResponse<String> unknownPage = get("/no/such/page");
        HttpResponse<String> missingApi = get("/api/candidates/999");
        HttpResponse<String> unknownApi = get("/api/no-such-thing");

        assertEquals(404, missingPage.statusCode());
        assertTrue(contentType(missingPage).startsWith("text/html"));
        assertTrue(missingPage.body().contains("Candidate with id 999 was not found."));
        assertEquals(404, unknownPage.statusCode());
        assertTrue(contentType(unknownPage).startsWith("text/html"));
        assertTrue(unknownPage.body().contains("This page does not exist"));

        assertEquals(404, missingApi.statusCode());
        assertTrue(contentType(missingApi).startsWith("application/json"));
        assertEquals(404, unknownApi.statusCode());
        assertTrue(contentType(unknownApi).startsWith("application/json"));
    }

    @Test
    void errorPagesNeverShowAStackTrace() throws Exception {
        for (String path : new String[] {"/candidates/999", "/jobs/abc", "/assessment?candidateId=x&jobId=1",
                "/no/such/page"}) {
            String body = get(path).body();

            assertFalse(body.contains("Exception"), path);
            assertFalse(body.contains("at com.borderless"), path);
            assertTrue(body.contains("Go to the home page"), path);
        }
    }

    @Test
    void wrongHttpMethodIsHtmlForPeopleAndJsonForPrograms() throws Exception {
        HttpResponse<String> page = send(HttpRequest.newBuilder(uri("/candidates/1")).DELETE());
        HttpResponse<String> api = send(HttpRequest.newBuilder(uri("/api/candidates/1")).DELETE());

        assertEquals(405, page.statusCode());
        assertTrue(contentType(page).startsWith("text/html"), contentType(page));
        assertTrue(page.body().contains("This page cannot be used that way"));
        assertTrue(page.headers().firstValue("Allow").orElse("").contains("GET"));

        assertEquals(405, api.statusCode());
        assertTrue(contentType(api).startsWith("application/json"), contentType(api));
    }

    @Test
    void errorPageIsLabelledAsHtml_evenWhenTheAddressEndsLikeAnotherKindOfFile() throws Exception {
        for (String path : new String[] {"/css/missing.css", "/missing.js", "/candidates/1.json"}) {
            HttpResponse<String> response = get(path);

            assertTrue(response.statusCode() == 404 || response.statusCode() == 400, path);
            assertTrue(contentType(response).startsWith("text/html"), path + " was " + contentType(response));
            assertTrue(response.body().contains("Go to the home page"), path);
        }
    }

    @Test
    void openingTheErrorAddressDirectlyShowsTheErrorPageWithoutAMeaninglessNumber() throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/error")).header("Accept", "text/html").GET());

        assertEquals(500, response.statusCode());
        assertTrue(response.body().contains("Something went wrong"));
        assertFalse(response.body().contains("999"));
        assertFalse(response.body().contains("Exception"));
    }

    // ---------- plain HTTP helpers ----------

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return send(HttpRequest.newBuilder(uri(path)).GET());
    }

    private HttpResponse<String> postJson(String path, String json) throws IOException, InterruptedException {
        return send(HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)));
    }

    private HttpResponse<String> postForm(String path, Map<String, String> fields)
            throws IOException, InterruptedException {
        String body = fields.entrySet().stream()
                .map(field -> encode(field.getKey()) + "=" + encode(field.getValue()))
                .collect(Collectors.joining("&"));
        return send(HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body)));
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static String contentType(HttpResponse<String> response) {
        return response.headers().firstValue("Content-Type").orElse("");
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
