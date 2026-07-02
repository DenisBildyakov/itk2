package com.example.demo.service;

import com.example.demo.exceptions.ResourceNotFoundException;
import com.example.demo.model.Order;
import com.example.demo.model.User;
import com.example.demo.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserService userService;

    @Transactional(readOnly = true)
    public Page<Order> findOrdersByUserId(Long userId, Pageable pageable) {
        userService.findUserById(userId);
        return orderRepository.findByUserId(userId, pageable);
    }

    @Transactional(readOnly = true)
    public Order findOrderById(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
    }

    @Transactional
    public Order createOrder(Long userId, Order order) {
        User user = userService.findUserById(userId);
        order.setUser(user);
        order.setOrderDate(java.time.LocalDateTime.now());
        return orderRepository.save(order);
    }

    @Transactional
    public Order updateOrder(Long orderId, Order orderDetails) {
        Order order = findOrderById(orderId);
        order.setStatus(orderDetails.getStatus());
        order.setTotalAmount(orderDetails.getTotalAmount());
        order.setItems(orderDetails.getItems());
        // не обновляем пользователя и дату создания
        return orderRepository.save(order);
    }

    @Transactional
    public void deleteOrder(Long orderId) {
        Order order = findOrderById(orderId);
        orderRepository.delete(order);
    }
}