package library;

/** Charges a fixed amount per late day, up to a cap. */
public record PerDayFee(long centsPerDay, long capCents) implements LateFeePolicy {
    public PerDayFee {
        if (centsPerDay < 0 || capCents < 0) throw new IllegalArgumentException("fee settings must be 0 or more");
    }

    @Override
    public long cents(long daysLate) {
        if (daysLate <= 0) return 0;
        return Math.min(daysLate * centsPerDay, capCents);
    }
}
