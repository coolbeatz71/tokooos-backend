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
import org.springframework.stereotype.Controller;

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
     * Refuses a method that hands an entity out of the application.
     */
    private static final ArchCondition<JavaClass> RETURN_ONLY_WHAT_A_CLIENT_MAY_SEE = new ArchCondition<>(
            "return only what a client may see") {

        @Override
        public void check(JavaClass surface, ConditionEvents events) {
            surface
                    .getMethods()
                    .stream()
                    .filter(method -> method.getRawReturnType().isAssignableTo(Entity.class))
                    .forEach(method -> events
                            .add(SimpleConditionEvent
                                    .violated(surface,
                                            surface.getName() + "." + method.getName() + " returns an entity")));
        }
    };

    /**
     * Nothing at the edge returns an entity.
     *
     * <p>
     * An entity handed to a client is read after its transaction closed, so
     * every relation it did not already hold is either a query per row or a
     * failure, depending on a setting. It also publishes the shape of the
     * table to anyone who asks for it, and that shape then cannot change.
     */
    @ArchTest
    static final ArchRule nothingAtTheEdgeReturnsAnEntity = classes()
            .that()
            .resideInAPackage("..presentation..")
            .or()
            .areAnnotatedWith(Controller.class)
            .should(RETURN_ONLY_WHAT_A_CLIENT_MAY_SEE)
            .allowEmptyShould(true);

    /**
     * Refuses an entity that decides equality for itself.
     */
    private static final ArchCondition<JavaClass> LEAVE_EQUALITY_ALONE = new ArchCondition<>(
            "leave equality to the base they inherit it from") {

        @Override
        public void check(JavaClass entity, ConditionEvents events) {
            entity
                    .getMethods()
                    .stream()
                    .filter(method -> "equals".equals(method.getName()) || "hashCode".equals(method.getName()))
                    .forEach(method -> events
                            .add(SimpleConditionEvent
                                    .violated(entity,
                                            entity.getName() + " declares " + method.getName() + " of its own")));
        }
    };

    /**
     * Equality is decided once, by the base, and not again by anything below it.
     *
     * <p>
     * The base compares on identity and hashes the same for every entity so a
     * lazily loaded stand-in behaves like the thing it stands for. A subclass
     * that decides either for itself loses that, and the failure appears as an
     * object going missing from a collection rather than as an error.
     *
     * <p>
     * This rule is what the {@code final} keyword used to do. It was removed
     * because the persistence provider needs to be able to subclass an entity,
     * and a rule that fails the build says the same thing without fighting it.
     */
    @ArchTest
    static final ArchRule nothingDecidesEqualityForItself = classes()
            .that()
            .areAssignableTo(Entity.class)
            .and()
            .doNotHaveFullyQualifiedName(Entity.class.getName())
            .should(LEAVE_EQUALITY_ALONE)
            .allowEmptyShould(true);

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
