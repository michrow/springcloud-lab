package com.example.provider.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.provider.dto.ProductDTO;
import com.example.provider.entity.Product;
import com.example.provider.mapper.ProductMapper;
import com.example.provider.service.ProductService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements ProductService {

    @Override
    public List<ProductDTO> listProducts() {
        return list().stream().map(this::convertToDTO).collect(Collectors.toList());
    }

    @Override
    public ProductDTO getProductById(Long id) {
        Product product = getById(id);
        return product != null ? convertToDTO(product) : null;
    }

    @Override
    @Transactional
    public boolean createProduct(ProductDTO productDTO) {
        Product product = convertToEntity(productDTO);
        product.setStatus(1);
        return save(product);
    }

    @Override
    @Transactional
    public boolean updateProduct(ProductDTO productDTO) {
        Product product = convertToEntity(productDTO);
        return updateById(product);
    }

    @Override
    @Transactional
    public boolean deleteProduct(Long id) {
        return removeById(id);
    }

    @Override
    @Transactional
    public boolean reduceStock(Long productId, Integer quantity) {
        Product product = getById(productId);
        if (product == null || product.getStock() < quantity) {
            return false;
        }
        product.setStock(product.getStock() - quantity);
        return updateById(product);
    }

    private ProductDTO convertToDTO(Product product) {
        ProductDTO dto = new ProductDTO();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setPrice(product.getPrice());
        dto.setStock(product.getStock());
        dto.setDescription(product.getDescription());
        dto.setCategory(product.getCategory());
        dto.setStatus(product.getStatus());
        return dto;
    }

    private Product convertToEntity(ProductDTO dto) {
        Product product = new Product();
        product.setId(dto.getId());
        product.setName(dto.getName());
        product.setPrice(dto.getPrice());
        product.setStock(dto.getStock());
        product.setDescription(dto.getDescription());
        product.setCategory(dto.getCategory());
        product.setStatus(dto.getStatus());
        return product;
    }
}
