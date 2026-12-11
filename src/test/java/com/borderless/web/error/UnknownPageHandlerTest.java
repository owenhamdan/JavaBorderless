package com.borderless.web.error;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import com.borderless.dto.ErrorResponse;
import com.borderless.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Unit tests: an unknown address gets an HTML page, except under /api where it stays JSON. */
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

    private static NoResourceFoundException notFound(String path) {
        return new NoResourceFoundException(HttpMethod.GET, path, path.substring(1));
    }
}
