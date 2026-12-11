package com.tokooos.shared.presentation.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.tokooos.testsupport.GraphQlProbe;
import com.tokooos.testsupport.WebIntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Proves a level is actually applied to a field, not merely declared on one.
 *
 * <p>
 * The aspect is correct in isolation, which proves nothing about whether it
 * runs: the framework invokes a resolver through machinery of its own, and an
 * aspect that never fires fails open. A field that answers a visitor it was
 * marked against is the failure this exists to catch, and it looks exactly
 * like the field working.
 *
 * <p>
 * Only the refusals can be driven from here. Signing a caller in needs a
 * credential, which arrives with the identity module.
 */
class AuthorisationIT extends WebIntegrationTestBase {

    /**
     * Where the running application is listening.
     */
    @LocalServerPort
    private int port;

    /**
     * Confirms a field marked for members refuses a visitor.
     */
    @Test
    void refusesAVisitorAtAFieldMarkedForMembers() {
        assertThat(codeFor("membersOnly")).isEqualTo("AuthenticationException");
    }

    /**
     * Confirms a field marked for a role refuses a visitor the same way.
     *
     * <p>
     * Challenged rather than forbidden, because a visitor might hold the
     * role once they sign in, and telling them it is forbidden would be
     * both wrong and a hint about who does hold it.
     */
    @Test
    void refusesAVisitorAtAFieldMarkedForARole() {
        assertThat(codeFor("editorsOnly")).isEqualTo("AuthenticationException");
    }

    /**
     * Confirms a field with no level still answers anyone.
     */
    @Test
    void answersAnyoneAtAFieldWithNoLevel() {
        assertThat(JsonPath.parse(GraphQlProbe.field(port, "fine").body()).read("$.data.fine", String.class))
                .isEqualTo("ok");
    }

    /**
     * Reads the code a field's refusal arrived under.
     *
     * @param field the field to ask for
     * @return the error code
     */
    private String codeFor(String field) {
        return JsonPath.parse(GraphQlProbe.field(port, field).body()).read("$.errors[0].extensions.code", String.class);
    }
}
