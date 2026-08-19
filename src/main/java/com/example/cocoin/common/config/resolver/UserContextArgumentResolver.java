package com.example.cocoin.common.config.resolver;

import lombok.extern.slf4j.Slf4j;
import org.example.core.response.base.exception.GeneralException;
import org.example.core.response.base.vo.Code;
import org.example.database.database.auth.context.UserContext;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
public class UserContextArgumentResolver implements HandlerMethodArgumentResolver {
    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType().equals(UserContext.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer, NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        Long userId = parseUserId(webRequest.getHeader(UserContext.HEADER_USER_ID));
        String email = webRequest.getHeader(UserContext.HEADER_EMAIL);

        if (userId == null || email == null || email.isBlank()) {
            throw new GeneralException(Code.UNAUTHORIZED);
        }

        return UserContext.builder()
                .userId(userId)
                .email(email)
                .roles(parseRoles(webRequest.getHeader(UserContext.HEADER_ROLES)))
                .tenant(webRequest.getHeader(UserContext.HEADER_TENANT))
                .ip(webRequest.getHeader(UserContext.HEADER_IP))
                .build();
    }

    private Long parseUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            return null;
        }

        try {
            return Long.valueOf(userId);
        } catch (NumberFormatException e) {
            throw new GeneralException(Code.UNAUTHORIZED);
        }
    }

    private Set<String> parseRoles(String roles) {
        if (roles == null || roles.isBlank()) {
            return Set.of();
        }

        return Arrays.stream(roles.split(","))
                .map(String::trim)
                .filter(role -> !role.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
