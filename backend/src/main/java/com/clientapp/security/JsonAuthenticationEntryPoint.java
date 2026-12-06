package com.clientapp.security;

import com.clientapp.exception.ProblemWriter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/** Returns a JSON 401 (not a redirect) when the session is missing or expired. */
@Component
public class JsonAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ProblemWriter problemWriter;

    public JsonAuthenticationEntryPoint(ProblemWriter problemWriter) {
        this.problemWriter = problemWriter;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        problemWriter.write(response, HttpStatus.UNAUTHORIZED, "Not signed in",
                "Your session is missing or has expired. Please sign in.");
    }
}
