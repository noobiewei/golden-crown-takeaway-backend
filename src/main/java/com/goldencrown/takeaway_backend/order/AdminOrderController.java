package com.goldencrown.takeaway_backend.order;

import com.goldencrown.takeaway_backend.assistant.TranslationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final OrderRepository orderRepository;
    private final TranslationService translationService;

    public AdminOrderController(OrderRepository orderRepository, TranslationService translationService) {
        this.orderRepository = orderRepository;
        this.translationService = translationService;
    }

    // With no dates this returns every order, exactly as before — the
    // print-agent polls this endpoint without parameters, so that behaviour
    // must not change. The admin page passes ?from=YYYY-MM-DD&to=YYYY-MM-DD
    // (both inclusive, UK local dates) to see a single day or a range.
    @GetMapping
    public List<Order> getAllOrders(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (from == null && to == null) {
            return orderRepository.findByPaymentMethodOrPaymentStatusOrderByCreatedAtDesc(
                    PaymentMethod.CASH, PaymentStatus.PAID);
        }
        LocalDate start = from != null ? from : to;
        LocalDate end = to != null ? to : from;
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("'from' date must be on or before 'to' date");
        }
        return orderRepository.findStaffVisibleBetween(
                PaymentMethod.CASH, PaymentStatus.PAID,
                start.atStartOfDay(), end.plusDays(1).atStartOfDay());
    }

    @PatchMapping("/{id}/status")
    public Order updateStatus(@PathVariable Long id, @RequestBody UpdateOrderStatusRequest request) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + id));

        order.setStatus(request.status());
        return orderRepository.save(order);
    }

    // Dish and extra names are translated ahead of time via the menu/extras
    // catalogs, but free-text notes are one-off per order — translate them
    // here on first request and cache the result so reprinting the same
    // receipt doesn't call the AI again.
    @GetMapping("/{id}/receipt")
    public Order getReceipt(@PathVariable Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + id));

        boolean changed = false;

        if (order.getSpecialInstructions() != null && !order.getSpecialInstructions().isBlank()
                && order.getSpecialInstructionsZh() == null) {
            order.setSpecialInstructionsZh(translationService.translateToChinese(order.getSpecialInstructions()));
            changed = true;
        }

        for (OrderItem item : order.getItems()) {
            if (item.getNote() != null && !item.getNote().isBlank() && item.getNoteZh() == null) {
                item.setNoteZh(translationService.translateToChinese(item.getNote()));
                changed = true;
            }
        }

        return changed ? orderRepository.save(order) : order;
    }
}
