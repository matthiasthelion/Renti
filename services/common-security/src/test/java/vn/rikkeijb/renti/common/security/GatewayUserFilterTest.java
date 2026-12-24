package vn.rikkeijb.renti.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

class GatewayUserFilterTest {

    private final GatewayUserFilter filter = new GatewayUserFilter();

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void validHeadersBecomeCurrentUser() throws Exception {
        Authentication auth = run("739847298374982", "LANDLORD");

        assertThat(auth).isNotNull();
        assertThat(auth.getPrincipal()).isEqualTo(new CurrentUser(739847298374982L, UserRole.LANDLORD));
        assertThat(auth.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_LANDLORD");
    }

    @Test
    void missingHeadersStayAnonymous() throws Exception {
        assertThat(run(null, null)).isNull();
        assertThat(run("1", null)).isNull();
    }

    @Test
    void malformedUserIdStaysAnonymous() throws Exception {
        assertThat(run("abc", "TENANT")).isNull();
    }

    @Test
    void unknownRoleStaysAnonymous() throws Exception {
        assertThat(run("1", "SUPERADMIN")).isNull();
        assertThat(run("1", "tenant")).isNull();
    }

    private Authentication run(String userId, String role) throws Exception {
        SecurityContextHolder.clearContext();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/me/contracts");
        if (userId != null) request.addHeader(GatewayUserFilter.USER_ID, userId);
        if (role != null) request.addHeader(GatewayUserFilter.USER_ROLE, role);
        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        return SecurityContextHolder.getContext().getAuthentication();
    }
}