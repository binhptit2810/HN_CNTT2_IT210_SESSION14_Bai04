package com.attraction.session14_bai04.service;

import com.attraction.session14_bai04.dto.CreateProductRequest;
import com.attraction.session14_bai04.dto.ProductResponse;
import com.attraction.session14_bai04.entity.Product;
import com.attraction.session14_bai04.exception.NotFoundException;
import com.attraction.session14_bai04.repository.ProductRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        Product product = new Product();
        product.setSku(request.sku());
        product.setName(request.name());
        product.setStockAvailable(request.stockAvailable());
        product.setActive(true);

        return toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> list() {
        return productRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public ProductResponse deactivate(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Product not found: " + productId));
        product.setActive(false);
        return toResponse(product);
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getStockAvailable(),
                product.getActive()
        );
    }
}

