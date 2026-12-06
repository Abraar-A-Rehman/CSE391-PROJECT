package com.clientapp.security;

import com.clientapp.exception.ProblemWriter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;

@Component
public class JsonAccessDeniedHandler implements AccessDeniedHandler {

    private final ProblemWriter problemWriter;

    public JsonAccessDeniedHandler(ProblemWriter problemWriter) {
        this.problemWriter = problemWriter;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException ex) throws IOException {
        if (ex instanceof CsrfException) {
            problemWriter.write(response, HttpStatus.FORBIDDEN, "Invalid CSRF token",
                    "The request is missing a valid CSRF token. Reload the page and try again.");
            return;
        }
        problemWriter.write(response, HttpStatus.FORBIDDEN, "Forbidden",
                "You do not have permission to perform this action.");
    }
}
