package com.tokooos.shared.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tokooos.shared.application.failure.NotFoundException;
import com.tokooos.shared.application.paging.Cursor;
import com.tokooos.shared.application.paging.CursorPage;
import com.tokooos.shared.domain.Specification;
import com.tokooos.testsupport.AuditProbe;
import com.tokooos.testsupport.AuditProbeRepository;
import com.tokooos.testsupport.IntegrationTestBase;
import com.tokooos.testsupport.MovableTime;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

/**
 * Drives the repository every module inherits, against a real database.
 *
 * <p>
 * The clock is held still throughout, which is what makes the paging cases
 * worth running: every row shares a sort key, so a page that does not break
 * ties on the identity repeats rows and loses others.
 */
@Import(MovableTime.class)
class SharedRepositoryIT extends IntegrationTestBase {

    /**
     * The repository under test, declared as both the port and the provider.
     */
    @Autowired
    private AuditProbeRepository probes;

    /**
     * Confirms the guard hands back what it found.
     */
    @Test
    void returnsTheAggregateTheGuardFound() {
        AuditProbe saved = probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), unique()));

        assertThat(probes.findByIdOrThrow(saved.id()).label()).isEqualTo(saved.label());
    }

    /**
     * Confirms a miss names the kind of thing that was missing.
     *
     * <p>
     * The subject comes from the aggregate the repository holds, so every
     * module's miss reads the same way without any module writing the message.
     */
    @Test
    void namesWhatWasMissingWhenTheGuardRefuses() {
        UUID absent = UUID.fromString("00000000-0000-0000-0000-00000000dead");

        assertThatThrownBy(() -> probes.findByIdOrThrow(absent))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Could not find AuditProbe with id: 00000000-0000-0000-0000-00000000dead");
    }

    /**
     * Confirms the existence guard refuses without reading the row.
     *
     * <p>
     * It is the guard a slice uses when the thing has to be there but is
     * never looked at, so it must refuse on the same terms as the one that
     * loads: the same failure, naming the same kind of thing.
     */
    @Test
    void refusesAnIdentityThatMatchesNoRow() {
        assertThatThrownBy(() -> probes.existsByIdOrThrow(UUID.fromString("00000000-0000-0000-0000-00000000dead")))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("AuditProbe");
    }

    /**
     * Confirms the existence guard lets a row that is there pass.
     */
    @Test
    void acceptsAnIdentityThatMatchesARow() {
        AuditProbe saved = probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), unique()));

        assertThatCode(() -> probes.existsByIdOrThrow(saved.id())).doesNotThrowAnyException();
    }

    /**
     * Confirms a rule written in the domain reaches the database.
     */
    @Test
    void runsADomainRuleAsAQuery() {
        String label = unique();
        probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), label));

        assertThat(probes.findOneMatching(labelled(label))).isPresent();
        assertThat(probes.existsMatching(labelled(label))).isTrue();
        assertThat(probes.existsMatching(labelled(unique()))).isFalse();
    }

    /**
     * Confirms every row a rule accepts comes back.
     */
    @Test
    void returnsEveryRowARuleAccepts() {
        String group = unique();
        probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), group + "-one"));
        probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), group + "-two"));

        assertThat(probes.findAllMatching(startingWith(group))).hasSize(2);
    }

    /**
     * Confirms a page declares whether another follows it.
     */
    @Test
    void declaresWhetherAnotherPageFollows() {
        String group = saveThreeSharingAMoment();

        CursorPage<AuditProbe> first = probes.pageAfter(startingWith(group), null, 2);
        CursorPage<AuditProbe> rest = probes.pageAfter(startingWith(group), Cursor.of(first.endCursor()), 2);

        assertThat(first.hasNext()).isTrue();
        assertThat(first.endCursor()).isNotNull();
        assertThat(rest.hasNext()).isFalse();
        assertThat(rest.endCursor()).isNull();
    }

    /**
     * Confirms rows sharing a sort key are neither repeated nor lost.
     *
     * <p>
     * All three rows are written at the same instant, so the sort key alone
     * cannot order them. Without the identity breaking the tie the second page
     * returns rows the first already showed, and others are never seen at all.
     */
    @Test
    void showsEveryRowExactlyOnceWhenTheyShareASortKey() {
        String group = saveThreeSharingAMoment();

        CursorPage<AuditProbe> first = probes.pageAfter(startingWith(group), null, 2);
        CursorPage<AuditProbe> rest = probes.pageAfter(startingWith(group), Cursor.of(first.endCursor()), 2);

        List<UUID> seen = Stream.concat(first.items().stream(), rest.items().stream()).map(AuditProbe::id).toList();

        assertThat(seen).hasSize(3).doesNotHaveDuplicates();
    }

    /**
     * Writes three rows that share a creation moment.
     *
     * @return the label prefix the three share
     */
    private String saveThreeSharingAMoment() {
        String group = unique();

        for (int index = 0; index < 3; index++) {
            probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), group + "-" + index));
        }

        return group;
    }

    /**
     * Builds a rule accepting the one row with this label.
     *
     * @param label the value to match
     * @return the rule
     */
    private static Specification<AuditProbe> labelled(String label) {
        return new Specification<>() {

            @Override
            public Predicate toPredicate(Root<AuditProbe> root, CriteriaQuery<?> query, CriteriaBuilder builder) {
                return builder.equal(root.get("label"), label);
            }

            @Override
            public boolean isSatisfiedBy(AuditProbe candidate) {
                return label.equals(candidate.label());
            }
        };
    }

    /**
     * Builds a rule accepting every row whose label begins with a prefix.
     *
     * @param prefix the value every matching label begins with
     * @return the rule
     */
    private static Specification<AuditProbe> startingWith(String prefix) {
        return new Specification<>() {

            @Override
            public Predicate toPredicate(Root<AuditProbe> root, CriteriaQuery<?> query, CriteriaBuilder builder) {
                return builder.like(root.get("label"), prefix + "%");
            }

            @Override
            public boolean isSatisfiedBy(AuditProbe candidate) {
                return candidate.label().startsWith(prefix);
            }
        };
    }

    /**
     * Builds a label no other row in the suite holds.
     *
     * @return a value the unique index will accept
     */
    private static String unique() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
