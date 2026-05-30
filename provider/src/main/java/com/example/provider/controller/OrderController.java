package com.example.provider.controller;

import com.example.provider.dto.OrderCreateDTO;
import com.example.provider.dto.OrderDTO;
import com.example.provider.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderDTO> createOrder(@RequestBody OrderCreateDTO orderCreateDTO) {
        try {
            OrderDTO order = orderService.createOrder(orderCreateDTO);
            return ResponseEntity.ok(order);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderDTO> getOrder(@PathVariable(name = "id") Long id) {
        OrderDTO order = orderService.getOrderById(id);
        if (order == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(order);
    }

    @GetMapping("/no/{orderNo}")
    public ResponseEntity<OrderDTO> getOrderByNo(@PathVariable(name = "orderNo") String orderNo) {
        OrderDTO order = orderService.getOrderByNo(orderNo);
        if (order == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(order);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<OrderDTO>> listOrdersByUserId(@PathVariable(name = "userId") Long userId) {
        return ResponseEntity.ok(orderService.listOrdersByUserId(userId));
    }
}
