package com.tokooos.shared.presentation.auth;

import com.tokooos.shared.application.actor.CurrentActor;
import com.tokooos.shared.presentation.http.CorrelationId;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Answers who is behind the operation, for a request and for a job alike.
 *
 * <p>
 * One implementation rather than two, because a bean cannot be chosen per
 * call. Asked outside a request it answers the way a scheduled job needs,
 * which is also the truth: nobody asked, and nothing is permitted.
 */
@Component
public class SecurityContextActor implements CurrentActor {

    /**
     * What marks an authority as a role rather than a capability.
     */
    private static final String ROLE_PREFIX = "ROLE_";

    /**
     * Returns the member the operation is being carried out for.
     *
     * @return the member, or empty when nobody is signed in
     */
    @Override
    public Optional<UUID> memberId() {
        return signedIn().map(Authentication::getName).flatMap(SecurityContextActor::asIdentifier);
    }

    /**
     * Returns the roles the caller holds.
     *
     * @return the role names, without the prefix the framework adds
     */
    @Override
    public Set<String> roles() {
        return authorities()
                .filter(authority -> authority.startsWith(ROLE_PREFIX))
                .map(authority -> authority.substring(ROLE_PREFIX.length()))
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Returns every capability the caller holds.
     *
     * @return the permission names
     */
    @Override
    public Set<String> permissions() {
        return authorities()
                .filter(authority -> !authority.startsWith(ROLE_PREFIX))
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Reports whether the caller holds a named capability.
     *
     * @param permission the capability being checked
     * @return true when the caller holds it
     */
    @Override
    public boolean hasPermission(String permission) {
        return permissions().contains(permission);
    }

    /**
     * Reports whether the caller proved who they are.
     *
     * @return true when a valid credential was presented
     */
    @Override
    public boolean isAuthenticated() {
        return signedIn().isPresent();
    }

    /**
     * Reports whether a request is in flight at all.
     *
     * <p>
     * This is the whole difference between a visitor who has not signed in
     * and work nobody asked for. Both lack a member, and an incident turns
     * on telling them apart.
     *
     * <p>
     * Answered from the reference every request is tagged with rather than
     * from the request itself, because the container reuses its request
     * objects and work that outlives a response would read the next caller's.
     *
     * @return true when the operation came from a request
     */
    @Override
    public boolean hasRequestContext() {
        return CorrelationId.current() != null;
    }

    /**
     * Returns the authentication, when somebody actually signed in.
     *
     * <p>
     * The framework fills the context with an anonymous token rather than
     * leaving it empty, so presence alone proves nothing.
     *
     * @return the authentication, or empty when nobody signed in
     */
    private static Optional<Authentication> signedIn() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }

        return authentication.isAuthenticated() ? Optional.of(authentication) : Optional.empty();
    }

    /**
     * Returns the authorities the caller holds, as text.
     *
     * @return the authority names
     */
    private static Stream<String> authorities() {
        return signedIn()
                .stream()
                .flatMap(authentication -> authentication.getAuthorities().stream())
                .map(GrantedAuthority::getAuthority);
    }

    /**
     * Reads a member identifier, when the name is one.
     *
     * @param name what the authentication is named by
     * @return the identifier, or empty when the name is not one
     */
    private static Optional<UUID> asIdentifier(String name) {
        try {
            return Optional.of(UUID.fromString(name));
        } catch (IllegalArgumentException notAnIdentifier) {
            return Optional.empty();
        }
    }
}
