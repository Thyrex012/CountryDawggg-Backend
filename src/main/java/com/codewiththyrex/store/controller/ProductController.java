package com.codewiththyrex.store.controller;

import com.codewiththyrex.store.dto.ProductResponse;
import com.codewiththyrex.store.entity.*;
import com.codewiththyrex.store.service.ImageStorageService;
import com.codewiththyrex.store.service.ProductService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final ImageStorageService imageStorageService;

    public ProductController(ProductService productService, ImageStorageService imageStorageService) {
        this.productService = productService;
        this.imageStorageService = imageStorageService;
    }

    // Entity -> response (builds imageUrl from the stored key)
    private ProductResponse toResponse(Product product) {
        return ProductResponse.from(product, imageStorageService::publicUrlFor);
    }

    // GET /api/products
    @GetMapping
    public List<ProductResponse> getAllProducts() {
        return productService.getAllProducts().stream().map(this::toResponse).toList();
    }

    // GET /api/products/5
    @GetMapping("/{id}")
    public ProductResponse getProductById(@PathVariable Long id) {
        return toResponse(productService.getProductById(id));
    }

    // GET /api/products/search?keyword=shirt
    @GetMapping("/search")
    public List<ProductResponse> searchProducts(@RequestParam String keyword) {
        return productService.searchProductsByName(keyword).stream().map(this::toResponse).toList();
    }

    // POST /api/products
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(@RequestBody CreateProductRequest request) {
        return toResponse(productService.createProduct(
                request.name(),
                request.description(),
                request.price(),
                request.gender(),
                request.category(),
                request.stock()
        ));
    }

    // POST /api/products/5/image  (multipart/form-data, field name "file")
    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProductResponse uploadImage(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return toResponse(productService.uploadProductImage(id, file));
    }

    // PUT /api/products/5
    @PutMapping("/{id}")
    public ProductResponse updateProduct(@PathVariable Long id, @RequestBody UpdateProductRequest request) {
        return toResponse(productService.updateProduct(
                id,
                request.name(),
                request.description(),
                request.price()
        ));
    }

    // PATCH /api/products/5/stock  (body: { "size": "M", "quantity": 50 })
    @PatchMapping("/{id}/stock")
    public ProductStock updateStock(@PathVariable Long id, @RequestBody UpdateStockRequest request) {
        return productService.updateStock(id, request.size(), request.quantity());
    }

    // PATCH /api/products/5/stock/adjust  (body: { "size": "M", "delta": -3 })
    @PatchMapping("/{id}/stock/adjust")
    public ProductStock adjustStock(@PathVariable Long id, @RequestBody AdjustStockRequest request) {
        return productService.adjustStock(id, request.size(), request.delta());
    }

    // PATCH /api/products/5/deactivate
    @PatchMapping("/{id}/deactivate")
    public ProductResponse deactivateProduct(@PathVariable Long id) {
        return toResponse(productService.deactivateProduct(id));
    }

    // PATCH /api/products/5/activate
    @PatchMapping("/{id}/activate")
    public ProductResponse activateProduct(@PathVariable Long id) {
        return toResponse(productService.activateProduct(id));
    }

    // --- Request body shapes (records) ---

    public record CreateProductRequest(String name, String description, BigDecimal price, Gender gender, ClothingCategory category, Map<Size, Integer> stock) {}

    public record UpdateProductRequest(String name, String description, BigDecimal price) {}

    public record UpdateStockRequest(Size size, int quantity) {}

    public record AdjustStockRequest(Size size, int delta) {}
}