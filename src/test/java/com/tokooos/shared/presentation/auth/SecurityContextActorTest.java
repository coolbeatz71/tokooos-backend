package com.tokooos.shared.presentation.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Covers what the actor reports for each kind of caller.
 *
 * <p>
 * The three cases below read almost alike and mean entirely different things:
 * nobody at all, a visitor the framework filled in, and somebody who actually
 * signed in. Confusing the middle one for the last is how an anonymous caller
 * ends up holding a capability.
 */
class SecurityContextActorTest {

    /**
     * The actor under test.
     */
    private final SecurityContextActor actor = new SecurityContextActor();

    /**
     * Clears the context, which is held on the thread and outlives a test.
     */
    @AfterEach
    void forgetTheCaller() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Confirms an empty context is nobody, not somebody unnamed.
     */
    @Test
    void reportsNobodyWhenNothingSignedIn() {
        assertThat(actor.isAuthenticated()).isFalse();
        assertThat(actor.memberId()).isEmpty();
        assertThat(actor.roles()).isEmpty();
        assertThat(actor.permissions()).isEmpty();
    }

    /**
     * Confirms the token the framework fills in is not read as a caller.
     *
     * <p>
     * Spring puts an anonymous token in the context rather than leaving it
     * empty, so presence alone proves nothing. Treating it as signed in
     * would make every visitor authenticated.
     */
    @Test
    void refusesToReadTheFrameworksOwnTokenAsACaller() {
        SecurityContextHolder
                .getContext()
                .setAuthentication(new AnonymousAuthenticationToken(
                        "key",
                        "anonymous",
                        List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));

        assertThat(actor.isAuthenticated()).isFalse();
        assertThat(actor.roles()).isEmpty();
    }

    /**
     * Confirms a signed in caller is read, with roles and capabilities apart.
     *
     * <p>
     * Both arrive as authorities in one list. Keeping them apart is what lets
     * a decision ask about a capability rather than a role name, which is a
     * bundle that gets renamed and split.
     */
    @Test
    void keepsRolesAndCapabilitiesApart() {
        UUID member = UUID.randomUUID();
        signIn(member.toString(), "ROLE_EDITOR", "content.publish");

        assertThat(actor.isAuthenticated()).isTrue();
        assertThat(actor.memberId()).contains(member);
        assertThat(actor.roles()).containsExactly("EDITOR");
        assertThat(actor.permissions()).containsExactly("content.publish");
        assertThat(actor.hasPermission("content.publish")).isTrue();
        assertThat(actor.hasPermission("content.withdraw")).isFalse();
    }

    /**
     * Confirms a caller named by something other than an identifier is tolerated.
     *
     * <p>
     * A machine caller or a test may be named by anything. It is still
     * authenticated; it simply is not a member, which is a normal answer.
     */
    @Test
    void toleratesACallerThatIsNotAMember() {
        signIn("a-service", "ROLE_SERVICE");

        assertThat(actor.isAuthenticated()).isTrue();
        assertThat(actor.memberId()).isEmpty();
    }

    /**
     * Confirms nothing outside a request is mistaken for one.
     */
    @Test
    void reportsNoRequestWhenNothingIsBeingServed() {
        assertThat(actor.hasRequestContext()).isFalse();
    }

    /**
     * Signs a caller in with the authorities given.
     *
     * @param name what the caller is named by
     * @param authorities the roles and capabilities it holds
     */
    private static void signIn(String name, String... authorities) {
        SecurityContextHolder
                .getContext()
                .setAuthentication(UsernamePasswordAuthenticationToken
                        .authenticated(name,
                                null,
                                List.of(authorities).stream().map(SimpleGrantedAuthority::new).toList()));
    }
}
