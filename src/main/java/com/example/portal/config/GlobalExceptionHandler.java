package com.example.portal.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/**
 * Logs server-side failures (PDF generation, database) with their stack trace to error.log
 * and shows the friendly error page. Only these types are handled here so that normal
 * Spring MVC errors (400, 404, 405 ...) keep their proper status codes.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({IllegalStateException.class, DataAccessException.class})
    public String handleServerError(Exception e,
                                    HttpServletRequest request,
                                    HttpServletResponse response,
                                    Model model) {
        log.error("Unhandled error on {} {}", request.getMethod(), request.getRequestURI(), e);
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        model.addAttribute("status", 500);
        model.addAttribute("error", "Internal Server Error");
        model.addAttribute("path", request.getRequestURI());
        return "error";
    }
}
