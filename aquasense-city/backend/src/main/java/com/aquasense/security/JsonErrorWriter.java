package com.aquasense.security;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Writes the same JSON error shape as GlobalExceptionHandler, for errors raised inside the security filters. */
public final class JsonErrorWriter {

    private JsonErrorWriter() { }

    public static void write(HttpServletResponse response, int status, String code, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"type\":\"about:blank\",\"status\":" + status
                + ",\"detail\":\"" + escape(message) + "\",\"code\":\"" + escape(code) + "\"}");
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
