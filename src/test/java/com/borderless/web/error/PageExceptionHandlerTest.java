package com.borderless.web.error;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.borderless.exception.CandidateNotFoundException;
import com.borderless.exception.JobNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;

/** Unit tests: each kind of exception becomes the right error page, with the right HTTP status. */
class PageExceptionHandlerTest {

    private final PageExceptionHandler handler = new PageExceptionHandler();

    @Test
    void unknownCandidate_gives404AndSaysWhichRecordIsMissing() {
        ModelAndView page = handler.handleNotFound(new CandidateNotFoundException(999L));

        assertErrorPage(page, HttpStatus.NOT_FOUND);
        assertEquals("Candidate with id 999 was not found.", page.getModel().get("message"));
    }

    @Test
    void unknownJob_gives404() {
        ModelAndView page = handler.handleNotFound(new JobNotFoundException(7L));

        assertErrorPage(page, HttpStatus.NOT_FOUND);
        assertEquals("Job with id 7 was not found.", page.getModel().get("message"));
    }

    @Test
    void idThatIsNotANumber_gives400AndNamesTheBadValue() {
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "abc", Long.class, "id", null, new NumberFormatException("abc"));

        ModelAndView page = handler.handleTypeMismatch(ex);

        assertErrorPage(page, HttpStatus.BAD_REQUEST);
        assertEquals("'abc' is not a valid value for id.", page.getModel().get("message"));
    }

    @Test
    void dataTheEngineRejects_gives400WithTheEngineMessage() {
        ModelAndView page = handler.handleIllegalArgument(new IllegalArgumentException("country must not be blank"));

        assertErrorPage(page, HttpStatus.BAD_REQUEST);
        assertEquals("country must not be blank.", page.getModel().get("message"));
    }

    @Test
    void springWebError_keepsItsOwnStatus() {
        ModelAndView page = handler.handleUnexpected(
                new HttpRequestMethodNotSupportedException("DELETE"), new MockHttpServletRequest("DELETE", "/candidates"));

        assertErrorPage(page, HttpStatus.METHOD_NOT_ALLOWED);
    }

    @Test
    void unexpectedError_gives500AndHidesTheDetails() {
        ModelAndView page = handler.handleUnexpected(
                new IllegalStateException("database password is hunter2"), new MockHttpServletRequest("GET", "/candidates"));

        assertErrorPage(page, HttpStatus.INTERNAL_SERVER_ERROR);
        assertFalse(page.getModel().toString().contains("hunter2"));
    }

    private static void assertErrorPage(ModelAndView page, HttpStatus status) {
        assertEquals("error", page.getViewName());
        assertEquals(status, page.getStatus());
        assertEquals(status.value(), page.getModel().get("status"));
        assertFalse(((String) page.getModel().get("heading")).isBlank());
        assertFalse(((String) page.getModel().get("message")).isBlank());
    }
}
