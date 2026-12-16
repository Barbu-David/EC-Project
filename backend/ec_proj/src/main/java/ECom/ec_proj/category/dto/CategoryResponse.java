package ECom.ec_proj.category.dto;

import ECom.ec_proj.category.Category;

public record CategoryResponse(Long id, String name) {
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getName());
    }
}
