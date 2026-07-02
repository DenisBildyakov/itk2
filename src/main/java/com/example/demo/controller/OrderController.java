package com.example.demo.controller;

import com.example.demo.exceptions.ResourceNotFoundException;
import com.example.demo.model.Order;
import com.example.demo.model.Views;
import com.example.demo.service.OrderService;
import com.fasterxml.jackson.annotation.JsonView;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/{userId}/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public Page<Order> getOrdersByUser(@PathVariable Long userId,
                                       @PageableDefault(size = 10) Pageable pageable) {
        return orderService.findOrdersByUserId(userId, pageable);
    }

    @GetMapping("/{orderId}")
    public Order getOrderById(@PathVariable Long userId,
                              @PathVariable Long orderId) {
        Order order = orderService.findOrderById(orderId);
        if (!order.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Order not found for user with id: " + userId);
        }
        return order;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Order createOrder(@PathVariable Long userId,
                             @Valid @RequestBody @JsonView(Views.UserDetails.class) Order order) {
        return orderService.createOrder(userId, order);
    }

    @PutMapping("/{orderId}")
    public Order updateOrder(@PathVariable Long userId,
                             @PathVariable Long orderId,
                             @Valid @RequestBody @JsonView(Views.UserDetails.class) Order order) {
        Order existing = orderService.findOrderById(orderId);
        if (!existing.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Order not found for user with id: " + userId);
        }
        return orderService.updateOrder(orderId, order);
    }

    @DeleteMapping("/{orderId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOrder(@PathVariable Long userId,
                            @PathVariable Long orderId) {
        Order existing = orderService.findOrderById(orderId);
        if (!existing.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Order not found for user with id: " + userId);
        }
        orderService.deleteOrder(orderId);
    }
}