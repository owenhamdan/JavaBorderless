package com.borderless.web.error;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.borderless.dto.ErrorResponse;
import com.borderless.exception.GlobalExceptionHandler;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Unit tests: an unknown address or a wrong HTTP method gets an HTML page,
 * except under /api where the answer stays JSON.
 */
class UnknownPageHandlerTest {

    private final UnknownPageHandler handler = new UnknownPageHandler(new GlobalExceptionHandler());

    @ParameterizedTest
    @ValueSource(strings = {"/nothing-here", "/candidates/1/edit", "/apiary", "/css/missing.css"})
    void unknownPage_getsTheHtmlNotFoundPage(String path) {
        Object answer = handler.handleUnknownAddress(notFound(path), new MockHttpServletRequest("GET", path));

        ModelAndView page = assertInstanceOf(ModelAndView.class, answer);
        assertEquals("error", page.getViewName());
        assertEquals(HttpStatus.NOT_FOUND, page.getStatus());
        assertEquals("This page does not exist", page.getModel().get("heading"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api", "/api/nothing-here", "/api/candidates/1/unknown"})
    void unknownApiAddress_keepsTheJsonErrorOfTheRestApi(String path) {
        Object answer = handler.handleUnknownAddress(notFound(path), new MockHttpServletRequest("GET", path));

        ResponseEntity<?> response = assertInstanceOf(ResponseEntity.class, answer);
        ErrorResponse body = assertInstanceOf(ErrorResponse.class, response.getBody());
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, body.status());
        assertEquals(path, body.path());
    }

    @Test
    void apiCheck_ignoresTheContextPathTheAppIsDeployedUnder() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/borderless/api/nothing-here");
        request.setContextPath("/borderless");

        Object answer = handler.handleUnknownAddress(notFound("/api/nothing-here"), request);

        assertInstanceOf(ResponseEntity.class, answer);
    }

    @Test
    void wrongMethodOnAPage_getsTheHtml405PageAndSaysWhatIsAllowed() {
        MockHttpServletResponse response = new MockHttpServletResponse();

        Object answer = handler.handleWrongMethod(wrongMethod("DELETE", "GET", "HEAD"),
                new MockHttpServletRequest("DELETE", "/candidates/1"), response);

        ModelAndView page = assertInstanceOf(ModelAndView.class, answer);
        assertEquals("error", page.getViewName());
        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, page.getStatus());
        assertEquals(405, page.getModel().get("status"));
        assertEquals("This page cannot be used that way", page.getModel().get("heading"));
        assertEquals("It does not accept DELETE requests. Start again from the home page.",
                page.getModel().get("message"));
        assertEquals("GET, HEAD", response.getHeader("Allow"));
    }

    @Test
    void wrongMethodOnAPage_setsNoAllowHeader_whenSpringNamesNoAllowedMethod() {
        MockHttpServletResponse response = new MockHttpServletResponse();

        Object answer = handler.handleWrongMethod(wrongMethod("PATCH"),
                new MockHttpServletRequest("PATCH", "/jobs"), response);

        assertInstanceOf(ModelAndView.class, answer);
        assertNull(response.getHeader("Allow"));
    }

    @Test
    void wrongMethodOnAnApiAddress_keepsTheJsonErrorOfTheRestApi() {
        MockHttpServletResponse response = new MockHttpServletResponse();

        Object answer = handler.handleWrongMethod(wrongMethod("DELETE", "GET"),
                new MockHttpServletRequest("DELETE", "/api/candidates/1"), response);

        ResponseEntity<?> json = assertInstanceOf(ResponseEntity.class, answer);
        ErrorResponse body = assertInstanceOf(ErrorResponse.class, json.getBody());
        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, json.getStatusCode());
        assertEquals(405, body.status());
        assertEquals("/api/candidates/1", body.path());
        // The page handler must not touch the response of an API call.
        assertNull(response.getHeader("Allow"));
    }

    private static HttpRequestMethodNotSupportedException wrongMethod(String used, String... supported) {
        return new HttpRequestMethodNotSupportedException(used, List.of(supported));
    }

    private static NoResourceFoundException notFound(String path) {
        return new NoResourceFoundException(HttpMethod.GET, path, path.substring(1));
    }
}
