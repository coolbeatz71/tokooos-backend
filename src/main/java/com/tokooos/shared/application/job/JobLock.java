package com.tokooos.shared.application.job;

/**
 * Lets one instance run a job while the others stand down.
 *
 * <p>
 * Every instance of the application runs the same schedule, so a job with no
 * lock runs as many times as there are instances. For a reaping job that is
 * wasted work; for anything that sends or charges, it is the same thing
 * happening to a member more than once.
 */
public interface JobLock {

    /**
     * Runs the work only if this instance holds the lock.
     *
     * <p>
     * Returns rather than waiting: a job that could not get the lock has
     * nothing to do, because whoever holds it is already doing the work. The
     * next schedule comes round soon enough.
     *
     * @param name what the lock is held under, the same on every instance
     * @param work what to do while holding it
     * @return true when this instance held the lock and ran the work
     */
    boolean runExclusively(String name, Runnable work);
}
