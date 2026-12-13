package ECom.ec_proj.address;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/addresses")
public class AddressController {

    private final AddressRepository addressRepository;

    public AddressController(AddressRepository addressRepository) {
        this.addressRepository = addressRepository;
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<AddressResponse>> getUserAddresses(@PathVariable Long userId) {
        List<AddressResponse> list = addressRepository.findByUserId(userId).stream()
                .map(a -> new AddressResponse(
                        a.getId(),
                        a.getDetails().getCountry(),
                        a.getDetails().getCity(),
                        a.getDetails().getPostalCode(),
                        a.getDetails().getStreet(),
                        a.getDetails().getHouseNumber(),
                        a.getDetails().getApartment()
                ))
                .toList();
        return ResponseEntity.ok(list);
    }

    public record AddressResponse(
            Long id,
            String country,
            String city,
            String postalCode,
            String street,
            String houseNumber,
            String apartment
    ) {}
}