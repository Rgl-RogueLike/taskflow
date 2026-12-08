package com.github.rglroguelike.taskflow.common;

public record ApiError(int status, String error, String message) {
}
