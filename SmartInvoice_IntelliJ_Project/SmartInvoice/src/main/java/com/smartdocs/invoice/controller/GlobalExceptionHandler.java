package com.smartdocs.invoice.controller;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/**
 * A simple fallback so an unexpected server-side error is shown as a page,
 * rather than exposing a Java stack trace to the clerk.
 */
@ControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(Exception.class)
    public String handleException(Exception exception, Model model) {
        model.addAttribute("message", exception.getMessage() == null
                ? "An unexpected error occurred." : exception.getMessage());
        return "error";
    }
}
