package vn.rikkeijb.renti.common.security;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

/** 401, 403 cùng dạng ApiResponse của các service, giống thông báo của Gateway */
public final class JsonSecurityErrors {

    private JsonSecurityErrors() {
    }

    public static AuthenticationEntryPoint unauthorized() {
        return (request, response, ex) -> write(response, 401, "UNAUTHORIZED", "Bạn cần đăng nhập để tiếp tục");
    }

    public static AccessDeniedHandler forbidden() {
        return (request, response, ex) -> write(response, 403, "FORBIDDEN", "Bạn không có quyền thực hiện thao tác này");
    }

    private static void write(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"success\":false,\"code\":\"" + code + "\",\"message\":\"" + message + "\"}");
    }
}