package ECom.ec_proj.address;

import ECom.ec_proj.auth.AppUserPrincipal;
import ECom.ec_proj.user.User;
import ECom.ec_proj.user.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** A4: the logged-in user's saved delivery addresses. */
@RestController
@RequestMapping("/api/addresses")
public class AddressController {

    private final AddressRepository addressRepository;
    private final UserService userService;

    public AddressController(AddressRepository addressRepository, UserService userService) {
        this.addressRepository = addressRepository;
        this.userService = userService;
    }

    @GetMapping
    public List<AddressResponse> getMyAddresses(@AuthenticationPrincipal AppUserPrincipal principal) {
        return addressRepository.findByUserId(principal.getId()).stream()
                .map(AddressResponse::from)
                .toList();
    }

    @PostMapping
    @Transactional
    public ResponseEntity<AddressResponse> addAddress(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @Valid @RequestBody AddressInput input
    ) {
        User user = userService.getUserById(principal.getId());
        Address saved = addressRepository.save(new Address(user, AddressDetails.from(input)));
        return ResponseEntity.status(HttpStatus.CREATED).body(AddressResponse.from(saved));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> deleteAddress(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable Long id
    ) {
        Address address = addressRepository.findById(id)
                .filter(a -> a.getUser().getId().equals(principal.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found"));
        addressRepository.delete(address);
        return ResponseEntity.noContent().build();
    }

    public record AddressResponse(
            Long id,
            String country,
            String city,
            String postalCode,
            String street,
            String houseNumber,
            String apartment
    ) {
        static AddressResponse from(Address a) {
            AddressDetails d = a.getDetails();
            return new AddressResponse(a.getId(), d.getCountry(), d.getCity(), d.getPostalCode(),
                    d.getStreet(), d.getHouseNumber(), d.getApartment());
        }
    }
}
