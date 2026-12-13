package ECom.ec_proj.code;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DiscountCodeUsageRepository extends JpaRepository<DiscountCodeUsage, Long> {
    boolean existsByUserIdAndDiscountCodeId(Long userId, Long discountCodeId);
}