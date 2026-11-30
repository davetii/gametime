package software.daveturner.gametime.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import software.daveturner.gametime.exception.ResourceBadRequestException;
import software.daveturner.gametime.exception.ResourceConflictException;
import software.daveturner.gametime.exception.ResourceNotFoundException;
import software.daveturner.gametime.exception.ResourceUnprocessableException;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    protected ResponseEntity<Object> handleResourceNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(ResourceConflictException.class)
    protected ResponseEntity<Object> handleResourceConflict(ResourceConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }

    @ExceptionHandler(ResourceBadRequestException.class)
    protected ResponseEntity<Object> handleBadRequest(ResourceBadRequestException ex) {
        return ResponseEntity.badRequest().build();
    }

    @ExceptionHandler(ResourceUnprocessableException.class)
    protected ResponseEntity<Object> handleUnprocessable(ResourceUnprocessableException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).build();
    }
}
