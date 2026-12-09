
package com.classicbusinessmodel.classicbusinessmodel.controller;

import com.classicbusinessmodel.classicbusinessmodel.dto.OrderDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.OrderPageDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.CreateOrderRequest;
import com.classicbusinessmodel.classicbusinessmodel.dto.OrderItemRequest;
import com.classicbusinessmodel.classicbusinessmodel.service.OrderApiService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.Locale;

@Controller
public class OrderPageController {

    private final OrderApiService orderApiService;

    public OrderPageController(
            OrderApiService orderApiService) {

        this.orderApiService = orderApiService;
    }


    // =====================================
    // 1. ORDER MANAGEMENT PAGE
    // =====================================

    @GetMapping("/orders")
    public String orders(

            @RequestParam(
                    name = "page",
                    defaultValue = "0")
            int page,

            @RequestParam(
                    name = "orderNumber",
                    required = false)
            Integer orderNumber,

            @RequestParam(
                    name = "status",
                    defaultValue = "")
            String status,

            Model model) {

        int size = 10;

        page = Math.max(0, page);

        List<OrderDto> orders;

        // Search by Order Number

        if (orderNumber != null) {

            orders = List.of();

            try {

                OrderDto order =
                        orderApiService.getOrderById(
                                orderNumber);

                if (order != null &&
                        (status.isBlank() ||
                                status.equalsIgnoreCase(
                                        order.getStatus()))) {

                    orders = List.of(order);
                }

            } catch (HttpClientErrorException.NotFound e) {

                orders = List.of();
            }

            model.addAttribute("currentPage", 0);

            model.addAttribute(
                    "totalPages",
                    orders.isEmpty() ? 0 : 1);

            model.addAttribute(
                    "totalElements",
                    orders.size());

        } else {

            OrderPageDto orderPage;

            // Filter by Status

            if (!status.isBlank()) {

                orderPage =
                        orderApiService.getOrdersByStatus(
                                status, page, size);

            } else {

                // Fetch Paginated Orders

                orderPage =
                        orderApiService.getPaginatedOrders(
                                page, size);
            }

            orders = orderPage.getContent() == null
                    ? List.of()
                    : orderPage.getContent();

            model.addAttribute(
                    "currentPage",
                    orderPage.getPage().getNumber());

            model.addAttribute(
                    "totalPages",
                    orderPage.getPage().getTotalPages());

            model.addAttribute(
                    "totalElements",
                    orderPage.getPage().getTotalElements());
        }

        // Calculate Order Totals

        orderApiService.populateOrderTotals(orders);

        model.addAttribute("orders", orders);

        model.addAttribute(
                "searchOrderNumber", orderNumber);

        model.addAttribute(
                "selectedStatus", status);

        return "Orders";
    }


    // =====================================
    // 2. FETCH DATA FOR EDIT AND VIEW POPUPS
    // =====================================

