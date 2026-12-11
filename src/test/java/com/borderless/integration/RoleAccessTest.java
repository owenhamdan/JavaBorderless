package com.borderless.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RoleAccessTest {
    @Autowired private MockMvc mvc;

    @Test
    void anonymousBrowserIsRedirectedToLogin() throws Exception {
        mvc.perform(get("/assessment")).andExpect(redirectedUrl("http://localhost/login"));
        mvc.perform(get("/login").queryParam("logout", "")).andExpect(status().isOk());
    }

    @Test
    void candidateCanSignInAndOpenCandidateForm() throws Exception {
        mvc.perform(formLogin().user("candidate").password("candidate-demo"))
                .andExpect(authenticated().withRoles("CANDIDATE"));
        mvc.perform(get("/candidates/new").with(user("candidate").roles("CANDIDATE")))
                .andExpect(status().isOk());
    }

    @Test
    void candidateCannotSubmitAnEmployerFormWithAValidCsrfToken() throws Exception {
        mvc.perform(post("/jobs").with(user("candidate").roles("CANDIDATE")).with(csrf()))
                .andExpect(status().isForbidden()).andExpect(forwardedUrl("/forbidden"));
    }

    @Test
    void candidateBrowserWriteRequiresCsrfToken() throws Exception {
        mvc.perform(post("/candidates").with(user("candidate").roles("CANDIDATE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousApiUsesJsonInsteadOfLoginRedirect() throws Exception {
        mvc.perform(get("/api/jobs")).andExpect(status().isUnauthorized())
                .andExpect(header().exists("WWW-Authenticate"))
                .andExpect(jsonPath("$.path").value("/api/jobs"));
    }

    @Test
    void candidateCanCreateProfileButCannotCreateJobThroughApi() throws Exception {
        mvc.perform(post("/api/candidates").with(httpBasic("candidate", "candidate-demo"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Role Access Candidate","citizenship":"ES"}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/jobs").with(httpBasic("candidate", "candidate-demo"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void employerCanCreateJobButCannotCreateCandidateThroughApi() throws Exception {
        mvc.perform(post("/api/jobs").with(httpBasic("employer", "employer-demo"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Role Access Job","employer":"Test Labs","country":"ES","sponsors":false}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/candidates").with(httpBasic("employer", "employer-demo"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void reviewerCanAssessButCannotCreateEitherRecordType() throws Exception {
        var reviewer = httpBasic("reviewer", "reviewer-demo");
        mvc.perform(post("/api/assessments").with(reviewer).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":2,"jobId":1}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONDITIONAL"));
        mvc.perform(post("/api/candidates").with(reviewer)).andExpect(status().isForbidden());
        mvc.perform(post("/api/jobs").with(reviewer)).andExpect(status().isForbidden());
    }
}
