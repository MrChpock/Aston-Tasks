package org.example.userservice.exception;

public record ErrorResponse(int status, String message) {
}