package io.github.amadi77.export.security;

/**
 * Provides the identifier of the user who initiated or downloads an export.
 * <p>
 * Declare your own Spring bean implementing {@code CurrentUserProvider} to customize user resolution.
 */
public interface CurrentUserProvider {
    String getCurrentUserId();
}
