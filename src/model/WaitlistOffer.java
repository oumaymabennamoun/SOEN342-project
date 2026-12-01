package model;

import java.time.LocalDateTime;

public class WaitlistOffer {

    private static int nextId = 1;

    private final int offerId;
    private final LocalDateTime offerDate;
    private OfferOutcome outcome;
    private final AvailabilitySlot slot; // 1

    public WaitlistOffer(AvailabilitySlot slot) {
        this.offerId = nextId++;
        this.offerDate = LocalDateTime.now();
        this.outcome = OfferOutcome.PENDING;
        this.slot = slot;
    }

    public int getOfferId() {
        return offerId;
    }

    public LocalDateTime getOfferDate() {
        return offerDate;
    }

    public OfferOutcome getOutcome() {
        return outcome;
    }

    public AvailabilitySlot getSlot() {
        return slot;
    }
}
