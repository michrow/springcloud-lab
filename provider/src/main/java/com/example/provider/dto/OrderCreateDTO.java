package com.example.provider.dto;

import lombok.Data;

import java.util.List;

@Data
public class OrderCreateDTO {
    private Long userId;
    private String remark;
    private List<OrderItemDTO> items;

    @Data
    public static class OrderItemDTO {
        private Long productId;
        private Integer quantity;
    }
}
