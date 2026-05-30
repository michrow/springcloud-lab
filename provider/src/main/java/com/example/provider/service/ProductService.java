package com.example.provider.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.provider.dto.ProductDTO;
import com.example.provider.entity.Product;

import java.util.List;

public interface ProductService extends IService<Product> {
    List<ProductDTO> listProducts();
    ProductDTO getProductById(Long id);
    boolean createProduct(ProductDTO productDTO);
    boolean updateProduct(ProductDTO productDTO);
    boolean deleteProduct(Long id);
    boolean reduceStock(Long productId, Integer quantity);
}
