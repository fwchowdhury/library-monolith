package library;

/** Standard rules: 25 cents per late day, capped at $20. */
public final class StandardReturnProcess extends ReturnProcess {
    public StandardReturnProcess(HoldQueue holds, HoldObserver observer) {
        super(holds, observer);
    }

    @Override
    protected LateFeePolicy feePolicy() {
        return new PerDayFee(25, 2000);
    }
}
