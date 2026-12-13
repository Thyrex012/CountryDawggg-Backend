package com.codewiththyrex.store.service;

import com.codewiththyrex.store.entity.*;
import com.codewiththyrex.store.exception.ProductNotFoundException;
import com.codewiththyrex.store.repository.ProductRepository;
import com.codewiththyrex.store.repository.ProductStockRepository;
import com.codewiththyrex.store.util.SkuGenerator;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class ProductService {
    private final ProductRepository productRepository;
    private final ProductStockRepository productStockRepository;
    private final ImageStorageService imageStorageService;   // NEW

    public ProductService(ProductRepository productRepository,
                          ProductStockRepository productStockRepository,
                          ImageStorageService imageStorageService) {   // NEW
        this.productRepository = productRepository;
        this.productStockRepository = productStockRepository;
        this.imageStorageService = imageStorageService;
    }

    // --- CREATE ---

    public Product createProduct(String name, String description, BigDecimal price,
                                 Gender gender, ClothingCategory category,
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

        return productRepository.save(product);
    }

    // --- IMAGE (NEW) ---

    public Product uploadProductImage(Long id, MultipartFile file) {
        Product product = getProductById(id);

        // Upload first: if this throws, the DB row is untouched
        String newKey = imageStorageService.upload(product.getSku(), file);

        // If the extension changed (e.g. old .jpg, new .png), remove the orphaned old object
        String oldKey = product.getImageKey();
        if (oldKey != null && !oldKey.equals(newKey)) {
            imageStorageService.delete(oldKey);
        }

        product.setImageKey(newKey);
        return productRepository.save(product);
    }

    // --- READS ---

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    public List<Product> searchProductsByName(String keyword) {
        return productRepository.findByNameContainingIgnoreCase(keyword);
    }

    public List<ProductStock> getLowStockProducts(int threshold) {
        return productStockRepository.findByStockQuantityLessThan(threshold);
    }

    // --- Update ---

    public Product updateProduct(Long id, String name, String description, BigDecimal price) {
        Product product = getProductById(id);
        product.setName(name);
        product.setDescription(description);
        product.setPrice(price);
        return productRepository.save(product);
    }

    // Overwrite stock to an exact value for a given product + size
    public ProductStock updateStock(Long productId, Size size, int newQuantity) {
        ProductStock stock = productStockRepository.findByProduct_IdAndSize(productId, size)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No stock entry for product id: " + productId + ", size: " + size));

        stock.setStockQuantity(newQuantity);
        return productStockRepository.save(stock);
    }

    // Apply a relative change to stock for a given product + size
    public ProductStock adjustStock(Long productId, Size size, int delta) {
        ProductStock stock = productStockRepository.findByProduct_IdAndSize(productId, size)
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

    // --- Activate / Deactivate ---

    public Product deactivateProduct(Long id) {
        Product product = getProductById(id);
        product.setActive(false);
        return productRepository.save(product);
    }

    public Product activateProduct(Long id) {
        Product product = getProductById(id);
        product.setActive(true);
        return productRepository.save(product);
    }
}