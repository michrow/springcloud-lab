package com.example.provider.utils;

import java.time.LocalDateTime;
import java.util.UUID;

public class OrderUtils {

    public static String generateOrderNo() {
        return "ORD" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    public static LocalDateTime getCurrentTime() {
        return LocalDateTime.now();
    }

    public static String maskOrderNo(String orderNo) {
        if (orderNo == null || orderNo.length() < 8) {
            return orderNo;
        }
        return orderNo.substring(0, 4) + "****" + orderNo.substring(orderNo.length() - 4);
    }

    public static boolean isValidOrderNo(String orderNo) {
        if (orderNo == null || orderNo.isEmpty()) {
            return false;
        }
        return orderNo.startsWith("ORD") && orderNo.length() >= 10;
    }

    public static String formatOrderStatus(Integer status) {
        if (status == null) {
            return "未知状态";
        }
        return switch (status) {
            case 0 -> "待支付";
            case 1 -> "已支付";
            case 2 -> "已发货";
            case 3 -> "已完成";
            case 4 -> "已取消";
            default -> "未知状态";
        };
    }
}