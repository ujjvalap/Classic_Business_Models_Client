package com.classicbusinessmodel.classicbusinessmodel.service;

import com.classicbusinessmodel.classicbusinessmodel.api.BackendApiClient;
import com.classicbusinessmodel.classicbusinessmodel.dto.ProductDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.ProductLineDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.ProductPageDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

/**
 * Clean Java API client for Product Categories (/api/v1/product-lines) and Products (/api/v1/products).
 */
@Service
public class ProductApiService {

    private final BackendApiClient api;
    private final RestClient restClient;

    @Autowired
    public ProductApiService(BackendApiClient apiClient) {
        this.api = apiClient;
        this.restClient = apiClient.restClient();
    }

    // 1. Get all product lines (optionally filtered by search keyword)
    public List<ProductLineDto> getProductLines(String search) {
        List<ProductLineDto> lines = api.getList("/api/v1/product-lines", ProductLineDto.class);
        String keyword = search == null ? "" : search.trim().toLowerCase();
        List<ProductLineDto> filtered = new ArrayList<>();
        for (ProductLineDto line : lines) {
            String name = line.getProductLine();
            if (name != null && !name.isBlank() && (keyword.isEmpty() || name.toLowerCase().contains(keyword))) {
                filtered.add(line);
            }
        }
        return filtered;
    }

    // 2. Get paginated products for a specific category
    public ProductPageDto getProductsByLine(String productLine, int page, int size, String search) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, size);
        String cleanSearch = search == null ? "" : search.trim();

        ProductPageDto result = restClient.get()
                .uri(b -> {
                    b.path("/api/v1/products/by-line/{productLine}")
                            .queryParam("page", safePage)
                            .queryParam("size", safeSize);
                    if (!cleanSearch.isEmpty()) {
                        b.queryParam("search", cleanSearch);
                    }
                    return b.build(productLine);
                })
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(ProductPageDto.class);
        return result == null ? new ProductPageDto() : result;
    }

    // 3. Get single product details by product code
    public ProductDto getProductByCode(String productCode) {
        return api.getOne("/api/v1/products/{productCode}", ProductDto.class, productCode);
    }

    // 4. Create new vehicle/product
    public void createProduct(ProductDto product) {
        restClient.post()
                .uri("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body(product)
                .retrieve()
                .toBodilessEntity();
    }

    // 5. Update existing vehicle/product
    public void updateProduct(String productCode, ProductDto product) {
        restClient.put()
                .uri("/api/v1/products/{productCode}", productCode)
                .contentType(MediaType.APPLICATION_JSON)
                .body(product)
                .retrieve()
                .toBodilessEntity();
    }

    public String extractError(Exception ex, String fallback) {
        return api.extractErrorMessage(ex, fallback);
    }

    public String getBackendUrl() {
        return api.getBackendUrl();
    }
}
