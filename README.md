# Borderless eligibility engine

This Java module implements the eligibility engine described on slides 3–6 of the Borderless project brief. It evaluates a candidate against one job and returns a status plus the reason produced by each rule. The input classes are immutable snapshots that the service can construct from its DTOs or persistence models.

## Build and test

With JDK 17 or newer and Maven installed, run `mvn verify`. The library is built at `target/borderless-eligibility-1.0.0.jar`.

## Service integration

```java
import com.borderless.eligibility.Candidate;
import com.borderless.eligibility.EligibilityEngine;
import com.borderless.eligibility.EligibilityResult;
import com.borderless.eligibility.JobOpportunity;
import java.util.Set;

Candidate candidate = new Candidate("CA", Set.of(), Set.of("GB"), Set.of("Java"));
JobOpportunity job = new JobOpportunity("GB", true, Set.of("Java"));

EligibilityResult result = new EligibilityEngine().assess(candidate, job);
// result.getStatus() is CONDITIONAL. result.getReasons() explains all three checks.
```

Pass the same country identifier format to the candidate and job constructors. The engine trims and matches country and skill identifiers case-insensitively. Use empty sets when the relevant input has no entries. Citizenship is profile data. The caller supplies existing work rights and identified visa pathways for each destination. The country identifiers in the examples are test data.

## MVP decision rules

| Work authorization | Employer sponsorship | Required skills | Status |
| --- | --- | --- | --- |
| Existing work rights for the destination | Either | All met | `ELIGIBLE` |
| Destination visa pathway and no existing rights | Offered | All met | `CONDITIONAL`, subject to visa approval |
| Destination visa pathway and no existing rights | Unavailable | Any | `INELIGIBLE` |
| Neither work rights nor a pathway for the destination | Either | Any | `INELIGIBLE` |
| Any | Either | One or more missing | `INELIGIBLE` |

The MVP models identified visa pathways as requiring employer sponsorship when the candidate lacks existing work rights. It assumes the caller has already established the candidate's destination-specific rights and pathways. Reassess after visa approval with the updated work-rights input.

The default engine runs work authorization, sponsorship and qualifications in that order. Every rule runs so the caller receives all reasons. Any ineligible rule makes the final result ineligible. Otherwise, any conditional rule makes it conditional. To supply a different rule set, pass an ordered list of `EligibilityRule` implementations to the engine constructor.

## REST API (role 03)

Run the app with `mvn spring-boot:run`. It listens on `http://localhost:8080`, or on the port in the `PORT` environment variable. The H2 database is rebuilt from `data.sql` on every start, so the seed data has the same ids each time: candidates 1–3 (Lucia, Diego, Emma) and jobs 1–3 (Junior Java Developer, Data Analyst, Backend Engineer).

| Method | Path | What it does | Success |
| --- | --- | --- | --- |
| `GET` | `/api/candidates` | List all candidates | 200 |
| `GET` | `/api/candidates/{id}` | Get one candidate | 200 |
| `POST` | `/api/candidates` | Create a candidate | 201 + `Location` |
| `GET` | `/api/candidates/{id}/assessments` | Assess one candidate against every job | 200 |
| `GET` | `/api/jobs` | List all jobs; add `?country=ES` to filter | 200 |
| `GET` | `/api/jobs/{id}` | Get one job | 200 |
| `POST` | `/api/jobs` | Create a job | 201 + `Location` |
| `POST` | `/api/assessments` | Assess one candidate against one job | 200 |

Example assessment:

```bash
curl -X POST http://localhost:8080/api/assessments \
  -H 'Content-Type: application/json' \
  -d '{"candidateId": 2, "jobId": 1}'
```

```json
{
  "candidateId": 2, "candidateName": "Diego Ramirez",
  "jobId": 1, "jobTitle": "Junior Java Developer", "employer": "Retiro Software", "country": "ES",
  "status": "CONDITIONAL",
  "reasons": [
    "Work authorization: A visa pathway is recorded for ES. Visa approval is required.",
    "Sponsorship: The employer offers sponsorship for this job.",
    "Qualifications: The candidate meets the job's skill requirements."
  ]
}
```

Create a candidate (the three lists are optional; country codes are two letters):

