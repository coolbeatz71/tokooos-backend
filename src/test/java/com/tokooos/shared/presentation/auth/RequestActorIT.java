package com.tokooos.shared.presentation.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.tokooos.shared.kernel.AuditActor;
import com.tokooos.testsupport.GraphQlProbe;
import com.tokooos.testsupport.WebIntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Proves a real request is recorded as a visitor, not as the system.
 *
 * <p>
 * Both lack a member, so nothing but the request itself separates them, and
 * until something served a request there was no way to see the difference.
 * An incident turns on it: one says a stranger did this, the other says
 * nobody did and it happened anyway.
 */
class RequestActorIT extends WebIntegrationTestBase {

    /**
     * Where the running application is listening.
     */
    @LocalServerPort
    private int port;

    /**
     * Confirms a request with no credential is recorded as a visitor.
     */
    @Test
    void recordsARequestWithNoCredentialAsAVisitor() {
        String recorded = JsonPath
                .parse(GraphQlProbe.field(port, "recording").body())
                .read("$.data.recording", String.class);

        assertThat(recorded).isEqualTo(AuditActor.ANONYMOUS.name());
    }
}
