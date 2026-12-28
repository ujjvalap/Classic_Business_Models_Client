package com.classicbusinessmodel.classicbusinessmodel.service;

import com.classicbusinessmodel.classicbusinessmodel.api.BackendApiClient;
import com.classicbusinessmodel.classicbusinessmodel.dto.CreateOrderRequest;
import com.classicbusinessmodel.classicbusinessmodel.dto.OrderDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.OrderItemRequest;
import com.classicbusinessmodel.classicbusinessmodel.dto.OrderPageDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Clean Java API client for the Orders module (/api/orders).
 */
@Service
public class OrderApiService {

    private final BackendApiClient api;
    private final RestClient restClient;

    @Autowired
    public OrderApiService(BackendApiClient apiClient) {
        this.api = apiClient;
        this.restClient = apiClient.restClient();
    }

    // 1. Get all orders
    public List<OrderDto> getAllOrders() {
        OrderDto[] orders = restClient.get()
                .uri("/api/orders")
                .retrieve()
                .body(OrderDto[].class);
        return orders == null ? List.of() : Arrays.asList(orders);
    }

    // 2. Get order by order number
    public OrderDto getOrderById(Integer orderNumber) {
        return restClient.get()
                .uri("/api/orders/{orderNumber}", orderNumber)
                .retrieve()
                .body(OrderDto.class);
    }

    // 3. Get paginated orders
    public OrderPageDto getPaginatedOrders(int page, int size) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/orders/paginated")
                        .queryParam("page", page)
                        .queryParam("size", size)
                        .build())
                .retrieve()
                .body(OrderPageDto.class);
    }

    // 4. Filter orders by status
    public OrderPageDto getOrdersByStatus(String status, int page, int size) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/orders/status/{status}/paginated")
                        .queryParam("page", page)
                        .queryParam("size", size)
                        .build(status))
                .retrieve()
                .body(OrderPageDto.class);
    }

    // 5. Get total amount of an order
    public BigDecimal getOrderTotal(Integer orderNumber) {
        return restClient.get()
                .uri("/api/orders/{orderNumber}/total", orderNumber)
                .retrieve()
                .body(BigDecimal.class);
    }

    // 6. Populate total amounts in Order Management table
    public void populateOrderTotals(List<OrderDto> orders) {
        for (OrderDto order : orders) {
            try {
                order.setTotalAmount(getOrderTotal(order.getOrderNumber()));
            } catch (Exception ignored) {
                order.setTotalAmount(null);
            }
        }
    }

    // 7. Get associated order details
    public List<OrderItemRequest> getOrderDetails(Integer orderNumber) {
        OrderItemRequest[] details = restClient.get()
                .uri("/api/orders/{orderNumber}/details", orderNumber)
                .retrieve()
                .body(OrderItemRequest[].class);
        if (details == null) {
            return List.of();
        }
        List<OrderItemRequest> items = Arrays.asList(details);
        for (OrderItemRequest item : items) {
            String resolvedCode = item.resolveProductCode();
            if ((item.getProductCode() == null || item.getProductCode().isBlank()) && !resolvedCode.isEmpty()) {
                item.setProductCode(resolvedCode);
            }
            item.setId(null);
        }
        return items;
    }

    // 8. Get complete order data for Edit and View popups
    public Map<String, Object> getCompleteOrder(Integer orderNumber) {
        OrderDto order = getOrderById(orderNumber);
        List<OrderItemRequest> items = getOrderDetails(orderNumber);
        BigDecimal total = getOrderTotal(orderNumber);
        if (order != null) {
            order.setTotalAmount(total);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("order", order);
        response.put("items", items);
        response.put("totalAmount", total != null ? total : calculateGrandTotal(items));
        return response;
    }

    // 9. Create order with products
    public void createOrder(CreateOrderRequest request) {
        restClient.post()
                .uri("/api/orders/with-items")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .toBodilessEntity();
    }

    // 10. Update existing order information
    public void updateOrder(Integer orderNumber, CreateOrderRequest request) {
        Map<String, Object> orderData = new LinkedHashMap<>();
        orderData.put("orderNumber", orderNumber);
        orderData.put("customerNumber", request.getCustomerNumber());
        orderData.put("orderDate", request.getOrderDate());
        orderData.put("requiredDate", request.getRequiredDate());
        orderData.put("shippedDate", request.getShippedDate());
        orderData.put("status", request.getStatus());
        orderData.put("comments", request.getComments());

        restClient.put()
                .uri("/api/orders/{orderNumber}", orderNumber)
                .contentType(MediaType.APPLICATION_JSON)
                .body(orderData)
                .retrieve()
                .toBodilessEntity();
    }

    // 11. Update associated order products
    public void updateOrderItems(Integer orderNumber, CreateOrderRequest request) {
        restClient.put()
                .uri("/api/orders/{orderNumber}/items", orderNumber)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request.getItems())
                .retrieve()
                .toBodilessEntity();
    }

    // 12. Update complete order
    public void updateCompleteOrder(Integer orderNumber, CreateOrderRequest request) {
        updateOrder(orderNumber, request);
        updateOrderItems(orderNumber, request);
    }

    public BigDecimal calculateLineTotal(OrderItemRequest item) {
        if (item == null || item.getQuantityOrdered() == null || item.getPriceEach() == null
                || item.getQuantityOrdered() <= 0 || item.getPriceEach().compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return item.getPriceEach().multiply(BigDecimal.valueOf(item.getQuantityOrdered()));
    }

    public BigDecimal calculateGrandTotal(List<OrderItemRequest> items) {
        if (items == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemRequest item : items) {
            total = total.add(calculateLineTotal(item));
        }
        return total;
    }

    public String extractError(Exception ex, String fallback) {
        return api.extractErrorMessage(ex, fallback);
    }

    public String getBackendUrl() {
        return api.getBackendUrl();
    }
}
