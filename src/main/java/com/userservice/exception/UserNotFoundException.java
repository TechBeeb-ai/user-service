package com.userservice.exception;

public class UserNotFoundException extends Exception {

    private final long userId;

    public UserNotFoundException(long userId) {
        super("User not found with id: " + userId);
        this.userId = userId;
    }

    public UserNotFoundException(long userId, String message) {
        super(message);
        this.userId = userId;
    }

    public UserNotFoundException(long userId, String message, Throwable cause) {
        super(message, cause);
        this.userId = userId;
    }

    public long getUserId() {
        return userId;
    }
}