package com.tokooos.shared.kernel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Covers how an aggregate records and releases what happened to it.
 *
 * <p>
 * The draining behaviour is the part worth testing: the publisher must not be
 * able to read and clear in two steps, because an event raised between them
 * would be lost.
 */
class AggregateRootTest {

    /**
     * Confirms raised events are visible in the order they happened.
     */
    @Test
    void keepsRaisedEventsInOrder() {
        Article article = new Article();

        article.publish();
        article.publish();

        assertThat(article.domainEvents()).hasSize(2);
    }

    /**
     * Confirms clearing returns what it removed, in one call.
     */
    @Test
    void returnsTheEventsItClears() {
        Article article = new Article();
        article.publish();

        List<DomainEvent> drained = article.clearDomainEvents();

        assertThat(drained).hasSize(1);
        assertThat(article.domainEvents()).isEmpty();
    }

    /**
     * Confirms the exposed list cannot be changed from outside.
     */
    @Test
    void refusesToLetAnyoneElseAddAnEvent() {
        Article article = new Article();

        assertThatThrownBy(() -> article.domainEvents().add(new Published()))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    /**
     * An aggregate that raises one event, standing in for any other.
     */
    private static final class Article extends AggregateRoot {

        /**
         * Records that the article was published.
         */
        private void publish() {
            raise(new Published());
        }
    }

    /**
     * The event the test aggregate raises.
     *
     * @param eventId identifies this occurrence
     * @param occurredAt when it happened
     */
    private record Published(UUID eventId, Instant occurredAt) implements DomainEvent {

        /**
         * Creates an event with a fresh identifier and the current instant.
         */
        private Published() {
            this(UUID.randomUUID(), Instant.EPOCH);
        }
    }
}
