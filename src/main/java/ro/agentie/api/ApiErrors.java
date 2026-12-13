package ro.agentie.api;

import jakarta.validation.ConstraintViolationException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import ro.agentie.domain.shared.RegulaBusinessException;

@RestControllerAdvice(basePackages = "ro.agentie.api")
public class ApiErrors {
    @ExceptionHandler(RegulaBusinessException.class)
    ProblemDetail businessRule(RegulaBusinessException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, error.getMessage());
    }

    @ExceptionHandler({
            OptimisticLockingFailureException.class,
            PessimisticLockingFailureException.class
    })
    ProblemDetail concurrentChange() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "Datele au fost modificate simultan. Reincarcati si incercati din nou.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail constraintFailure() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "Operatia intra in conflict cu datele existente.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalidInput(MethodArgumentNotValidException error) {
        var problem =
                ProblemDetail.forStatusAndDetail(
                        HttpStatus.BAD_REQUEST, "Verificati campurile cererii.");
        problem.setProperty(
                "campuri",
                error.getBindingResult().getFieldErrors().stream()
                        .map(field -> field.getField() + ": " + field.getDefaultMessage())
                        .toList());
        return problem;
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ProblemDetail invalidDomainInput(ConstraintViolationException error) {
        var problem =
                ProblemDetail.forStatusAndDetail(
                        HttpStatus.BAD_REQUEST, "Verificati campurile cererii.");
        problem.setProperty(
                "campuri",
                error.getConstraintViolations().stream()
                        .map(field -> field.getPropertyPath() + ": " + field.getMessage())
                        .sorted()
                        .toList());
        return problem;
    }
}