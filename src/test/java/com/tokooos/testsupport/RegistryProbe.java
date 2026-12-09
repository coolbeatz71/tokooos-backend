package com.tokooos.testsupport;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * A listener that exists only to give the registry something to record.
 *
 * <p>
 * The registry records a publication per listener, so proving it works needs
 * a listener. This one does nothing but count, because what is under test is
 * the recording and the completion, not anything the listener decides.
 */
@Component
public class RegistryProbe {

    /**
     * How many times the listener has been handed the event.
     */
    private final AtomicInteger deliveries = new AtomicInteger();

    /**
     * Counts a delivery.
     *
     * @param event the event the registry delivered
     */
    @ApplicationModuleListener
    public void onProbed(ProbeHappened event) {
        deliveries.incrementAndGet();
    }

    /**
     * Returns how many deliveries have arrived.
     *
     * @return the delivery count
     */
    public int deliveries() {
        return deliveries.get();
    }

    /**
     * Forgets the deliveries counted so far.
     */
    public void forget() {
        deliveries.set(0);
    }
}
