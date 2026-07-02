package com.example.demo;

import com.example.demo.constants.OrderStatus;
import com.example.demo.controller.OrderController;
import com.example.demo.model.Order;
import com.example.demo.model.User;
import com.example.demo.service.OrderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private OrderService orderService;

    private static final Long USER_ID = 1L;
    private static final Long ORDER_ID = 100L;

    @Test
    void getOrdersByUser_shouldReturnPageOfOrders() throws Exception {
        User user = new User();
        user.setId(USER_ID);

        Order order = new Order();
        order.setId(ORDER_ID);
        order.setOrderDate(LocalDateTime.now());
        order.setTotalAmount(BigDecimal.valueOf(99.99));
        order.setStatus(OrderStatus.PENDING);
        order.setItems(List.of("Item1", "Item2"));
        order.setUser(user);

        Pageable pageable = PageRequest.of(0, 10);
        Page<Order> page = new PageImpl<>(List.of(order), pageable, 1);

        when(orderService.findOrdersByUserId(eq(USER_ID), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/users/{userId}/orders", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is(ORDER_ID.intValue())))
                .andExpect(jsonPath("$.content[0].totalAmount", is(99.99)))
                .andExpect(jsonPath("$.content[0].status", is("PENDING")))
                .andExpect(jsonPath("$.content[0].items", hasSize(2)));

        verify(orderService).findOrdersByUserId(eq(USER_ID), any(Pageable.class));
    }

    @Test
    void getOrderById_whenOrderBelongsToUser_shouldReturnOrder() throws Exception {
        User user = new User();
        user.setId(USER_ID);

        Order order = new Order();
        order.setId(ORDER_ID);
        order.setOrderDate(LocalDateTime.now());
        order.setTotalAmount(BigDecimal.valueOf(99.99));
        order.setStatus(OrderStatus.PENDING);
        order.setItems(List.of("Item1", "Item2"));
        order.setUser(user);

        when(orderService.findOrderById(ORDER_ID)).thenReturn(order);

        mockMvc.perform(get("/api/users/{userId}/orders/{orderId}", USER_ID, ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(ORDER_ID.intValue())))
                .andExpect(jsonPath("$.totalAmount", is(99.99)))
                .andExpect(jsonPath("$.status", is("PENDING")))
                .andExpect(jsonPath("$.items", hasSize(2)));

        verify(orderService).findOrderById(ORDER_ID);
    }

    @Test
    void getOrderById_whenOrderDoesNotBelongToUser_shouldThrowNotFound() throws Exception {
        User otherUser = new User();
        otherUser.setId(999L);

        Order orderWithDifferentUser = new Order();
        orderWithDifferentUser.setId(ORDER_ID);
        orderWithDifferentUser.setUser(otherUser);

        when(orderService.findOrderById(ORDER_ID)).thenReturn(orderWithDifferentUser);

        mockMvc.perform(get("/api/users/{userId}/orders/{orderId}", USER_ID, ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("Order not found for user with id: " + USER_ID)));

        verify(orderService).findOrderById(ORDER_ID);
    }

    @Test
    void createOrder_shouldReturnCreatedOrder() throws Exception {
        User user = new User();
        user.setId(USER_ID);

        Order inputOrder = new Order();
        inputOrder.setOrderDate(LocalDateTime.now());
        inputOrder.setTotalAmount(BigDecimal.valueOf(50.00));
        inputOrder.setStatus(OrderStatus.PENDING);
        inputOrder.setItems(List.of("Book"));

        Order savedOrder = new Order();
        savedOrder.setId(200L);
        savedOrder.setOrderDate(inputOrder.getOrderDate());
        savedOrder.setTotalAmount(inputOrder.getTotalAmount());
        savedOrder.setStatus(inputOrder.getStatus());
        savedOrder.setItems(inputOrder.getItems());
        savedOrder.setUser(user);

        when(orderService.createOrder(eq(USER_ID), any(Order.class))).thenReturn(savedOrder);

        mockMvc.perform(post("/api/users/{userId}/orders", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inputOrder)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(200)))
                .andExpect(jsonPath("$.totalAmount", is(50.00)))
                .andExpect(jsonPath("$.status", is("PENDING")))
                .andExpect(jsonPath("$.items", hasSize(1)));

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderService).createOrder(eq(USER_ID), captor.capture());
        Order captured = captor.getValue();
        assertEquals(inputOrder.getTotalAmount(), captured.getTotalAmount());
        assertEquals(inputOrder.getStatus(), captured.getStatus());
        assertEquals(inputOrder.getItems(), captured.getItems());
    }

    @Test
    void createOrder_shouldIgnoreFieldsNotInJsonView() throws Exception {
        String json = """
                {
                    "orderDate": "2026-07-01T12:00:00",
                    "totalAmount": 75.50,
                    "status": "PENDING",
                    "items": ["ItemA", "ItemB"],
                    "user": { "id": 999, "name": "Hacker" },
                    "createdAt": "2025-01-01T00:00:00"
                }
                """;

        User user = new User();
        user.setId(USER_ID);

        when(orderService.createOrder(eq(USER_ID), any(Order.class))).thenAnswer(invocation -> {
            Order arg = invocation.getArgument(1);
            Order saved = new Order();
            saved.setId(300L);
            saved.setOrderDate(arg.getOrderDate());
            saved.setTotalAmount(arg.getTotalAmount());
            saved.setStatus(arg.getStatus());
            saved.setItems(arg.getItems());
            saved.setUser(user);
            return saved;
        });

        mockMvc.perform(post("/api/users/{userId}/orders", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(300)))
                .andExpect(jsonPath("$.totalAmount", is(75.50)))
                .andExpect(jsonPath("$.status", is("PENDING")))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.user").doesNotExist())
                .andExpect(jsonPath("$.createdAt").doesNotExist()); // createdAt не сериализуется, потому что не помечено @JsonView

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderService).createOrder(eq(USER_ID), captor.capture());
        Order captured = captor.getValue();
        assertEquals(null, captured.getUser());
        assertEquals(null, captured.getCreatedAt());
    }

    @Test
    void createOrder_shouldFailValidationWhenTotalAmountNegative() throws Exception {
        Order invalidOrder = new Order();
        invalidOrder.setOrderDate(LocalDateTime.now());
        invalidOrder.setTotalAmount(BigDecimal.valueOf(-10.00));
        invalidOrder.setStatus(OrderStatus.PENDING);
        invalidOrder.setItems(List.of("Item"));

        mockMvc.perform(post("/api/users/{userId}/orders", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidOrder)))
                .andExpect(status().isBadRequest());

        verify(orderService, never()).createOrder(any(), any());
    }

    @Test
    void createOrder_shouldFailValidationWhenTotalAmountNull() throws Exception {
        String json = """
                {
                    "orderDate": "2026-07-01T12:00:00",
                    "status": "PENDING",
                    "items": ["Item"]
                }
                """;

        mockMvc.perform(post("/api/users/{userId}/orders", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verify(orderService, never()).createOrder(any(), any());
    }

    @Test
    void updateOrder_whenOrderBelongsToUser_shouldReturnUpdatedOrder() throws Exception {
        User user = new User();
        user.setId(USER_ID);

        Order existingOrder = new Order();
        existingOrder.setId(ORDER_ID);
        existingOrder.setUser(user);

        Order updatedInput = new Order();
        updatedInput.setOrderDate(LocalDateTime.now());
        updatedInput.setTotalAmount(BigDecimal.valueOf(120.00));
        updatedInput.setStatus(OrderStatus.SHIPPED);
        updatedInput.setItems(List.of("UpdatedItem"));

        Order updatedOrder = new Order();
        updatedOrder.setId(ORDER_ID);
        updatedOrder.setOrderDate(updatedInput.getOrderDate());
        updatedOrder.setTotalAmount(updatedInput.getTotalAmount());
        updatedOrder.setStatus(updatedInput.getStatus());
        updatedOrder.setItems(updatedInput.getItems());
        updatedOrder.setUser(user);

        when(orderService.findOrderById(ORDER_ID)).thenReturn(existingOrder);
        when(orderService.updateOrder(eq(ORDER_ID), any(Order.class))).thenReturn(updatedOrder);

        mockMvc.perform(put("/api/users/{userId}/orders/{orderId}", USER_ID, ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedInput)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(ORDER_ID.intValue())))
                .andExpect(jsonPath("$.totalAmount", is(120.00)))
                .andExpect(jsonPath("$.status", is("SHIPPED")))
                .andExpect(jsonPath("$.items", hasSize(1)));

        verify(orderService).findOrderById(ORDER_ID);
        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderService).updateOrder(eq(ORDER_ID), captor.capture());
        Order captured = captor.getValue();
        assertEquals(updatedInput.getTotalAmount(), captured.getTotalAmount());
        assertEquals(updatedInput.getStatus(), captured.getStatus());
        assertEquals(updatedInput.getItems(), captured.getItems());
    }

    @Test
    void updateOrder_whenOrderDoesNotBelongToUser_shouldThrowNotFound() throws Exception {
        User otherUser = new User();
        otherUser.setId(999L);

        Order otherOrder = new Order();
        otherOrder.setId(ORDER_ID);
        otherOrder.setUser(otherUser);

        when(orderService.findOrderById(ORDER_ID)).thenReturn(otherOrder);

        Order validUpdate = new Order();
        validUpdate.setOrderDate(LocalDateTime.now());
        validUpdate.setTotalAmount(BigDecimal.TEN);
        validUpdate.setStatus(OrderStatus.PENDING);
        validUpdate.setItems(List.of("A"));

        mockMvc.perform(put("/api/users/{userId}/orders/{orderId}", USER_ID, ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdate)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("Order not found for user with id: " + USER_ID)));

        verify(orderService).findOrderById(ORDER_ID);
        verify(orderService, never()).updateOrder(any(), any());
    }

    @Test
    void updateOrder_shouldFailValidationWhenTotalAmountNegative() throws Exception {
        Order invalid = new Order();
        invalid.setOrderDate(LocalDateTime.now());
        invalid.setTotalAmount(BigDecimal.valueOf(-5.00));
        invalid.setStatus(OrderStatus.PENDING);
        invalid.setItems(List.of("Bad"));

        mockMvc.perform(put("/api/users/{userId}/orders/{orderId}", USER_ID, ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());

        verify(orderService, never()).findOrderById(any());
        verify(orderService, never()).updateOrder(any(), any());
    }

    @Test
    void deleteOrder_whenOrderBelongsToUser_shouldReturnNoContent() throws Exception {
        User user = new User();
        user.setId(USER_ID);

        Order order = new Order();
        order.setId(ORDER_ID);
        order.setUser(user);

        when(orderService.findOrderById(ORDER_ID)).thenReturn(order);
        doNothing().when(orderService).deleteOrder(ORDER_ID);

        mockMvc.perform(delete("/api/users/{userId}/orders/{orderId}", USER_ID, ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(orderService).findOrderById(ORDER_ID);
        verify(orderService).deleteOrder(ORDER_ID);
    }

    @Test
    void deleteOrder_whenOrderDoesNotBelongToUser_shouldThrowNotFound() throws Exception {
        User otherUser = new User();
        otherUser.setId(999L);

        Order otherOrder = new Order();
        otherOrder.setId(ORDER_ID);
        otherOrder.setUser(otherUser);

        when(orderService.findOrderById(ORDER_ID)).thenReturn(otherOrder);

        mockMvc.perform(delete("/api/users/{userId}/orders/{orderId}", USER_ID, ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("Order not found for user with id: " + USER_ID)));

        verify(orderService).findOrderById(ORDER_ID);
        verify(orderService, never()).deleteOrder(any());
    }
}