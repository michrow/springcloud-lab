package com.example.provider.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.provider.dto.OrderCreateDTO;
import com.example.provider.dto.OrderDTO;
import com.example.provider.entity.OrderInfo;

import java.util.List;

public interface OrderService extends IService<OrderInfo> {
    OrderDTO createOrder(OrderCreateDTO orderCreateDTO);
    OrderDTO getOrderById(Long id);
    OrderDTO getOrderByNo(String orderNo);
    List<OrderDTO> listOrdersByUserId(Long userId);
}
