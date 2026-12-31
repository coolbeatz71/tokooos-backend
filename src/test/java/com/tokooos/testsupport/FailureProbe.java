package com.tokooos.testsupport;

import com.tokooos.shared.application.failure.AuthenticationException;
import com.tokooos.shared.application.failure.AuthorizationException;
import com.tokooos.shared.application.failure.BadRequestException;
import com.tokooos.shared.application.failure.ConflictException;
import com.tokooos.shared.application.failure.InternalServerException;
import com.tokooos.shared.application.failure.NotFoundException;
import com.tokooos.shared.application.failure.RateLimitExceededException;
import com.tokooos.shared.application.paging.Cursor;
import com.tokooos.shared.application.paging.CursorPage;
import com.tokooos.shared.domain.Specification;
import com.tokooos.shared.kernel.rule.DomainRuleException;
import com.tokooos.shared.presentation.auth.RequiresAuthentication;
import com.tokooos.shared.presentation.auth.RequiresRole;
import com.tokooos.shared.presentation.graphql.Connection;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/**
 * One field per kind of failure, so each can be provoked for real.
 *
 * <p>
 * A client is told what it is told by the edge, not by a unit under test, so
 * the only honest way to see it is to ask for something and read the answer.
 */
@Controller
public class FailureProbe {

    /**
     * Writes the rows that provoke a refusal from the database itself.
     */
    private final AuditProbeRepository probes;

    /**
     * The one thing validation is applied to, so a refusal can be provoked.
     */
    private final ProbeCommandHandler handler;

    /**
     * Creates the probe over the repository it writes through.
     *
     * @param probes where the duplicate is written
     * @param handler what validation is applied to
     */
    public FailureProbe(AuditProbeRepository probes, ProbeCommandHandler handler) {
        this.probes = probes;
        this.handler = handler;
    }

    /**
     * Throws a miss.
     *
     * @return never returns
     */
    @QueryMapping
    public String missing() {
        throw new NotFoundException("Member", UUID.fromString("00000000-0000-0000-0000-00000000beef"));
    }

    /**
     * Throws a conflict.
     *
     * @return never returns
     */
    @QueryMapping
    public String conflicting() {
        throw new ConflictException("email_unique", "That address is already in use.");
    }

    /**
     * Throws a refused input.
     *
     * @return never returns
     */
    @QueryMapping
    public String badInput() {
        throw new BadRequestException("cursor", "That page marker cannot be read.");
    }

    /**
     * Throws a failed credential.
     *
     * @return never returns
     */
    @QueryMapping
    public String unauthenticated() {
        throw new AuthenticationException("Those details do not match.");
    }

    /**
     * Throws a refusal to allow.
     *
     * @return never returns
     */
    @QueryMapping
    public String forbidden() {
        throw new AuthorizationException("Editors only.");
    }

    /**
     * Throws a drained bucket.
     *
     * @return never returns
     */
    @QueryMapping
    public String throttled() {
        throw new RateLimitExceededException("sign-in", Duration.ofSeconds(30));
    }

    /**
     * Throws a rule refusing.
     *
     * @return never returns
     */
    @QueryMapping
    public String ruleRefused() {
        throw new DomainRuleException("example.rule.refused", "ada@example.test");
    }

    /**
     * Throws something nobody classified, carrying a message a log would want.
     *
     * @return never returns
     */
    @QueryMapping
    public String unclassified() {
        throw new IllegalStateException("column members.secret_column does not exist");
    }

