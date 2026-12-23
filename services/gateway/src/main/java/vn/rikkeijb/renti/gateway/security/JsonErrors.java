package vn.rikkeijb.renti.gateway.security;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Trả lỗi cùng dạng ApiResponse của các service: { success: false, code, message } */
public final class JsonErrors {

    private JsonErrors() {
    }

    /** code và message là hằng số trong code, không chứa ký tự cần escape */
    public static void write(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"success\":false,\"code\":\"" + code + "\",\"message\":\"" + message + "\"}");
    }
}