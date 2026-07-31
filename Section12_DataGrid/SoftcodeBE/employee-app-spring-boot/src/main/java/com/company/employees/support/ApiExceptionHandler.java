package com.company.employees.support;

import org.springframework.http.*;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;
import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;

@RestControllerAdvice
public class ApiExceptionHandler {
 @ExceptionHandler(NotFoundException.class) ProblemDetail notFound(NotFoundException e){return problem(HttpStatus.NOT_FOUND,e.getMessage());}
 @ExceptionHandler(ConflictException.class) ProblemDetail conflict(ConflictException e){return problem(HttpStatus.CONFLICT,e.getMessage());}
 @ExceptionHandler({BadRequestException.class,IllegalArgumentException.class}) ProblemDetail badRequest(RuntimeException e){return problem(HttpStatus.BAD_REQUEST,e.getMessage());}
 @ExceptionHandler(ObjectOptimisticLockingFailureException.class) ProblemDetail concurrent(){return problem(HttpStatus.CONFLICT,"The employee was modified by another request. Reload and retry.");}
 @ExceptionHandler(MethodArgumentNotValidException.class) ProblemDetail validation(MethodArgumentNotValidException e){
   var p=problem(HttpStatus.BAD_REQUEST,"Request validation failed"); var errors=new LinkedHashMap<String,String>();
   e.getBindingResult().getFieldErrors().forEach(x->errors.putIfAbsent(x.getField(),x.getDefaultMessage())); p.setProperty("errors",errors); return p;
 }
 private ProblemDetail problem(HttpStatus status,String detail){var p=ProblemDetail.forStatusAndDetail(status,detail);p.setTitle(status.getReasonPhrase());p.setType(URI.create("https://api.company.com/problems/"+status.value()));p.setProperty("timestamp",Instant.now());return p;}
}
