package model;

import java.time.LocalDateTime;

public class WaitlistOffer {

    private static int nextId = 1;

    private final int offerId;
    private final LocalDateTime offerDate;
    private OfferOutcome outcome;
    private final AvailabilitySlot slot; // 1

    public WaitlistOffer(AvailabilitySlot slot) {
        //an offer must be for a slot
        if (slot == null) {
            throw new IllegalArgumentException("An offer must be for an availability slot.");
        }
        this.offerId = nextId++;
        this.offerDate = LocalDateTime.now();
        this.outcome = OfferOutcome.PENDING;
        this.slot = slot;
    }

    // Used by the mappers to rebuild a saved offer from the database.
    public WaitlistOffer(int offerId, LocalDateTime offerDate, OfferOutcome outcome, AvailabilitySlot slot) {
        this.offerId = offerId;
        this.offerDate = offerDate;
        this.outcome = outcome;
        this.slot = slot;
        nextId = Math.max(nextId, offerId + 1);
    }

    public void accept() {
        requirePending();
        outcome = OfferOutcome.ACCEPTED;
    }

    public void decline() {
        requirePending();
        outcome = OfferOutcome.DECLINED;
    }

    public boolean isPending() {
        return outcome == OfferOutcome.PENDING;
    }

    // Throws if the patient already answered this offer.
    private void requirePending() {
        if (!isPending()) {
            throw new IllegalStateException("Offer " + offerId + " was already answered.");
        }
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