    @GetMapping("/orders/data/{orderNumber}")
    @ResponseBody
    public ResponseEntity<?> getOrderData(

            @PathVariable("orderNumber")
            Integer orderNumber) {

        try {

            Map<String, Object> orderData =
                    orderApiService.getCompleteOrder(
                            orderNumber);

            return ResponseEntity.ok(orderData);

        } catch (HttpClientErrorException.NotFound e) {

            return ResponseEntity.status(
                            HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "message",
                            "Order not found."));

        } catch (RestClientException e) {

            return ResponseEntity.status(
                            HttpStatus.BAD_GATEWAY)
                    .body(Map.of(
                            "message",
                            "Unable to fetch order details."));
        }
    }


    // =====================================
    // 3. CREATE ORDER FROM ADD POPUP
    // =====================================

    @PostMapping("/orders/create")
    @ResponseBody
    public ResponseEntity<?> createOrder(

            @RequestBody CreateOrderRequest request) {

        String validationError = validateOrder(request);

        if (validationError != null) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            validationError));
        }

        try {

            orderApiService.createOrder(request);

            return ResponseEntity.status(
                            HttpStatus.CREATED)
                    .body(Map.of(
                            "message",
                            "Order created successfully!",
                            "orderNumber",
                            request.getOrderNumber()));

        } catch (HttpClientErrorException.Conflict e) {

            return ResponseEntity.status(
                            HttpStatus.CONFLICT)
                    .body(Map.of(
                            "message",
                            "Order number already exists."));

        } catch (HttpClientErrorException e) {

            return ResponseEntity.status(e.getStatusCode())
                    .body(Map.of(
                            "message",
                            "Invalid order information. "
                                    + "Check customer and product codes."));

        } catch (RestClientException e) {

            return ResponseEntity.status(
                            HttpStatus.BAD_GATEWAY)
                    .body(Map.of(
                            "message",
                            "Unable to confirm order creation. "
                                    + "Check the order list before retrying."));
        }
    }


    // =====================================
    // 4. UPDATE ORDER FROM EDIT POPUP
    // =====================================

    @PutMapping("/orders/update/{orderNumber}")
    @ResponseBody
    public ResponseEntity<?> updateOrder(

            @PathVariable("orderNumber")
            Integer orderNumber,

            @RequestBody CreateOrderRequest request) {

        if (request == null ||
                !orderNumber.equals(
                        request.getOrderNumber())) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Order number cannot be changed."));
        }

        String validationError = validateOrder(request);

        if (validationError != null) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            validationError));
        }

        // Update order information first

        try {

            orderApiService.updateOrder(
                    orderNumber, request);

        } catch (HttpClientErrorException.NotFound e) {

            return ResponseEntity.status(
                            HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "message",
                            "Order not found."));

        } catch (HttpClientErrorException e) {

            return ResponseEntity.status(e.getStatusCode())
                    .body(Map.of(
                            "message",
                            "Invalid order information."));

        } catch (RestClientException e) {

            return ResponseEntity.status(
                            HttpStatus.BAD_GATEWAY)
                    .body(Map.of(
                            "message",
                            "Unable to confirm order update. "
                                    + "Check the current order before retrying."));
        }

        // Update associated order products

        try {

            orderApiService.updateOrderItems(
                    orderNumber, request);

        } catch (RestClientException e) {

            return ResponseEntity.status(
                            HttpStatus.BAD_GATEWAY)
                    .body(Map.of(
                            "message",
                            "Order information was updated, "
                                    + "but the product update could not "
                                    + "be confirmed. Reopen the order "
                                    + "before retrying."));
        }

        return ResponseEntity.ok(Map.of(
                "message",
                "Order updated successfully!",
                "orderNumber",
                orderNumber));
    }


    // =====================================
    // 5. ORDER VALIDATION
    // =====================================

    private String validateOrder(
            CreateOrderRequest request) {

        if (request == null) {

            return "Order information is required.";
        }

        // Validate Order Number

        if (request.getOrderNumber() == null ||
                request.getOrderNumber() <= 0) {

            return "Enter a valid order number.";
        }

        // Validate Customer Number

        if (request.getCustomerNumber() == null ||
                request.getCustomerNumber() <= 0) {

            return "Enter a valid customer number.";
        }

        // Validate Order Date

        if (request.getOrderDate() == null) {

            return "Order date is required.";
        }

        // Validate Required Date

        if (request.getRequiredDate() == null) {

            return "Required date is required.";
        }

        if (request.getRequiredDate()
                .isBefore(request.getOrderDate())) {

            return "Required date cannot be before order date.";
        }

        // Validate Shipped Date

        if (request.getShippedDate() != null &&
                request.getShippedDate()
                        .isBefore(request.getOrderDate())) {

            return "Shipped date cannot be before order date.";
        }

        // Validate Status

        List<String> validStatuses = List.of(

                "Shipped",
                "In Process",
                "Cancelled",
                "Resolved",
                "On Hold",
                "Disputed"
        );

        if (request.getStatus() == null ||
                !validStatuses.contains(
                        request.getStatus())) {

            return "Select a valid order status.";
        }

        if ("Shipped".equals(request.getStatus()) &&
                request.getShippedDate() == null) {

            return "Shipped date is required for shipped orders.";
        }

        // Validate Product List

        if (request.getItems() == null ||
                request.getItems().isEmpty()) {

            return "Add at least one product.";
        }

        if (request.getItems().size() > 256) {

            return "Maximum 256 products are allowed.";
        }

        Set<String> productCodes = new HashSet<>();

        // Validate Individual Products

        for (OrderItemRequest item : request.getItems()) {

            if (item == null ||
                    item.getProductCode() == null ||
                    item.getProductCode().isBlank()) {

                return "Product code is required.";
            }

            String productCode =
                    item.getProductCode().trim();

            item.setProductCode(productCode);

            if (productCode.length() > 15) {

                return "Product code cannot exceed 15 characters.";
            }

            // Prevent Duplicate Products

            if (!productCodes.add(
                    productCode.toUpperCase(Locale.ROOT))) {

                return "Duplicate product code: "
                        + productCode;
            }

            // Validate Quantity

            if (item.getQuantityOrdered() == null ||
                    item.getQuantityOrdered() <= 0) {

                return "Quantity must be greater than zero.";
            }

            // Validate Price

            if (item.getPriceEach() == null ||
                    item.getPriceEach()
                            .compareTo(BigDecimal.ZERO) <= 0) {

                return "Price must be greater than zero.";
            }

            if (item.getPriceEach()
                    .stripTrailingZeros().scale() > 2) {

                return "Price can have maximum two decimal places.";
            }

            if (item.getPriceEach().compareTo(
                    new BigDecimal("99999999.99")) > 0) {

                return "Price exceeds the allowed limit.";
            }
        }

        return null;
    }
}
