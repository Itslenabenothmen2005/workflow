package workflow.example.demo.exception;

import java.util.Map;

public record ApiErrorResponse(String message, Map<String, String> errors) {
    public ApiErrorResponse {
        errors = errors == null ? Map.of() : Map.copyOf(errors);
    }
}
