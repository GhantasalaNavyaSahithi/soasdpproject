package com.warehouse.product.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.warehouse.product.entity.Product;
import com.warehouse.product.exception.BadRequestException;
import com.warehouse.product.exception.ConflictException;
import com.warehouse.product.exception.ResourceNotFoundException;
import com.warehouse.product.repository.ProductRepository;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product not found with id: " + id));
    }

    public Product createProduct(Product product) {
        validate(product);
        normalize(product);

        productRepository.findBySku(product.getSku()).ifPresent(p -> {
            throw new ConflictException(
                    "A product with SKU '" + product.getSku()
                            + "' already exists");
        });

        product.setId(null);
        return productRepository.save(product);
    }

    public Product updateProduct(Long id, Product product) {
        Product existing = getProductById(id);

        validate(product);
        normalize(product);

        productRepository.findBySku(product.getSku()).ifPresent(p -> {
            if (!p.getId().equals(id)) {
                throw new ConflictException(
                        "A product with SKU '" + product.getSku()
                                + "' already exists");
            }
        });

        existing.setName(product.getName());
        existing.setSku(product.getSku());
        existing.setCategory(product.getCategory());
        existing.setPrice(product.getPrice());
        existing.setStock(product.getStock());
        existing.setStatus(product.getStatus());

        return productRepository.save(existing);
    }

    public void deleteProduct(Long id) {
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException(
                    "Product not found with id: " + id);
        }
        productRepository.deleteById(id);
    }

    // ---------------------------------------------------------
    // VALIDATION
    // ---------------------------------------------------------

    private void validate(Product product) {
        if (product == null) {
            throw new BadRequestException("Product details are required");
        }
        if (product.getName() == null || product.getName().isBlank()) {
            throw new BadRequestException("Product name is required");
        }
        if (product.getSku() == null || product.getSku().isBlank()) {
            throw new BadRequestException("Product SKU is required");
        }
        if (product.getPrice() == null || product.getPrice() < 0) {
            throw new BadRequestException(
                    "Product price must be zero or greater");
        }
        if (product.getStock() != null && product.getStock() < 0) {
            throw new BadRequestException("Product stock cannot be negative");
        }
    }

    private void normalize(Product product) {
        product.setName(product.getName().trim());
        product.setSku(product.getSku().trim());

        if (product.getStock() == null) {
            product.setStock(0);
        }
        if (product.getStatus() == null || product.getStatus().isBlank()) {
            product.setStatus("Active");
        }
    }
}
