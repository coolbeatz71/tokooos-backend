package com.tokooos.shared.application.failure.message;

import java.util.List;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

/**
 * What a person is told when a shared failure reaches them, in their language.
 *
 * <p>
 * One place for every sentence the shared tier sends out, so a message is
 * worded once and translated once. A failure carries a code and whatever the
 * client can act on; none of them carries words.
 *
 * <p>
 * None of these names the thing that went wrong inside the server. A
 * constraint, a column, a statement and a class name each describe the schema
 * to whoever provoked the failure, and provoking one is often as easy as
 * registering twice.
 */
@Component
public class SharedFailureMessage {

    /**
     * Prefixes every key this class resolves, so a module's keys cannot collide with these.
     */
    private static final String SHARED = "shared.failure.";

    /**
     * Names the label a subject is described by, when it has one.
     *
     * <p>
     * Unprefixed by the shared tier on purpose: a subject belongs to whoever
     * owns the aggregate, so a module words its own and this knows none of
     * their names.
     */
    private static final String SUBJECT = "subject.";

    /**
     * Names the sentence a rule code resolves to, when a module has worded it.
     *
     * <p>
     * Unprefixed by the shared tier for the same reason a subject is: a rule
     * belongs to the module whose domain raised it, and this knows none of
     * their names.
     */
    private static final String RULE = "rule.";

    /**
     * What a subject nobody has worded is called.
     */
    private static final String UNNAMED_SUBJECT = SUBJECT + "default";

    /**
     * Where the wording is read from, per language.
     */
    private final MessageSource wording;

    /**
     * Creates the messages over the bundles they are read from.
     *
     * @param wording where the wording is read from
     */
    public SharedFailureMessage(MessageSource wording) {
        this.wording = wording;
    }

    /**
     * Returns what a person reads when the thing they addressed is not there.
     *
     * <p>
     * The subject is resolved to a worded label rather than passed through,
     * so a client never reads a type's name. A subject no module has worded
     * falls back to a general one.
     *
     * @param subject the kind of thing that was missing
     * @return a sentence naming the kind of thing
     */
    public String notFound(String subject) {
        return say(SHARED + "not-found", label(subject));
    }

    /**
     * Returns what a person reads when nothing classified the failure.
     *
     * @return a sentence pointing at the reference and nothing else
     */
    public String unexpected() {
        return say(SHARED + "unexpected");
    }

    /**
     * Returns what a person reads when a value they chose is already held.
     *
     * @return a sentence naming no constraint
     */
    public String alreadyTaken() {
        return say(SHARED + "already-taken");
    }

    /**
     * Returns what a person reads when the validator refused their input.
     *
     * <p>
     * Says nothing about which inputs were refused; those travel separately
     * so a form can mark its own boxes.
     *
     * @return a sentence covering the whole input
     */
    public String refusedInput() {
        return say(SHARED + "refused-input");
    }

    /**
     * Returns what a person reads when they have tried too often.
     *
     * @param seconds how long until they may try again
     * @return a sentence saying when to come back
     */
    public String tooManyAttempts(long seconds) {
        return say(SHARED + "too-many-attempts", seconds);
    }

    /**
     * Returns what a person reads when they are not signed in.
     *
     * @return a sentence asking them to sign in
     */
    public String notSignedIn() {
        return say(SHARED + "not-signed-in");
    }

    /**
     * Returns what a person reads when their account may not do this.
     *
     * <p>
     * The same sentence whatever they were missing. Naming the role would
     * tell a caller which role to go and get.
     *
     * @return a sentence naming no role
     */
    public String notAllowed() {
        return say(SHARED + "not-allowed");
    }

    /**
     * Returns what a person reads when a rule in the domain refused.
     *
     * <p>
     * The domain raises a stable code and no words, because it cannot know
     * the caller's language. Each module words its own codes, so a code this
     * one cannot word falls back rather than handing back the sentence the
     * failure carries for the log.
     *
     * @param code the stable identifier of the rule that refused
     * @param arguments positional context, in the order the code documents
     * @return the rule's own sentence, or a general one when nothing words it
     */
    public String rule(String code, List<String> arguments) {
        String worded = wording.getMessage(RULE + code, arguments.toArray(), null, LocaleContextHolder.getLocale());

        return worded == null ? say(SHARED + "rule-refused") : worded;
    }

    /**
     * Returns the worded label a subject is described by.
     *
     * @param subject the kind of thing that was missing
     * @return the label, or a general one when nothing words this subject
     */
    private String label(String subject) {
        String key = SUBJECT + subject.toLowerCase();
        String worded = wording.getMessage(key, null, null, LocaleContextHolder.getLocale());

        return worded == null ? say(UNNAMED_SUBJECT) : worded;
    }

    /**
     * Reads one piece of wording in the language the caller asked for.
     *
     * @param key what to read
     * @param arguments what to fill into it
     * @return the wording
     */
    private String say(String key, Object... arguments) {
        return wording.getMessage(key, arguments, LocaleContextHolder.getLocale());
    }
}
