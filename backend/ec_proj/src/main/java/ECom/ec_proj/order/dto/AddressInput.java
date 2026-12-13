package ECom.ec_proj.order.dto;

public record AddressInput(
        String country,
        String city,
        String postalCode,
        String street,
        String houseNumber,
        String apartment
) {}