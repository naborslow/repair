package repair.web;

import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import repair.domain.RepairException;
import java.io.IOException;

@RestControllerAdvice
public class Errors {
    @ExceptionHandler(RepairException.class)
    ProblemDetail repair(RepairException error) {
        HttpStatus status = switch (error.code) {
            case INVALID_REQUEST -> HttpStatus.BAD_REQUEST;
            case TICKET_NOT_FOUND, TECHNICIAN_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case INVALID_TRANSITION -> HttpStatus.CONFLICT;
        };
        return problem(status, error.code.name());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, IllegalArgumentException.class,
            MethodArgumentTypeMismatchException.class})
    ProblemDetail invalid() {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_REQUEST");
    }

    @ExceptionHandler(IOException.class)
    ProblemDetail exportFailed() {
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "CSV_EXPORT_FAILED");
    }

    private ProblemDetail problem(HttpStatus status, String code) {
        ProblemDetail detail = ProblemDetail.forStatus(status);
        detail.setProperty("code", code);
        return detail;
    }
}