```bash
curl -X POST http://localhost:8080/api/candidates \
  -H 'Content-Type: application/json' \
  -d '{"fullName": "Ana Silva", "citizenship": "PT", "workRights": ["PT"], "visaPathways": ["ES"], "skills": ["Java"]}'
```

Create a job (`sponsors` is required):

```bash
curl -X POST http://localhost:8080/api/jobs \
  -H 'Content-Type: application/json' \
  -d '{"title": "Java Intern", "employer": "Lisbon Labs", "country": "PT", "sponsors": false, "requiredSkills": ["Java"]}'
```

### Errors

Services throw subclasses of `BorderlessException` when a business rule is broken. `GlobalExceptionHandler` (`@RestControllerAdvice`) turns each one into the right HTTP status and returns every error in the same JSON shape:

```json
{
  "timestamp": "2026-12-09T22:10:58Z", "status": 400, "error": "Bad Request",
  "message": "Request validation failed", "path": "/api/candidates",
  "details": ["citizenship: must be a two-letter country code, for example ES", "fullName: must not be blank"]
}
```

| Status | When |
| --- | --- |
| 400 | Body fails validation, body is not valid JSON, or an id is not a number |
| 404 | Unknown candidate or job id (`CandidateNotFoundException`, `JobNotFoundException`), or unknown URL |
| 409 | A candidate with the same full name, or a job with the same title, already exists (`DuplicateResourceException`) |
| 405 / 415 | Wrong HTTP method or wrong `Content-Type` |
| 500 | Unexpected error (details are logged, not returned) |

### Code layout

| Package | Contents |
| --- | --- |
| `com.borderless.controller` | Thin REST controllers; no business rules |
| `com.borderless.service` | `AssessmentService` loads the candidate and job, converts them with `toCandidate()` / `toJobOpportunity()` and runs the engine; `CandidateService` and `JobService` handle lookups and creation |
| `com.borderless.dto` | Request and response records, with Bean Validation on the requests |
| `com.borderless.exception` | `BorderlessException` hierarchy and `GlobalExceptionHandler` |
| `com.borderless.config` | `EngineConfig`, which provides the engine as a Spring bean |
| `com.borderless.web` | Page controllers for the Thymeleaf interface (role 04); see below |

### Tests and coverage

`CandidateServiceTest`, `JobServiceTest` and `AssessmentServiceTest` are Mockito unit tests for the service layer; they start no server or database. `ApiControllerTest` is an integration test that sends requests through MockMvc. Run `mvn test`, then open `target/site/jacoco/index.html` for the JaCoCo coverage report.

## Web interface (role 04)

Run the app with `mvn spring-boot:run` and open `http://localhost:8080`. The pages are plain server-rendered HTML (Thymeleaf templates and one stylesheet), so they work without JavaScript and need no build step.

| Page | Address | What it does |
| --- | --- | --- |
| Home | `/` | Pick a candidate and a job to check; explains the three decisions |
| Check eligibility | `/assessment?candidateId=2&jobId=1` | The decision with one reason per rule, next to the candidate's profile and the job's requirements. The choice is in the address, so a result can be reloaded or shared |
| Candidates | `/candidates` | Every candidate |
| One candidate | `/candidates/{id}` | The candidate checked against every job, best outcome first |
| Add a candidate | `/candidates/new` | Form; lists are typed with commas, for example `ES, PT` |
| Jobs | `/jobs`, `/jobs?country=ES` | Every job, or the jobs in one country |
| One job | `/jobs/{id}` | The job checked against every candidate, best outcome first |
| Add a job | `/jobs/new` | Form with a tick box for visa sponsorship |

The pages sit on top of the same service layer as the REST API and reuse its DTOs, so both always agree:

- A form is turned into the API's own request DTO (`CreateCandidateRequest`, `CreateJobRequest`) and checked with the Bean Validation rules written on it. The pages cannot accept anything the API would refuse.
- A result is built from `AssessmentResponse`, the object the API returns as JSON.

### Design

