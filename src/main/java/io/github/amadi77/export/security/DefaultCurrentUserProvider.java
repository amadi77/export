package io.github.amadi77.export.security;

import java.lang.reflect.Method;

/**
 * Default {@link CurrentUserProvider} implementation.
 * <p>
 * Automatically reads the authenticated principal name from Spring Security's {@code SecurityContextHolder}
 * when Spring Security is on the classpath and a non-anonymous user is authenticated; otherwise falls back
 * to the configured default user ID ({@code export.default-user-id}, default {@code "system"}).
 */
public class DefaultCurrentUserProvider implements CurrentUserProvider {

    private final String defaultUserId;
    private final Method getContextMethod;

    public DefaultCurrentUserProvider(String defaultUserId) {
        this.defaultUserId = (defaultUserId == null || defaultUserId.isBlank()) ? "system" : defaultUserId;
        this.getContextMethod = resolveSecurityContextHolderMethod();
    }

    @Override
    public String getCurrentUserId() {
        String principal = resolveSpringSecurityPrincipal();
        return (principal != null && !principal.isBlank()) ? principal : defaultUserId;
    }

    private String resolveSpringSecurityPrincipal() {
        if (getContextMethod == null) {
            return null;
        }
        try {
            Object context = getContextMethod.invoke(null);
            if (context == null) {
                return null;
            }
            Object authentication = context.getClass().getMethod("getAuthentication").invoke(context);
            if (authentication == null) {
                return null;
            }
            Boolean authenticated = (Boolean) authentication.getClass().getMethod("isAuthenticated").invoke(authentication);
            if (!Boolean.TRUE.equals(authenticated)) {
                return null;
            }
            Object nameObj = authentication.getClass().getMethod("getName").invoke(authentication);
            if (nameObj == null) {
                return null;
            }
            String name = nameObj.toString();
            return "anonymousUser".equals(name) ? null : name;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static Method resolveSecurityContextHolderMethod() {
        try {
            Class<?> holderClass = Class.forName("org.springframework.security.core.context.SecurityContextHolder");
            return holderClass.getMethod("getContext");
        } catch (Exception ignored) {
            return null;
        }
    }
}
