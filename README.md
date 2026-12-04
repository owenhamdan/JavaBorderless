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
