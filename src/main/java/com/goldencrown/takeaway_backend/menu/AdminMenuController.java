package com.goldencrown.takeaway_backend.menu;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/menu")
public class AdminMenuController {

    private final MenuItemRepository menuItemRepository;
    private final CategoryRepository categoryRepository;

    public AdminMenuController(MenuItemRepository menuItemRepository, CategoryRepository categoryRepository) {
        this.menuItemRepository = menuItemRepository;
        this.categoryRepository = categoryRepository;
    }

    // Unlike the public GET /api/menu, this returns every item regardless of
    // availability, since the editor needs to show (and let you re-enable)
    // items that are currently hidden from customers.
    @GetMapping
    public List<MenuItem> getAllMenuItems() {
        return menuItemRepository.findAll();
    }

    @GetMapping("/categories")
    public List<Category> getCategories() {
        return categoryRepository.findAll();
    }

    @PostMapping
    public MenuItem createMenuItem(@RequestBody MenuItemRequest request) {
        MenuItem item = new MenuItem(
                request.name(), request.description(), request.price(), resolveCategory(request.categoryName()));
        applyFields(item, request);
        return menuItemRepository.save(item);
    }

    @PutMapping("/{id}")
    public MenuItem updateMenuItem(@PathVariable Long id, @RequestBody MenuItemRequest request) {
        MenuItem item = menuItemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found: " + id));
        item.setName(request.name());
        item.setDescription(request.description());
        item.setPrice(request.price());
        item.setCategory(resolveCategory(request.categoryName()));
        applyFields(item, request);
        return menuItemRepository.save(item);
    }

    // Menu items already ordered in the past are referenced by order_items
    // (a NO_ACTION foreign key), so a hard delete would fail outright once
    // anyone has ordered the dish. Rather than surface that as an error,
    // fall back to marking it unavailable -- same practical effect (it
    // disappears from the customer-facing menu) without breaking order
    // history.
    @DeleteMapping("/{id}")
    public Map<String, Object> deleteMenuItem(@PathVariable Long id) {
        MenuItem item = menuItemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found: " + id));
        try {
            menuItemRepository.delete(item);
            menuItemRepository.flush();
            return Map.of("deleted", true);
        } catch (DataIntegrityViolationException e) {
            item.setAvailable(false);
            menuItemRepository.save(item);
            return Map.of("deleted", false, "archived", true);
        }
    }

    private void applyFields(MenuItem item, MenuItemRequest request) {
        item.setNameZh(request.nameZh());
        item.setImageUrl(request.imageUrl());
        item.setAvailable(request.available());
        item.setVegetarian(request.vegetarian());
        item.setSpicy(request.spicy());
        item.setContainsNuts(request.containsNuts());
    }

    private Category resolveCategory(String categoryName) {
        return categoryRepository.findByName(categoryName)
                .orElseGet(() -> {
                    int maxOrder = categoryRepository.findAll().stream()
                            .mapToInt(Category::getDisplayOrder)
                            .max()
                            .orElse(-1);
                    return categoryRepository.save(new Category(categoryName, maxOrder + 1));
                });
    }
}
