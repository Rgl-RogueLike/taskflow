package com.github.rglroguelike.taskflow.auth;

public record LoginResponse(String token, String tokenType, long expiresIn) {
}
