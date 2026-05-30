package com.example.provider.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.provider.dto.OrderCreateDTO;
import com.example.provider.dto.OrderDTO;
import com.example.provider.entity.OrderInfo;
import com.example.provider.entity.OrderItem;
import com.example.provider.entity.Product;
import com.example.provider.mapper.OrderInfoMapper;
import com.example.provider.mapper.OrderItemMapper;
import com.example.provider.service.OrderService;
import com.example.provider.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class OrderServiceImpl extends ServiceImpl<OrderInfoMapper, OrderInfo> implements OrderService {

    @Autowired
    private OrderItemMapper orderItemMapper;
    @Autowired
    private ProductService productService;

    @Override
    @Transactional
    public OrderDTO createOrder(OrderCreateDTO orderCreateDTO) {
        OrderInfo orderInfo = new OrderInfo();
        orderInfo.setOrderNo(generateOrderNo());
        orderInfo.setUserId(orderCreateDTO.getUserId());
        orderInfo.setRemark(orderCreateDTO.getRemark());
        orderInfo.setStatus(0);
        orderInfo.setCreateTime(LocalDateTime.now());
        orderInfo.setUpdateTime(LocalDateTime.now());

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        for (OrderCreateDTO.OrderItemDTO itemDTO : orderCreateDTO.getItems()) {
            Product product = productService.getById(itemDTO.getProductId());
            if (product == null) {
                throw new RuntimeException("商品不存在: " + itemDTO.getProductId());
            }
            if (product.getStock() < itemDTO.getQuantity()) {
                throw new RuntimeException("库存不足: " + product.getName());
            }

            productService.reduceStock(itemDTO.getProductId(), itemDTO.getQuantity());

            BigDecimal subTotal = product.getPrice().multiply(BigDecimal.valueOf(itemDTO.getQuantity()));
            totalAmount = totalAmount.add(subTotal);

            OrderItem orderItem = new OrderItem();
            orderItem.setOrderId(orderInfo.getId());
            orderItem.setProductId(product.getId());
            orderItem.setProductName(product.getName());
            orderItem.setPrice(product.getPrice());
            orderItem.setQuantity(itemDTO.getQuantity());
            orderItem.setSubTotal(subTotal);
            orderItem.setCreateTime(LocalDateTime.now());
            orderItem.setUpdateTime(LocalDateTime.now());
            orderItems.add(orderItem);
        }

        orderInfo.setTotalAmount(totalAmount);
        save(orderInfo);

        for (OrderItem item : orderItems) {
            item.setOrderId(orderInfo.getId());
        }
        orderItemMapper.insertBatch(orderItems);

        return getOrderById(orderInfo.getId());
    }

    @Override
    public OrderDTO getOrderById(Long id) {
        OrderInfo orderInfo = getById(id);
        if (orderInfo == null) {
            return null;
        }
        return convertToDTO(orderInfo);
    }

    @Override
    public OrderDTO getOrderByNo(String orderNo) {
        LambdaQueryWrapper<OrderInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderInfo::getOrderNo, orderNo);
        OrderInfo orderInfo = getOne(wrapper);
        if (orderInfo == null) {
            return null;
        }
        return convertToDTO(orderInfo);
    }

    @Override
    public List<OrderDTO> listOrdersByUserId(Long userId) {
        LambdaQueryWrapper<OrderInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderInfo::getUserId, userId);
        return list(wrapper).stream().map(this::convertToDTO).collect(Collectors.toList());
    }

    private OrderDTO convertToDTO(OrderInfo orderInfo) {
        OrderDTO dto = new OrderDTO();
        dto.setId(orderInfo.getId());
        dto.setOrderNo(orderInfo.getOrderNo());
        dto.setUserId(orderInfo.getUserId());
        dto.setTotalAmount(orderInfo.getTotalAmount());
        dto.setStatus(orderInfo.getStatus());
        dto.setStatusDesc(getStatusDesc(orderInfo.getStatus()));
        dto.setRemark(orderInfo.getRemark());
        dto.setCreateTime(orderInfo.getCreateTime());

        LambdaQueryWrapper<OrderItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.eq(OrderItem::getOrderId, orderInfo.getId());
        List<OrderItem> items = orderItemMapper.selectList(itemWrapper);

        dto.setItems(items.stream().map(item -> {
            OrderDTO.OrderItemDTO itemDTO = new OrderDTO.OrderItemDTO();
            itemDTO.setProductId(item.getProductId());
            itemDTO.setProductName(item.getProductName());
            itemDTO.setPrice(item.getPrice());
            itemDTO.setQuantity(item.getQuantity());
            itemDTO.setSubTotal(item.getSubTotal());
            return itemDTO;
        }).collect(Collectors.toList()));

        return dto;
    }

    private String getStatusDesc(Integer status) {
        return switch (status) {
            case 0 -> "待支付";
            case 1 -> "已支付";
            case 2 -> "已发货";
            case 3 -> "已完成";
            case 4 -> "已取消";
            default -> "未知";
        };
    }

    private String generateOrderNo() {
        return "ORD" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
