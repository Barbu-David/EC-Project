package ECom.ec_proj.product.dto;
import java.util.List;

public record ProductResponse(
        Long id,
        String name,
        String description,
        long priceCents,
        int stock,
        List<String> images
) {}