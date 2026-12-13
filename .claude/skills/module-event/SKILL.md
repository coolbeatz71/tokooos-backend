---
name: module-event
description: Publish or consume an event between modules in this backend. Use when one module must react to something that happened in another, or when a cross-module call needs replacing with an event.
---

# Cross-module events

Two modules may communicate in exactly two ways: a synchronous call to a
published `contract`, or an event. Prefer the event. A call couples the
caller to the callee being available and correct; an event does not.

## Publishing

1. The event is a record in the module's public `events` package. It
   carries identifiers and plain data. **Never an entity**, and never a
   type from `internal`.
2. Name it for what happened, in the past tense: `ArticlePublished`,
   `ChallengeEntryApproved`.
3. Publish it inside the same transaction as the state change, so neither
   can exist without the other.
4. Delivery happens after the transaction commits, from the outbox, with
   retries. A listener failing must not roll back the publisher.

Once another module listens to an event, its shape is a contract. Add
fields; do not remove or repurpose them.

## Consuming

1. The listener lives in the consuming module's `application` layer.
2. It is idempotent. Delivery is at-least-once, so the same event will
   arrive twice at some point, and the second arrival must be harmless.
3. It never reaches back into the publishing module's `internal` package
   to fetch more. If it needs more, the event carries too little, or the
   consumer needs a contract call.
4. It fails loudly. A listener that swallows an exception produces data
   that is quietly wrong, which is worse than a retry.

## Which modules listen and which publish

Two modules publish nothing and only listen: `notification` and `loyalty`.
That is deliberate. Nothing in the product depends on a notification
having been sent or a milestone having been recorded, which is what lets
both be eventually consistent without anyone noticing.

## When an event is the wrong answer

| Situation | Use instead |
| --- | --- |
| The caller needs a result to continue | A contract call |
| The caller needs the work to be atomic with its own | The same transaction, same module. If that is impossible, the boundary is wrong |
| Only one module will ever care, forever | A contract call. An event with one listener and no prospect of another is indirection |
