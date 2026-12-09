package com.tokooos.shared.kernel.rule;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Covers the failure an aggregate raises when a member of it is missing.
 *
 * <p>
 * This is the kernel's own miss, raised inside the domain, and it is
 * deliberately not the application's not found failure: the edge decides what
 * a missing aggregate means to a client, and the domain does not get a say.
 */
class AggregateNotFoundExceptionTest {

    /**
     * Confirms the message names the type and the identity that missed.
     */
    @Test
    void namesTheTypeAndTheIdentityThatMissed() {
        UUID id = UUID.fromString("00000000-0000-0000-0000-000000000002");

        assertThat(new AggregateNotFoundException(Article.class, id))
                .hasMessage("Article 00000000-0000-0000-0000-000000000002 does not exist.");
    }

    /**
     * Confirms the type is carried by its short name, never its package.
     */
    @Test
    void carriesTheTypeByItsShortName() {
        assertThat(new AggregateNotFoundException(Article.class, UUID.randomUUID()).aggregate()).isEqualTo("Article");
    }

    /**
     * Confirms the identity is carried for whoever handles the failure.
     */
    @Test
    void carriesTheIdentityThatMissed() {
        UUID id = UUID.randomUUID();

        assertThat(new AggregateNotFoundException(Article.class, id).id()).isEqualTo(id);
    }

    /**
     * An aggregate, standing in for any the product will hold.
     */
    private static final class Article {
    }
}
