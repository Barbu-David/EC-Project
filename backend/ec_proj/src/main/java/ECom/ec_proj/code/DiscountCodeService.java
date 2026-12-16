package ECom.ec_proj.code;

import ECom.ec_proj.code.dto.DiscountCodeRequest;
import ECom.ec_proj.order.OrderRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DiscountCodeService {

    private final DiscountCodeRepository repository;
    private final OrderRepository orderRepository;

    public DiscountCodeService(DiscountCodeRepository repository, OrderRepository orderRepository) {
        this.repository = repository;
        this.orderRepository = orderRepository;
    }

    /** The code a customer typed, if it can be used today; otherwise a 400 with the reason. */
    public DiscountCode findUsableCode(String rawCode) {
        DiscountCode code = repository.findByCode(DiscountCode.normalize(rawCode))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid discount code."));
        String problem = code.problemOn(LocalDate.now());
        if (problem != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, problem);
        }
        return code;
    }

    public List<DiscountCode> findAll() {
        return repository.findAll(Sort.by("code"));
    }

    @Transactional
    public DiscountCode create(DiscountCodeRequest request) {
        if (request.type() == DiscountType.PERCENTAGE && request.value() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A percentage discount cannot exceed 100.");
        }
        if (repository.existsByCode(DiscountCode.normalize(request.code()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This code already exists.");
        }
        return repository.save(new DiscountCode(
                request.code(), request.type(), request.value(), request.expiresOn(), request.maxUses()));
    }

    @Transactional
    public DiscountCode setActive(Long id, boolean active) {
        DiscountCode code = find(id);
        code.setActive(active);
        return code;
    }

    @Transactional
    public void delete(Long id) {
        DiscountCode code = find(id);
        if (orderRepository.existsByDiscountCodeId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This code was used in orders. Deactivate it instead.");
        }
        repository.delete(code);
    }

    private DiscountCode find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Discount code not found"));
    }
}
