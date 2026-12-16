package ECom.ec_proj.order;

/** A5: delivery options offered at checkout, each with its own cost. */
public enum DeliveryMethod {
    STANDARD("Standard courier (3-5 working days)", 1_500),
    EXPRESS("Express courier (next working day)", 3_000);

    private final String label;
    private final long costCents;

    DeliveryMethod(String label, long costCents) {
        this.label = label;
        this.costCents = costCents;
    }

    public String getLabel() {
        return label;
    }

    public long getCostCents() {
        return costCents;
    }
}
