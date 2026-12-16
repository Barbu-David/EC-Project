package ECom.ec_proj.address;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class AddressDetails {

    @Column(nullable = false, length = 100)
    private String country;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(name = "postal_code", nullable = false, length = 20)
    private String postalCode;

    @Column(nullable = false, length = 150)
    private String street;

    @Column(name = "house_number", nullable = false, length = 20)
    private String houseNumber;

    @Column(length = 20)
    private String apartment; // optional

    protected AddressDetails() {
        // Required by Hibernate
    }

    public AddressDetails(
            String country,
            String city,
            String postalCode,
            String street,
            String houseNumber,
            String apartment
    ) {
        this.country = country;
        this.city = city;
        this.postalCode = postalCode;
        this.street = street;
        this.houseNumber = houseNumber;
        this.apartment = apartment;
    }

    /** Copies the fields a customer typed (trimmed; empty apartment becomes null). */
    public static AddressDetails from(AddressInput input) {
        String apartment = input.apartment() == null || input.apartment().isBlank() ? null : input.apartment().trim();
        return new AddressDetails(input.country().trim(), input.city().trim(), input.postalCode().trim(),
                input.street().trim(), input.houseNumber().trim(), apartment);
    }

    public AddressDetails copy() {
        return new AddressDetails(country, city, postalCode, street, houseNumber, apartment);
    }

    /** e.g. "Strada Lunga 1, Apt 4, 400000 Cluj-Napoca, Romania" */
    public String toSingleLine() {
        String apt = apartment == null ? "" : ", Apt " + apartment;
        return street + " " + houseNumber + apt + ", " + postalCode + " " + city + ", " + country;
    }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String postalCode) { this.postalCode = postalCode; }

    public String getStreet() { return street; }
    public void setStreet(String street) { this.street = street; }

    public String getHouseNumber() { return houseNumber; }
    public void setHouseNumber(String houseNumber) { this.houseNumber = houseNumber; }

    public String getApartment() { return apartment; }
    public void setApartment(String apartment) { this.apartment = apartment; }
}