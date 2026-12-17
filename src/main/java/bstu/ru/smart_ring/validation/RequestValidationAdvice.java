package bstu.ru.smart_ring.validation;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class RequestValidationAdvice {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalidRequest(MethodArgumentNotValidException exception) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (var error : exception.getBindingResult().getFieldErrors()) {
            if ("NotBlank".equals(error.getCode()) || "NotNull".equals(error.getCode())) {
                fields.put(error.getField(), error.getDefaultMessage());
            } else {
                fields.putIfAbsent(error.getField(), error.getDefaultMessage());
            }
        }
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Проверьте введённые данные");
        problem.setProperty("fields", fields);
        return problem;
    }
}
