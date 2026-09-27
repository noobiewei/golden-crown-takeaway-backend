package com.goldencrown.takeaway_backend.menu;

import java.math.BigDecimal;

public record MenuItemRequest(
        String name,
        String nameZh,
        String description,
        BigDecimal price,
        String categoryName,
        boolean available,
        boolean vegetarian,
        boolean spicy,
        boolean containsNuts,
        String imageUrl
) {}
