package com.tokooos.shared.presentation.graphql;

import graphql.GraphQLContext;
import graphql.execution.CoercedVariables;
import graphql.language.StringValue;
import graphql.language.Value;
import graphql.schema.Coercing;
import graphql.schema.CoercingParseLiteralException;
import graphql.schema.CoercingParseValueException;
import graphql.schema.CoercingSerializeException;
import graphql.schema.GraphQLScalarType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

/**
 * The three types every module writes on the wire, defined once.
 *
 * <p>
 * These are a contract with every installed copy of the mobile application.
 * A client that parsed one format cannot be asked to parse another, so the
 * wire form is fixed here and a contract test holds it.
 */
@Configuration(proxyBeanMethods = false)
public class ScalarConfiguration {

    /**
     * An identifier, written the way a person would recognise it.
     */
    private static final GraphQLScalarType IDENTIFIER = scalar("UUID",
            "An identifier in its canonical form.",
            UUID.class,
            UUID::toString,
            UUID::fromString);

    /**
     * A moment, always in UTC and never as a count of milliseconds.
     *
     * <p>
     * Epoch milliseconds would be smaller and would read as a number in every
     * log, every report and every error, which is why they are refused.
     */
    private static final GraphQLScalarType MOMENT = scalar("DateTime",
            "A moment in ISO 8601, always UTC.",
            Instant.class,
            Instant::toString,
            Instant::parse);

    /**
     * A calendar date, with no time and no zone.
     */
    private static final GraphQLScalarType CALENDAR_DAY = scalar("Date",
            "A calendar date in ISO 8601.",
            LocalDate.class,
            LocalDate::toString,
            LocalDate::parse);

    /**
     * Registers the three with the schema.
     *
     * @return what adds them to the wiring
     */
    @Bean
    RuntimeWiringConfigurer scalars() {
        return wiring -> wiring.scalar(IDENTIFIER).scalar(MOMENT).scalar(CALENDAR_DAY);
    }

    /**
     * Builds a scalar that reads and writes one type as text.
     *
     * @param name what the schema calls it
     * @param description what a reader of the schema is told
     * @param type the type it carries
     * @param write how the type becomes text
     * @param read how text becomes the type
     * @param <T> the type it carries
     * @return the scalar
     */
    private static <T> GraphQLScalarType scalar(
            String name,
            String description,
            Class<T> type,
            Function<T, String> write,
            Function<String, T> read) {
        return GraphQLScalarType
                .newScalar()
                .name(name)
                .description(description)
                .coercing(new TextCoercing<>(type, write, read))
                .build();
    }

    /**
     * Reads and writes one type as text, refusing anything else.
     *
     * @param type the type this scalar carries
     * @param write how the type becomes text
     * @param read how text becomes the type
     * @param <T> the type this scalar carries
     */
    private record TextCoercing<T>(Class<T> type, Function<T, String> write,
            Function<String, T> read) implements Coercing<T, String> {

        /**
         * Writes a value a resolver returned.
         *
         * @param result what the resolver returned
         * @param context the execution's context
         * @param locale the caller's locale
         * @return the value as text
         */
        @Override
        public String serialize(Object result, GraphQLContext context, Locale locale) {
            if (!type.isInstance(result)) {
                throw new CoercingSerializeException("Expected " + type.getSimpleName() + ".");
            }

            return write.apply(type.cast(result));
        }

        /**
         * Reads a value a client sent as a variable.
         *
         * @param input what the client sent
         * @param context the execution's context
         * @param locale the caller's locale
         * @return the value
         */
        @Override
        public T parseValue(Object input, GraphQLContext context, Locale locale) {
            try {
                return read.apply(String.valueOf(input));
            } catch (RuntimeException malformed) {
                throw new CoercingParseValueException("Not a " + type.getSimpleName() + ".", malformed);
            }
        }

        /**
         * Reads a value a client wrote into the query itself.
         *
         * @param input what the client wrote
         * @param variables the query's variables
         * @param context the execution's context
         * @param locale the caller's locale
         * @return the value
         */
        @Override
        public T parseLiteral(Value<?> input, CoercedVariables variables, GraphQLContext context, Locale locale) {
            if (!(input instanceof StringValue text)) {
                throw new CoercingParseLiteralException("A " + type.getSimpleName() + " is written as text.");
            }

            return parseValue(text.getValue(), context, locale);
        }
    }
}
