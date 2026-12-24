package vn.rikkeijb.renti.identity_service.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.rikkeijb.renti.identity_service.entity.Role;

/**
 * Tin header X-User-Id, X-User-Role vì Gateway đã kiểm tra JWT và xóa header giả mạo.
 * Điều kiện: cổng của service này KHÔNG được mở ra ngoài, chỉ Gateway gọi được.
 * Header thiếu hoặc sai định dạng thì bỏ qua: request coi như chưa đăng nhập.
 */
public class GatewayUserFilter extends OncePerRequestFilter {

    public static final String USER_ID = "X-User-Id";
    public static final String USER_ROLE = "X-User-Role";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String id = request.getHeader(USER_ID);
        String role = request.getHeader(USER_ROLE);
        if (id != null && role != null) {
            try {
                CurrentUser user = new CurrentUser(Long.parseLong(id), Role.valueOf(role));
                var authentication = UsernamePasswordAuthenticationToken.authenticated(
                        user, null, List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name())));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (IllegalArgumentException ignored) {
                // Long.parseLong (NumberFormatException) hoặc Role.valueOf sai: bỏ qua
            }
        }
        chain.doFilter(request, response);
    }
}