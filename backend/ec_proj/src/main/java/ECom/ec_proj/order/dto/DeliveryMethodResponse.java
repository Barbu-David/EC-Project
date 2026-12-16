package ECom.ec_proj.order.dto;

import ECom.ec_proj.order.DeliveryMethod;

public record DeliveryMethodResponse(DeliveryMethod code, String label, long costCents) {
    public static DeliveryMethodResponse from(DeliveryMethod m) {
        return new DeliveryMethodResponse(m, m.getLabel(), m.getCostCents());
    }
}
