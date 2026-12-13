---
paths:
  - "src/**/*.java"
---

# Concurrency and state

Virtual threads are enabled. Blocking code is the right code here: a
request runs on a virtual thread, blocking parks it rather than holding a
platform thread, and no async plumbing is needed anywhere.

## The singleton default

A Spring bean is a singleton. A field on a `@Service` is shared by every
concurrent request.

```java
@Service
class PublishArticleHandler {
    private Article current;   // wrong, and it will pass every test
}
```

Beans are stateless. Request state travels in method parameters and return
values, never in a field.

## The two footguns

| Footgun | What happens | Avoid by |
| --- | --- | --- |
| `synchronized` around a blocking call | Pins the virtual thread to its carrier and the pool starves under load | `ReentrantLock`, which releases the carrier |
| `@Transactional` called from inside the same class | The proxy is bypassed and the method runs with no transaction, silently | Put the boundary on the entry point, or split the class |

Self-invocation is the one that bites hardest, because nothing fails: the
work simply runs unprotected and the bug appears as a partial write weeks
later.

## Transactions

- The boundary is the handler, not the repository.
- A transaction holds a database connection. Never call an external
  provider inside one.
- Writing and then publishing an event happens in the same transaction, so
  neither can exist without the other. Delivery happens afterwards, from
  the outbox.
- Read-only queries declare themselves read-only, which lets the driver
  skip dirty checking.

## Counters and shared state

| Need | Use |
| --- | --- |
| A counter inside one instance | `LongAdder`, not `synchronized` |
| A counter the product reads | A database column updated by a statement, not a read-modify-write |
| Mutual exclusion inside one instance | `ReentrantLock` |
| Mutual exclusion across instances | A database advisory lock or a lock row. Never an in-process lock |

An in-process lock on a multi-instance deployment is not a lock. It is a
comment that looks like one.

## Scheduled work

A scheduled component holds its collaborators as singletons and puts
`@Transactional` on the scheduled method. There is no scope to create and
nothing to dispose.

Schedules are expressed in UTC. A job scheduled in a local zone moves twice
a year and the failure is seasonal.
