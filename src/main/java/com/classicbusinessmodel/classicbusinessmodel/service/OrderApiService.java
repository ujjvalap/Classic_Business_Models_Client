
package com.classicbusinessmodel.classicbusinessmodel.service;

import com.classicbusinessmodel.classicbusinessmodel.dto.OrderDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.OrderPageDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.CreateOrderRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@Service
public class OrderApiService {

    private final RestClient restClient;

    public OrderApiService(
            @Value("${backend.base-url:http://localhost:8080}")
            String backendUrl) {

        this.restClient = RestClient.builder()
                .baseUrl(backendUrl)
                .build();
    }

    // 1. Get all orders

    public List<OrderDto> getAllOrders() {

        OrderDto[] orders = restClient.get()
                .uri("/api/orders")
                .retrieve()
                .body(OrderDto[].class);

        return orders == null
                ? List.of()
                : Arrays.asList(orders);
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

    public OrderPageDto getOrdersByStatus(
            String status, int page, int size) {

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
                .uri("/api/orders/{orderNumber}/total",
                        orderNumber)
                .retrieve()
                .body(BigDecimal.class);
    }

    // 6. Populate total amounts in Order Management table

    public void populateOrderTotals(List<OrderDto> orders) {

        for (OrderDto order : orders) {

            BigDecimal total =
                    getOrderTotal(order.getOrderNumber());

            order.setTotalAmount(total);
        }
    }

    // 7. Get associated order details

    public List<?> getOrderDetails(Integer orderNumber) {

        List<?> details = restClient.get()
                .uri("/api/orders/{orderNumber}/details",
                        orderNumber)
                .retrieve()
                .body(List.class);

        return details == null
                ? List.of()
                : details;
    }

    // 8. Get complete order data for Edit and View popups

    public Map<String, Object> getCompleteOrder(
            Integer orderNumber) {

        OrderDto order = getOrderById(orderNumber);

        List<?> items = getOrderDetails(orderNumber);

        BigDecimal total = getOrderTotal(orderNumber);

        order.setTotalAmount(total);

        Map<String, Object> response =
                new LinkedHashMap<>();

        response.put("order", order);
        response.put("items", items);
        response.put("totalAmount", total);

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

    public void updateOrder(
            Integer orderNumber,
            CreateOrderRequest request) {

        Map<String, Object> orderData =
                new LinkedHashMap<>();

        orderData.put("orderNumber", orderNumber);

        orderData.put("customerNumber",
                request.getCustomerNumber());

        orderData.put("orderDate",
                request.getOrderDate());

        orderData.put("requiredDate",
                request.getRequiredDate());

        orderData.put("shippedDate",
                request.getShippedDate());

        orderData.put("status",
                request.getStatus());

        orderData.put("comments",
                request.getComments());

        restClient.put()
                .uri("/api/orders/{orderNumber}",
                        orderNumber)
                .contentType(MediaType.APPLICATION_JSON)
                .body(orderData)
                .retrieve()
                .toBodilessEntity();
    }

    // 11. Update associated order products

    public void updateOrderItems(
            Integer orderNumber,
            CreateOrderRequest request) {

        restClient.put()
                .uri("/api/orders/{orderNumber}/items",
                        orderNumber)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request.getItems())
                .retrieve()
                .toBodilessEntity();
    }

    // 12. Update complete order

    public void updateCompleteOrder(
            Integer orderNumber,
            CreateOrderRequest request) {

        updateOrder(orderNumber, request);

        updateOrderItems(orderNumber, request);
    }
}
