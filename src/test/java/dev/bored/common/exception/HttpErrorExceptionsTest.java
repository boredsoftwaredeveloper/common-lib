package dev.bored.common.exception;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class HttpErrorExceptionsTest {

    private final CommonExceptionHandler handler = new CommonExceptionHandler();

    @Test
    void theStatusExceptionsCarryTheirStatus() {
        assertThat(new NotFoundException("a").getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(new ForbiddenException("b").getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(new UnauthorizedException("c").getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(new InvalidRequestException("d").getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(new NotFoundException("a")).hasMessage("a").isInstanceOf(GenericException.class);
    }

    @Test
    void theHandlerAnswersWithTheirStatusAndMessage() {
        ResponseEntity<Map<String, Object>> r = handler.handleGeneric(new ForbiddenException("Only the creator can do that."));
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(r.getBody()).containsEntry("message", "Only the creator can do that.").containsEntry("status", 403);
    }

    @SuppressWarnings("unused")
    private void target(String body) { }

    @Test
    void invalidBodiesAreA400ThatNamesTheFields() throws Exception {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(new Object(), "request");
        result.rejectValue(null, "x", "general");
        result.addError(new org.springframework.validation.FieldError("request", "amount", "must be greater than 0"));
        MethodParameter param = new MethodParameter(getClass().getDeclaredMethod("target", String.class), 0);

        ResponseEntity<Map<String, Object>> r = handler.handleInvalidBody(new MethodArgumentNotValidException(param, result));

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat((String) r.getBody().get("message")).contains("amount must be greater than 0");
    }

    @Test
    void unreadableBodiesAreA400() {
        ResponseEntity<Map<String, Object>> r = handler.handleUnreadableBody(
                new HttpMessageNotReadableException("bad json", (HttpInputMessage) null));
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(r.getBody()).containsEntry("status", 400);
    }

    @Test
    void databaseConflictsAreA409WithoutSchemaDetails() {
        ResponseEntity<Map<String, Object>> r = new DataConflictExceptionHandler()
                .handleConflict(new DataIntegrityViolationException("duplicate key value violates unique constraint uk_x"));
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(r.getBody().toString()).doesNotContain("uk_x");
    }
}
