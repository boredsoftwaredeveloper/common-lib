package dev.bored.common.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CommonExceptionHandlerTest {

    private final CommonExceptionHandler handler = new CommonExceptionHandler();

    @Test
    void accessDeniedIsA403WithTheStandardBody() {
        ResponseEntity<Map<String, Object>> response = handler.handleAccessDenied(new AccessDeniedException("secret detail"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).containsEntry("status", 403).containsEntry("message", "Access denied");
    }

    @Test
    void authenticationFailureIsA401WithoutLeakingTheReason() {
        ResponseEntity<Map<String, Object>> response = handler.handleAuthentication(new BadCredentialsException("no such user"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).containsEntry("status", 401).containsEntry("message", "Authentication required");
    }

    @Test
    void otherRuntimeErrorsStayA500WithAGenericMessage() {
        ResponseEntity<Map<String, Object>> response = handler.handleRuntime(new IllegalStateException("db password is hunter2"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).doesNotContainValue("db password is hunter2");
    }

    @Test
    void genericExceptionsKeepTheirOwnStatus() {
        ResponseEntity<Map<String, Object>> response = handler.handleGeneric(new GenericException("missing", HttpStatus.NOT_FOUND));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
