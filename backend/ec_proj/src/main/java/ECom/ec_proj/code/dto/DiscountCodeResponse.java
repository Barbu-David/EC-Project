package ECom.ec_proj.code.dto;

import ECom.ec_proj.code.DiscountCode;
import ECom.ec_proj.code.DiscountType;

import java.time.LocalDate;

public record DiscountCodeResponse(
        Long id,
        String code,
        DiscountType type,
        long value,
        LocalDate expiresOn,
        Integer maxUses,
        int timesUsed,
        boolean active
) {
    public static DiscountCodeResponse from(DiscountCode c) {
        return new DiscountCodeResponse(c.getId(), c.getCode(), c.getType(), c.getValue(),
                c.getExpiresOn(), c.getMaxUses(), c.getTimesUsed(), c.isActive());
    }
}
