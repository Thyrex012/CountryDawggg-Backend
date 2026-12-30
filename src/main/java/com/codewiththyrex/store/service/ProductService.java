package com.codewiththyrex.store.service;

import com.codewiththyrex.store.dto.ProductResponse;
import com.codewiththyrex.store.dto.ProductStockResponse;
import com.codewiththyrex.store.entity.*;
import com.codewiththyrex.store.exception.ProductNotFoundException;
import com.codewiththyrex.store.repository.ProductRepository;
import com.codewiththyrex.store.repository.ProductStockRepository;
import com.codewiththyrex.store.util.SkuGenerator;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductStockRepository productStockRepository;
    private final ImageStorageService imageStorageService;

    public ProductService(ProductRepository productRepository,
                          ProductStockRepository productStockRepository,
                          ImageStorageService imageStorageService) {
        this.productRepository = productRepository;
        this.productStockRepository = productStockRepository;
        this.imageStorageService = imageStorageService;
    }

    // --- ENTITY TO DTO ---

    private ProductResponse toResponse(Product product) {
        return ProductResponse.from(
                product,
                imageStorageService::publicUrlFor
        );
    }

    // ---- RETRIEVE THE PRODUCT STOCK ----
    public ProductStockResponse getProductStock(Long productId) {

        Map<Size, Integer> stock = productStockRepository
                .findByProduct_Id(productId)
                .stream()
                .collect(Collectors.toMap(ProductStock::getSize, ProductStock::getStockQuantity));

        return new ProductStockResponse(productId, stock);
    }


    // --- HELPER ---

    private Product findProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    // --- CREATE ---

    @CacheEvict(value = "product_cache", key = "'active'")
    public ProductResponse createProduct(String name, String description,
                                         BigDecimal price, Gender gender,
                                         ClothingCategory category,
                                         Map<Size, Integer> stockBySize) {

        long sequence = productRepository.countByGenderAndCategory(gender, category) + 1;
        String sku = SkuGenerator.generate(gender, category, sequence);

        Product product = new Product(name, description, price, sku, gender, category);

        stockBySize.forEach((size, quantity) -> {
            ProductStock stock = new ProductStock();
            stock.setSize(size);
            stock.setStockQuantity(quantity);
            product.addStock(stock);
        });

        Product savedProduct = productRepository.save(product);

        return toResponse(savedProduct);
    }

    // --- IMAGE ---

    @CacheEvict(value = "product_cache", key = "'active'")
    public ProductResponse uploadProductImage(Long id, MultipartFile file) {

        Product product = findProductById(id);

        // Upload first: if this throws, the DB row is untouched
        String newKey = imageStorageService.upload(product.getSku(), file);

        // Delete old image if its key has changed
        String oldKey = product.getImageKey();

        if (oldKey != null && !oldKey.equals(newKey)) {
            imageStorageService.delete(oldKey);
        }

        product.setImageKey(newKey);

        Product savedProduct = productRepository.save(product);

        return toResponse(savedProduct);
    }

    // --- READS ---

    public List<ProductResponse> getAllProducts() {
        return productRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Cacheable(value = "product_cache", key = "'active'")
    public List<ProductResponse> getAllActiveProducts() {
        return productRepository.findByActiveTrue()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public ProductResponse getProductById(Long id) {
        return toResponse(findProductById(id));
    }

    public List<ProductResponse> searchProductsByName(String keyword) {
        return productRepository.findByNameContainingIgnoreCase(keyword)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<ProductStock> getLowStockProducts(int threshold) {
        return productStockRepository.findByStockQuantityLessThan(threshold);
    }

    // --- UPDATE ---

    @CacheEvict(value = "product_cache", key = "'active'")
    public ProductResponse updateProduct(Long id, String name,
                                         String description, BigDecimal price) {

        Product product = findProductById(id);

        product.setName(name);
        product.setDescription(description);
        product.setPrice(price);

        Product savedProduct = productRepository.save(product);

        return toResponse(savedProduct);
    }

    // Overwrite stock to an exact value for a given product + size
    public ProductStock updateStock(Long productId, Size size, int newQuantity) {

        ProductStock stock = productStockRepository
                .findByProduct_IdAndSize(productId, size)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No stock entry for product id: " + productId + ", size: " + size));

        stock.setStockQuantity(newQuantity);

        return productStockRepository.save(stock);
    }

    // Apply a relative change to stock for a given product + size
    public ProductStock adjustStock(Long productId, Size size, int delta) {

        ProductStock stock = productStockRepository
                .findByProduct_IdAndSize(productId, size)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No stock entry for product id: " + productId + ", size: " + size));

        int newQuantity = stock.getStockQuantity() + delta;

        if (newQuantity < 0) {
            throw new IllegalArgumentException(
                    "Insufficient stock for product id: " + productId + ", size: " + size);
        }

        stock.setStockQuantity(newQuantity);

        return productStockRepository.save(stock);
    }

    // --- ACTIVATE / DEACTIVATE ---

    @CacheEvict(value = "product_cache", key = "'active'")
    public ProductResponse deactivateProduct(Long id) {

        Product product = findProductById(id);

        product.setActive(false);

        Product savedProduct = productRepository.save(product);

        return toResponse(savedProduct);
    }

    @CacheEvict(value = "product_cache", key = "'active'")
    public ProductResponse activateProduct(Long id) {

        Product product = findProductById(id);

        product.setActive(true);

        Product savedProduct = productRepository.save(product);

        return toResponse(savedProduct);
    }
}