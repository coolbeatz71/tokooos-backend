package com.tokooos.architecture;

import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.assignableTo;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.nameMatching;
import static com.tngtech.archunit.core.domain.properties.HasOwner.Predicates.With.owner;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tokooos.shared.kernel.Entity;
import com.tokooos.shared.kernel.SoftDeletable;
import jakarta.persistence.Table;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

/**
 * Holds the persistence mapping to the two rules it cannot state itself.
 *
 * <p>
 * Both rules are allowed to match nothing until the first module owns a table.
 * They are written now because each failure they prevent is silent: a row in
 * the wrong schema still reads and writes, and a hand stamped audit column
 * still looks like a record of what happened.
 */
@AnalyzeClasses(packages = "com.tokooos", importOptions = ImportOption.DoNotIncludeTests.class)
class PersistenceArchitectureTest {

    /**
     * Requires an entity to name the schema it belongs to.
     */
    private static final ArchCondition<JavaClass> DECLARE_THEIR_SCHEMA = new ArchCondition<>(
            "declare the schema they live in") {

        @Override
        public void check(JavaClass entity, ConditionEvents events) {
            boolean declared = entity
                    .tryGetAnnotationOfType(Table.class)
                    .map(table -> !table.schema().isEmpty())
                    .orElse(false);

            if (!declared) {
                events
                        .add(SimpleConditionEvent
                                .violated(entity, entity.getName() + " does not name the schema it lives in"));
            }
        }
    };

    /**
     * An entity without a schema falls to the default the event registry needs.
     *
     * <p>
     * That default exists so the registry's own table can be placed, and it is
     * global. An entity that stays silent is therefore filed under the
     * registry rather than under its module, which reads and writes perfectly
     * well and is wrong.
     */
    @ArchTest
    static final ArchRule everyEntityNamesItsSchema = classes()
            .that()
            .areAnnotatedWith(jakarta.persistence.Entity.class)
            .should(DECLARE_THEIR_SCHEMA)
            .allowEmptyShould(true);

    /**
     * A withdrawn row is filtered out and a delete is rewritten, per type.
     *
     * <p>
     * The provider has no way to apply either across a hierarchy, so both sit
     * on the concrete type and the next type added is the one that forgets.
     * A forgotten filter does not fail; it returns withdrawn rows as though
     * they were in use.
     */
    @ArchTest
    static final ArchRule everyWithdrawableTypeCarriesItsFilter = classes()
            .that()
            .implement(SoftDeletable.class)
            .and()
            .areAnnotatedWith(jakarta.persistence.Entity.class)
            .should()
            .beAnnotatedWith(SQLRestriction.class)
            .andShould()
            .beAnnotatedWith(SQLDelete.class)
            .allowEmptyShould(true);

    /**
     * Only the auditing listener writes the audit columns.
     *
     * <p>
     * A caller that stamps its own row decides its own history, which is the
     * one thing an audit column exists not to allow.
     */
    @ArchTest
    static final ArchRule onlyTheListenerStampsARow = noClasses()
            .that()
            .resideOutsideOfPackage("..shared.infrastructure.audit..")
            .should()
            .callMethodWhere(
                    target(owner(assignableTo(Entity.class))).and(target(nameMatching("record(Creation|Change)"))))
            .allowEmptyShould(true);
}
