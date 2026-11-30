package com.kcalgoal.common;

import com.kcalgoal.session.SessionService;
import com.kcalgoal.session.SessionUser;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** Turns "Authorization: Bearer ..." into a SessionUser for any parameter marked @CurrentUser. */
@Component
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    private static final String BEARER = "Bearer ";

    private final SessionService sessions;

    public CurrentUserArgumentResolver(SessionService sessions) {
        this.sessions = sessions;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUser.class)
                && SessionUser.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        String header = webRequest.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER)) {
            throw ApiException.unauthorized("UNAUTHORIZED", "Please log in again.");
        }
        return sessions.authenticate(header.substring(BEARER.length()).trim())
                .orElseThrow(() -> ApiException.unauthorized("UNAUTHORIZED", "Please log in again."));
    }
}
