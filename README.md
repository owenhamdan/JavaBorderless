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

### Tests and coverage

`CandidateServiceTest`, `JobServiceTest` and `AssessmentServiceTest` are Mockito unit tests for the service layer; they start no server or database. `ApiControllerTest` is an integration test that sends requests through MockMvc. Run `mvn test`, then open `target/site/jacoco/index.html` for the JaCoCo coverage report.

## Deployment (role 03)

The `Dockerfile` builds the jar with Maven and runs it on a Java 17 runtime image. Test it locally:

```bash
docker build -t borderless-api .
docker run --rm -p 8080:8080 borderless-api
```

Any host that runs a Dockerfile can deploy it, for example Render (New → Web Service → this repo, runtime Docker) or Azure App Service / Container Apps. The host sets `PORT` and the app uses it. The database is in-memory H2, so data created through the API is lost when the app restarts; the seed data comes back each time.
