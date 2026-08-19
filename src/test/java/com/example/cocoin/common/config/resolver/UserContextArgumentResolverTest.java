package com.example.cocoin.common.config.resolver;

import org.example.database.database.auth.context.UserContext;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;

import static org.assertj.core.api.Assertions.assertThat;

class UserContextArgumentResolverTest {
    private final UserContextArgumentResolver resolver = new UserContextArgumentResolver();

    @Test
    void resolvesUserContextFromInternalHeaders() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(UserContext.HEADER_USER_ID, "7");
        request.addHeader(UserContext.HEADER_EMAIL, "user@example.com");
        request.addHeader(UserContext.HEADER_ROLES, "ROLE_USER, ROLE_ADMIN");

        UserContext userContext = (UserContext) resolver.resolveArgument(null, null, new ServletWebRequest(request), null);

        assertThat(userContext.getUserId()).isEqualTo(7L);
        assertThat(userContext.getEmail()).isEqualTo("user@example.com");
        assertThat(userContext.getRoles()).containsExactly("ROLE_USER", "ROLE_ADMIN");
    }
}
