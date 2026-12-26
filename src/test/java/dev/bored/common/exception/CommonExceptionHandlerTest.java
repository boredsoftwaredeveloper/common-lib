package dev.bored.common.exception;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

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

    @SuppressWarnings("unused")
    private void target(String body) { }

    @Test
    void invalidBodyWithManyProblemsNamesFiveAndCountsTheRest() throws Exception {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(new Object(), "request");
        for (int i = 1; i <= 12; i++) {
            result.addError(new FieldError("request", "field" + i, "is invalid"));
        }
        MethodParameter param = new MethodParameter(getClass().getDeclaredMethod("target", String.class), 0);

        ResponseEntity<Map<String, Object>> response = handler.handleInvalidBody(new MethodArgumentNotValidException(param, result));

        assertThat(response.getBody()).containsEntry("message",
                "Check the details you entered: field1 is invalid; field2 is invalid; field3 is invalid; "
                        + "field4 is invalid; field5 is invalid; and 7 more.");
    }
}