    /**
     * Writes a value the database already holds, and lets it refuse.
     *
     * <p>
     * Nothing is caught here on purpose. The refusal is raised when the work
     * is written, which is after this returns, and what a client is told
     * about it is decided at the edge.
     *
     * @return never returns
     */
    @QueryMapping
    public String duplicating() {
        probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), "taken-twice"));
        probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), "taken-twice"));

        return "never";
    }

    /**
     * Writes a row and answers with who the listener recorded against it.
     *
     * <p>
     * Nothing here says who the caller is. Whatever comes back was decided
     * by the actor and the auditing listener between them, which is the only
     * way to see what a real request is recorded as.
     *
     * @return the actor the row was attributed to
     */
    @QueryMapping
    public String recording() {
        AuditProbe written = probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), UUID.randomUUID().toString()));

        return written.createdBy();
    }

    /**
     * Answers only a member, so the level can be asked for without one.
     *
     * @return never returns for a visitor
     */
    @QueryMapping
    @RequiresAuthentication
    public String membersOnly() {
        return "members only";
    }

    /**
     * Answers only a named role, so the level can be asked for without it.
     *
     * @return never returns for a visitor
     */
    @QueryMapping
    @RequiresRole("EDITOR")
    public String editorsOnly() {
        return "editors only";
    }

    /**
     * Fails with a miss nothing structured, worded where it was raised.
     *
     * @return never
     */
    @QueryMapping
    public String missingUnstructured() {
        throw new NotFoundException("That page no longer exists.");
    }

    /**
     * Answers with a page of rows, in the shape every list takes.
     *
     * @param size how many rows to ask for
     * @param after the marker the client is continuing from, if any
     * @return the page
     */
    @QueryMapping
    public Connection<String> probePage(@Argument int size, @Argument String after) {
        for (int index = 0; index < 3; index++) {
            probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), "page-" + UUID.randomUUID()));
        }

        CursorPage<AuditProbe> page = probes.pageAfter(everything(), after == null ? null : Cursor.of(after), size);

        return Connection.from(page, AuditProbe::label, probe -> Cursor.pointingAt(probe).encoded());
    }

    /**
     * Accepts every row, so the page is about paging and nothing else.
     *
     * @return a rule that refuses nothing
     */
    private static Specification<AuditProbe> everything() {
        return new Specification<>() {

            @Override
            public Predicate toPredicate(Root<AuditProbe> root, CriteriaQuery<?> query, CriteriaBuilder builder) {
                return builder.conjunction();
            }

            @Override
            public boolean isSatisfiedBy(AuditProbe candidate) {
                return true;
            }
        };
    }

    /**
     * Hands a label to a handler and lets the validator refuse it.
     *
     * <p>
     * Nothing is checked here. Whatever comes back was decided by the
     * validator, which is the only thing that sees the command before the
     * handler does.
     *
     * @param label the value to put through the validator
     * @return the label, when the validator accepts it
     */
    @QueryMapping
    public String validating(@Argument String label) {
        return handler.handle(new ProbeCommand(label));
    }

    /**
     * Answers without failing, so a success can be told from a failure.
     *
     * @return a value
     */
    @QueryMapping
    public String fine() {
        return "ok";
    }

    /**
     * Answers with whatever identifier it was sent, so the inbound form can be read.
     *
     * <p>
     * The half of the wire contract a serialising field cannot reach: what a
     * client sends has to be read back into the type the server expects, and
     * a field that only writes never exercises it.
     *
     * @param id the identifier the client sent
     * @return the same identifier
     */
    @QueryMapping
    public UUID echoIdentifier(@Argument UUID id) {
        return id;
    }

    /**
     * Answers with whatever moment it was sent, so the inbound form can be read.
     *
     * @param at the moment the client sent
     * @return the same moment
     */
    @QueryMapping
    public Instant echoMoment(@Argument Instant at) {
        return at;
    }

    /**
     * Answers with whatever date it was sent, so the inbound form can be read.
     *
     * @param on the date the client sent
     * @return the same date
     */
    @QueryMapping
    public LocalDate echoDay(@Argument LocalDate on) {
        return on;
    }

    /**
     * Fails in a way the application names itself, rather than one it did not expect.
     *
     * @return never
     */
    @QueryMapping
    public String breaking() {
        throw new InternalServerException("the probe broke deliberately");
    }

    /**
     * Answers with an identifier, so its wire form can be read.
     *
     * @return a known identifier
     */
    @QueryMapping
    public UUID identifier() {
        return UUID.fromString("3f2504e0-4f89-41d3-9a0c-0305e82c3301");
    }

    /**
     * Answers with a moment, so its wire form can be read.
     *
     * @return a known moment
     */
    @QueryMapping
    public Instant moment() {
        return Instant.parse("2026-03-04T05:06:07Z");
    }

    /**
     * Answers with a calendar date, so its wire form can be read.
     *
     * @return a known date
     */
    @QueryMapping
    public LocalDate day() {
        return LocalDate.parse("2026-03-04");
    }

    /**
     * Answers with something that nests without end, so depth can be asked for.
     *
     * @return a node whose child is itself
     */
    @QueryMapping
    public Node root() {
        return new Node("root");
    }

    /**
     * Something that always has a child, however far down a query goes.
     *
     * @param name what to call this one
     */
    public record Node(String name) {

        /**
         * Returns another of the same, so nesting never runs out.
         *
         * @return the next one down
         */
        public Node child() {
            return new Node(name + ".child");
        }
    }
}
