package com.tokooos.shared.presentation.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tokooos.shared.application.actor.CurrentActor;
import com.tokooos.shared.application.failure.AuthenticationException;
import com.tokooos.shared.application.failure.AuthorizationException;
import com.tokooos.testsupport.Wording;
import java.util.Set;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.Test;

/**
 * Covers the three answers a level can give, and what each costs.
 *
 * <p>
 * The difference between the two refusals is not cosmetic. One tells a
 * caller to sign in, the other that signing in would not help, and getting
 * them the wrong way round either leaks that an account exists or sends a
 * member round a loop they cannot leave.
 */
class AuthorisationAspectTest {

    /**
     * Who is behind the request, answered differently per test.
     */
    private final CurrentActor actor = mock(CurrentActor.class);

    /**
     * The aspect under test.
     */
    private final AuthorisationAspect aspect = new AuthorisationAspect(actor, Wording.fromTheBundles());

    /**
     * The work behind the field, which must not run when the caller is refused.
     */
    private final ProceedingJoinPoint field = mock(ProceedingJoinPoint.class);

    /**
     * Confirms a visitor is told to sign in, and the work never starts.
     */
    @Test
    void tellsAVisitorToSignIn() throws Throwable {
        when(actor.isAuthenticated()).thenReturn(false);

        assertThatThrownBy(() -> aspect.requireAMember(field)).isInstanceOf(AuthenticationException.class);

        verify(field, never()).proceed();
    }

    /**
     * Confirms a member reaches the work behind the field.
     */
    @Test
    void letsAMemberThrough() throws Throwable {
        when(actor.isAuthenticated()).thenReturn(true);
        when(field.proceed()).thenReturn("done");

        assertThat(aspect.requireAMember(field)).isEqualTo("done");
    }

    /**
     * Confirms a member without the role is refused rather than challenged.
     *
     * <p>
     * They are signed in, so being asked to sign in again would send them
     * round a loop that cannot end. What they are told is that this is not
     * theirs, and not which role would have been.
     */
    @Test
    void refusesAMemberWhoDoesNotHoldTheRole() throws Throwable {
        when(actor.isAuthenticated()).thenReturn(true);
        when(actor.roles()).thenReturn(Set.of("AUTHOR"));

        assertThatThrownBy(() -> aspect.enforce(field, role("EDITOR"))).isInstanceOf(AuthorizationException.class);

        verify(field, never()).proceed();
    }

    /**
     * Confirms a visitor at a staff field is challenged, not refused.
     */
    @Test
    void challengesAVisitorAtAStaffField() throws Throwable {
        when(actor.isAuthenticated()).thenReturn(false);

        assertThatThrownBy(() -> aspect.enforce(field, role("EDITOR"))).isInstanceOf(AuthenticationException.class);

        verify(field, never()).proceed();
    }

    /**
     * Confirms the member who holds the role reaches the work.
     */
    @Test
    void letsTheRightRoleThrough() throws Throwable {
        when(actor.isAuthenticated()).thenReturn(true);
        when(actor.roles()).thenReturn(Set.of("EDITOR"));
        when(field.proceed()).thenReturn("done");

        assertThat(aspect.enforce(field, role("EDITOR"))).isEqualTo("done");
    }

    /**
     * Builds the annotation a field would carry.
     *
     * @param name the role the field declares
     * @return the annotation
     */
    private static RequiresRole role(String name) {
        return new RequiresRole() {

            @Override
            public Class<? extends java.lang.annotation.Annotation> annotationType() {
                return RequiresRole.class;
            }

            @Override
            public String value() {
                return name;
            }
        };
    }
}
