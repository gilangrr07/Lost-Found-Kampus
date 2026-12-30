package com.codeid.lostfoundkampus.utils;

import java.io.IOException;

public class SupabaseException extends IOException {
    public final int status;
    public final String errorCode;

    public SupabaseException(int status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }
}