package ECom.ec_proj.code;

import ECom.ec_proj.code.dto.DiscountCodeRequest;
import ECom.ec_proj.code.dto.DiscountCodeResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** B5 code management. /api/admin/** is restricted to ROLE_ADMIN in SecurityConfig. */
@RestController
@RequestMapping("/api/admin/discount-codes")
public class AdminDiscountCodeController {

    private final DiscountCodeService service;

    public AdminDiscountCodeController(DiscountCodeService service) {
        this.service = service;
    }

    @GetMapping
    public List<DiscountCodeResponse> findAll() {
        return service.findAll().stream().map(DiscountCodeResponse::from).toList();
    }

    @PostMapping
    public ResponseEntity<DiscountCodeResponse> create(@Valid @RequestBody DiscountCodeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(DiscountCodeResponse.from(service.create(request)));
    }

    @PutMapping("/{id}/active")
    public DiscountCodeResponse setActive(@PathVariable Long id, @RequestParam boolean active) {
        return DiscountCodeResponse.from(service.setActive(id, active));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
