package com.ng.loan.common;

import com.ng.loan.application.ApplicationNotFoundException;
import com.ng.loan.application.InvalidApplicationException;
import com.ng.loan.application.InvalidStatusTransitionException;
import com.ng.loan.application.NotAssignedOfficerException;
import com.ng.loan.application.ScheduleNotAvailableException;
import com.ng.loan.auth.EmailAlreadyUsedException;
import com.ng.loan.auth.InvalidCredentialsException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.put(error.getField(), error.getDefaultMessage());
        }
        return errors;
    }

    @ExceptionHandler(InvalidApplicationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleInvalidApplication(InvalidApplicationException ex) {
        return Map.of("message", ex.getMessage());
    }

    @ExceptionHandler({EmailAlreadyUsedException.class, InvalidStatusTransitionException.class,
            ScheduleNotAvailableException.class})
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> handleConflict(RuntimeException ex) {
        return Map.of("message", ex.getMessage());
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Map<String, String> handleInvalidCredentials(InvalidCredentialsException ex) {
        return Map.of("message", ex.getMessage());
    }

    @ExceptionHandler(ApplicationNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> handleNotFound(ApplicationNotFoundException ex) {
        return Map.of("message", ex.getMessage());
    }

    @ExceptionHandler(NotAssignedOfficerException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Map<String, String> handleNotAssigned(NotAssignedOfficerException ex) {
        return Map.of("message", ex.getMessage());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> handleConcurrentUpdate(ObjectOptimisticLockingFailureException ex) {
        return Map.of("message", "This application was changed by someone else. Please reload and try again.");
    }
}
