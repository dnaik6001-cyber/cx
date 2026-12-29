package com.finpilot.auth.exception;

public class InvalidActionTokenException extends RuntimeException {

    public InvalidActionTokenException() {
        super("The action token is invalid or expired");
    }
}