| Package | Contents | Why it is separate |
| --- | --- | --- |
| `com.borderless.web` | `AssessmentPageController`, `CandidatePageController`, `JobPageController` | Thin controllers, one per area of the site. They hold no business rules |
| `com.borderless.web.form` | `RequestForm<R>` (interface), `CandidateForm`, `JobForm`, `FormValidator` | What the user typed. Each form implements `RequestForm` and knows how to become a request DTO; `FormValidator` works with any `RequestForm`, so a new form needs no new validation code |
| `com.borderless.web.view` | `Outcome` (enum), `AssessmentView`, `ReasonView`, `OutcomeSummary`, `Countries` | What a page shows. `Outcome` gives each engine `Status` its label, symbol and colour; the templates contain no decisions of their own |
| `com.borderless.web.error` | `ErrorPageSupport` (abstract), `PageExceptionHandler`, `UnknownPageHandler` | Turns exceptions into HTML error pages. Both handlers extend `ErrorPageSupport`, which builds the page the same way every time |

Form fields are private with getters and setters because Spring fills them from the request; view objects are immutable records.

### Errors on the pages

A person in a browser never sees JSON or a stack trace. `PageExceptionHandler` (`@ControllerAdvice`) only applies to the page controllers and runs before `GlobalExceptionHandler`, which keeps answering `/api` in JSON.

| Situation | Result |
| --- | --- |
| Form input breaks a validation rule | 400; the form is shown again with what was typed and a message under each field |
| Candidate name or job title already exists (`DuplicateResourceException`) | 409; the form is shown again with the message on that field |
| Only a candidate or only a job chosen on the check page | 400; the form asks for the missing one |
| Unknown candidate or job id (`ResourceNotFoundException`) | 404 page naming the missing record |
| An id that is not a number, for example `/candidates/abc` | 400 page |
| An address that does not exist | 404 page; under `/api` it stays a JSON error |
| A real address used with the wrong HTTP method, for example `DELETE /candidates/1` | 405 page with an `Allow` header; under `/api` it stays a JSON error |
| Anything unexpected | 500 page; the details are logged, not shown |

Text typed by users is always HTML-escaped by Thymeleaf. Every page is sent as `text/html`, whatever the address ends with (`PageViewConfig`).

### Tests (role 04)

Run `mvn test`. The interface adds three kinds of test:

| Kind | Classes | What they show |
| --- | --- | --- |
| Unit tests, no Spring | `ListInputTest`, `CandidateFormTest`, `JobFormTest`, `FormValidatorTest`, `OutcomeTest`, `ReasonViewTest`, `AssessmentViewTest`, `OutcomeSummaryTest`, `CountriesTest`, `PageViewConfigTest`, `PageExceptionHandlerTest`, `UnknownPageHandlerTest` | The logic of each class on its own: parsing, validation messages, sorting, status mapping, which exception gives which error page |
| Unit tests with Mockito | `AssessmentPageControllerTest`, `CandidatePageControllerTest`, `JobPageControllerTest` | Each controller's decisions with mocked services: redirect after saving, 400 and 409 handling, nothing saved when the form is invalid |
| Integration tests | `WebInterfaceTest`, `WebEdgeCaseTest`, `UserJourneyTest`, `FullStackIntegrationTest` | The parts working together, described below |

- `WebInterfaceTest` sends requests through MockMvc and renders the real templates on the real H2 database. It checks all nine pairs of seed candidates and jobs, every form path and every error page.
- `WebEdgeCaseTest` covers the awkward cases the same way: addresses typed by hand, wrong HTTP methods, input at the length limits, untidy lists and text that tries to inject HTML. Each one must give a clear page and save nothing bad.
- `UserJourneyTest` uses HtmlUnit as a browser: it follows links, fills in the real HTML forms and reads the result. A field name that does not match its controller fails here.
- `FullStackIntegrationTest` starts the application on a free port and uses real HTTP. It checks that the page and the REST API give the same decision for every seed pair, and that a candidate added on a page can be read through the API and assessed against a job added through the API.

The first three are rolled back after each test. The last one commits over real HTTP, so it deletes what it created.

## Deployment (role 03)

The `Dockerfile` builds the jar with Maven and runs it on a Java 17 runtime image. Test it locally:

```bash
docker build -t borderless-api .
docker run --rm -p 8080:8080 borderless-api
```

Any host that runs a Dockerfile can deploy it, for example Render (New → Web Service → this repo, runtime Docker) or Azure App Service / Container Apps. The host sets `PORT` and the app uses it. The database is in-memory H2, so data created through the API is lost when the app restarts; the seed data comes back each time.
