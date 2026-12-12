package com.signaltrellis.api;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void malformedJsonReturnsSafeClientError() {
        var input = new MockHttpInputMessage("{not-json".getBytes(StandardCharsets.UTF_8));
        var exception = new HttpMessageNotReadableException("Parser detail", input);
        var request = new MockHttpServletRequest("POST", "/api/v1/auth/register");

        var response = handler.handleMalformedRequest(exception, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        ApiError body = response.getBody();
        assertNotNull(body);
        assertEquals("MALFORMED_REQUEST", body.code());
        assertEquals("Request body could not be read", body.message());
        assertEquals("/api/v1/auth/register", body.path());
        assertFalse(body.message().contains("Parser detail"));
    }

    @Test
    void ocrUnavailableReturnsServiceUnavailableWithoutChangingRequestPath() {
        var request = new MockHttpServletRequest("POST", "/api/v1/documents");
        var response = handler.handleOcrUnavailable(
                new com.signaltrellis.capture.OcrUnavailableException(), request
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        ApiError body = response.getBody();
        assertNotNull(body);
        assertEquals("OCR_UNAVAILABLE", body.code());
        assertEquals("/api/v1/documents", body.path());
    }

    @Test
    void missingDocumentReturnsNotFoundWithStableMessage() {
        var request = new MockHttpServletRequest("GET", "/api/v1/documents/123");
        var response = handler.handleDocumentNotFound(
                new com.signaltrellis.capture.DocumentNotFoundException(), request
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        ApiError body = response.getBody();
        assertNotNull(body);
        assertEquals("DOCUMENT_NOT_FOUND", body.code());
        assertEquals("Document not found", body.message());
        assertEquals("/api/v1/documents/123", body.path());
    }

    @Test
    void duplicateEmailReturnsConflictWithoutEchoingSubmittedAddress() {
        var request = new MockHttpServletRequest("POST", "/api/v1/auth/register");
        var response = handler.handleDuplicateEmail(
                new com.signaltrellis.identity.EmailAlreadyRegisteredException(), request
        );

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        ApiError body = response.getBody();
        assertNotNull(body);
        assertEquals("EMAIL_ALREADY_REGISTERED", body.code());
        assertEquals("An account with this email already exists", body.message());
        assertEquals("/api/v1/auth/register", body.path());
    }

    @Test
    void invalidDocumentReturnsBadRequestWithValidationMessage() {
        var request = new MockHttpServletRequest("POST", "/api/v1/documents");

        var response = handler.handleInvalidDocument(
                new com.signaltrellis.capture.InvalidDocumentException("Unsupported file type"), request
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        ApiError body = response.getBody();
        assertNotNull(body);
        assertEquals("INVALID_DOCUMENT_REQUEST", body.code());
        assertEquals("Unsupported file type", body.message());
        assertEquals("/api/v1/documents", body.path());
    }

    @Test
    void unavailableAssistantReturnsServiceUnavailable() {
        var request = new MockHttpServletRequest("POST", "/api/v1/assistant");
        var response = handler.handleAssistantUnavailable(
                new com.signaltrellis.assistant.AssistantUnavailableException("Provider unavailable"), request
        );
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        ApiError body = response.getBody();
        assertNotNull(body);
        assertEquals("ASSISTANT_UNAVAILABLE", body.code());
        assertEquals("Provider unavailable", body.message());
        assertEquals("/api/v1/assistant", body.path());
    }

    @Test
    void actionConflictReturnsConflictWithStableCode() {
        var request = new MockHttpServletRequest("POST", "/api/v1/actions/123/approve");
        var response = handler.handleActionConflict(
                new com.signaltrellis.actions.ActionConflictException("Action is no longer pending"), request
        );
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        ApiError body = response.getBody();
        assertNotNull(body);
        assertEquals("ACTION_CONFLICT", body.code());
        assertEquals("Action is no longer pending", body.message());
        assertEquals("/api/v1/actions/123/approve", body.path());
    }

    @Test
    void missingSignalReturnsNotFoundWithStableCode() {
        var request = new MockHttpServletRequest("GET", "/api/v1/signals/123");
        var response = handler.handleSignalNotFound(
                new com.signaltrellis.signals.SignalNotFoundException(), request
        );
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        ApiError body = response.getBody();
        assertNotNull(body);
        assertEquals("SIGNAL_NOT_FOUND", body.code());
        assertEquals("Signal not found", body.message());
        assertEquals("/api/v1/signals/123", body.path());
    }

    @Test
    void unexpectedErrorDoesNotExposeExceptionDetails() {
        var request = new MockHttpServletRequest("GET", "/api/v1/private");

        var response = handler.handleUnexpected(new IllegalStateException("sensitive diagnostic"), request);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        ApiError body = response.getBody();
        assertNotNull(body);
        assertEquals("INTERNAL_ERROR", body.code());
        assertEquals("An unexpected error occurred", body.message());
        assertFalse(body.message().contains("sensitive diagnostic"));
    }
}
