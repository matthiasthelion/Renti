package vn.rikkeijb.renti.gateway.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Các service tin header X-User-Id, X-User-Role, nên Gateway là nơi duy nhất được đặt chúng:
 * xóa mọi header X-User-* client tự gửi, rồi gắn giá trị lấy từ JWT đã kiểm tra chữ ký.
 */
public class UserHeadersFilter extends OncePerRequestFilter {

    public static final String USER_ID = "X-User-Id";
    public static final String USER_ROLE = "X-User-Role";
    private static final String USER_HEADER_PREFIX = "x-user-";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Map<String, String> trusted = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken authentication) {
            trusted.put(USER_ID, authentication.getToken().getSubject());
            String role = authentication.getToken().getClaimAsString("role");
            if (role != null) {
                trusted.put(USER_ROLE, role);
            }
        }
        chain.doFilter(new TrustedUserHeadersRequest(request, trusted), response);
    }

    private static boolean isUserHeader(String name) {
        return name != null && name.toLowerCase(Locale.ROOT).startsWith(USER_HEADER_PREFIX);
    }

    private static final class TrustedUserHeadersRequest extends HttpServletRequestWrapper {

        private final Map<String, String> trusted;

        TrustedUserHeadersRequest(HttpServletRequest request, Map<String, String> trusted) {
            super(request);
            this.trusted = trusted;
        }

        @Override
        public String getHeader(String name) {
            return isUserHeader(name) ? trusted.get(name) : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (!isUserHeader(name)) {
                return super.getHeaders(name);
            }
            String value = trusted.get(name);
            return value == null ? Collections.emptyEnumeration() : Collections.enumeration(List.of(value));
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            Set<String> names = new LinkedHashSet<>();
            for (String name : Collections.list(super.getHeaderNames())) {
                if (!isUserHeader(name)) {
                    names.add(name);
                }
            }
            names.addAll(trusted.keySet());
            return Collections.enumeration(names);
        }
    }
}