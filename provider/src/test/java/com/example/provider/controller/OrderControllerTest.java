package com.example.provider.controller;

import com.example.provider.dto.OrderCreateDTO;
import com.example.provider.dto.OrderDTO;
import com.example.provider.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

    @Mock
    private OrderService orderService;

    @InjectMocks
    private OrderController orderController;

    private OrderDTO testOrder;

    @BeforeEach
    void setUp() {
        testOrder = new OrderDTO();
        testOrder.setId(1L);
        testOrder.setOrderNo("ORD123456");
        testOrder.setUserId(1001L);
        testOrder.setTotalAmount(new BigDecimal("8999.00"));
        testOrder.setStatus(0);
        testOrder.setStatusDesc("待支付");
        testOrder.setItems(List.of());
    }

    @Test
    void testCreateOrder() {
        when(orderService.createOrder(any(OrderCreateDTO.class))).thenReturn(testOrder);

        OrderCreateDTO.OrderItemDTO itemDTO = new OrderCreateDTO.OrderItemDTO();
        itemDTO.setProductId(1L);
        itemDTO.setQuantity(1);

        OrderCreateDTO orderDTO = new OrderCreateDTO();
        orderDTO.setUserId(1001L);
        orderDTO.setRemark("Test order");
        orderDTO.setItems(List.of(itemDTO));

        ResponseEntity<OrderDTO> response = orderController.createOrder(orderDTO);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getOrderNo()).isEqualTo("ORD123456");
        assertThat(response.getBody().getUserId()).isEqualTo(1001L);
        verify(orderService).createOrder(orderDTO);
    }

    @Test
    void testCreateOrderBadRequest() {
        when(orderService.createOrder(any(OrderCreateDTO.class)))
                .thenThrow(new RuntimeException("商品不存在"));

        OrderCreateDTO orderDTO = new OrderCreateDTO();
        orderDTO.setUserId(1001L);

        ResponseEntity<OrderDTO> response = orderController.createOrder(orderDTO);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void testGetOrder() {
        when(orderService.getOrderById(1L)).thenReturn(testOrder);

        ResponseEntity<OrderDTO> response = orderController.getOrder(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getOrderNo()).isEqualTo("ORD123456");
    }

    @Test
    void testGetOrderNotFound() {
        when(orderService.getOrderById(999L)).thenReturn(null);

        ResponseEntity<OrderDTO> response = orderController.getOrder(999L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void testGetOrderByNo() {
        when(orderService.getOrderByNo("ORD123456")).thenReturn(testOrder);

        ResponseEntity<OrderDTO> response = orderController.getOrderByNo("ORD123456");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getOrderNo()).isEqualTo("ORD123456");
    }

    @Test
    void testGetOrderByNoNotFound() {
        when(orderService.getOrderByNo("NONEXISTENT")).thenReturn(null);

        ResponseEntity<OrderDTO> response = orderController.getOrderByNo("NONEXISTENT");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void testListOrdersByUserId() {
        when(orderService.listOrdersByUserId(1001L)).thenReturn(List.of(testOrder));

        ResponseEntity<List<OrderDTO>> response = orderController.listOrdersByUserId(1001L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().get(0).getUserId()).isEqualTo(1001L);
    }

    @Test
    void testListOrdersByUserIdEmpty() {
        when(orderService.listOrdersByUserId(9999L)).thenReturn(List.of());

        ResponseEntity<List<OrderDTO>> response = orderController.listOrdersByUserId(9999L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEmpty();
    }
}