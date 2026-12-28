package com.classicbusinessmodel.classicbusinessmodel.controller;

import com.classicbusinessmodel.classicbusinessmodel.dto.CreateOrderRequest;
import com.classicbusinessmodel.classicbusinessmodel.dto.OrderDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.OrderItemRequest;
import com.classicbusinessmodel.classicbusinessmodel.dto.OrderPageDto;
import com.classicbusinessmodel.classicbusinessmodel.service.OrderApiService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pure Spring MVC controller for Order Management (zero JavaScript required).
 */
@Controller
public class OrderPageController {

    private static final int PAGE_SIZE = 10;
    private static final int MAX_ITEMS = 256;
    private static final List<String> ORDER_STATUSES = List.of(
            "In Process", "Shipped", "Cancelled", "Resolved", "On Hold", "Disputed");

    private final OrderApiService orderApiService;

    public OrderPageController(OrderApiService orderApiService) {
        this.orderApiService = orderApiService;
    }

    @GetMapping("/orders")
    public String orders(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "orderNumber", required = false) Integer orderNumber,
            @RequestParam(name = "status", defaultValue = "") String status,
            @RequestParam(name = "modal", required = false) String modal,
            @RequestParam(name = "editOrder", required = false) Integer editOrder,
            Model model) {

        loadOrderTable(page, orderNumber, status, model);
        model.addAttribute("statuses", ORDER_STATUSES);

        if ("view".equalsIgnoreCase(modal) && editOrder != null) {
            prepareViewModal(editOrder, model);
        } else if ("add".equalsIgnoreCase(modal)) {
            prepareAddModal(model);
        } else if ("edit".equalsIgnoreCase(modal) && editOrder != null) {
            prepareEditModal(editOrder, model);
        }
        return "order/order-list";
    }

    @PostMapping("/orders/save")
    public String saveOrder(
            @ModelAttribute("orderForm") CreateOrderRequest orderForm,
            @RequestParam(name = "isEdit", defaultValue = "false") boolean isEdit,
            @RequestParam(name = "existingCount", defaultValue = "0") int existingCount,
            @RequestParam(name = "formAction", defaultValue = "save") String formAction,
            @RequestParam(name = "filterPage", defaultValue = "0") int filterPage,
            @RequestParam(name = "filterOrderNumber", required = false) Integer filterOrderNumber,
            @RequestParam(name = "filterStatus", defaultValue = "") String filterStatus,
            Model model,
            RedirectAttributes redirectAttributes) {

        ensureAtLeastOneItem(orderForm);

        if ("addItem".equals(formAction)) {
            if (orderForm.getItems().size() >= MAX_ITEMS) {
                return reopenFormModal(orderForm, isEdit, existingCount, filterPage, filterOrderNumber,
                        filterStatus, "Maximum 256 product rows allowed.", model);
            }
            orderForm.getItems().add(newDefaultItem());
            return reopenFormModal(orderForm, isEdit, existingCount, filterPage, filterOrderNumber,
                    filterStatus, null, model);
        }

        if (formAction.startsWith("removeItem:")) {
            int idx = parseIndex(formAction.substring("removeItem:".length()));
            if (idx >= existingCount && idx >= 0 && idx < orderForm.getItems().size() && orderForm.getItems().size() > 1) {
                orderForm.getItems().remove(idx);
            }
            return reopenFormModal(orderForm, isEdit, existingCount, filterPage, filterOrderNumber,
                    filterStatus, null, model);
        }

        if (orderForm.getComments() != null && orderForm.getComments().isBlank()) {
            orderForm.setComments(null);
        }

        String validationError = validateOrder(orderForm);
        if (validationError != null) {
            return reopenFormModal(orderForm, isEdit, existingCount, filterPage, filterOrderNumber,
                    filterStatus, validationError, model);
        }

        try {
            if (isEdit) {
                orderApiService.updateOrder(orderForm.getOrderNumber(), orderForm);
                orderApiService.updateOrderItems(orderForm.getOrderNumber(), orderForm);
            } else {
                orderApiService.createOrder(orderForm);
            }
            redirectAttributes.addFlashAttribute("successMessage",
                    isEdit ? "Order updated successfully!" : "Order created successfully!");
            return "redirect:/orders?orderNumber=" + orderForm.getOrderNumber();
        } catch (HttpClientErrorException.Conflict e) {
            return reopenFormModal(orderForm, isEdit, existingCount, filterPage, filterOrderNumber,
                    filterStatus, "Order number already exists.", model);
        } catch (HttpClientErrorException.NotFound e) {
            return reopenFormModal(orderForm, isEdit, existingCount, filterPage, filterOrderNumber,
                    filterStatus, "Order not found.", model);
        } catch (HttpClientErrorException e) {
            return reopenFormModal(orderForm, isEdit, existingCount, filterPage, filterOrderNumber,
                    filterStatus, "Invalid order information. Check customer and product codes.", model);
        } catch (RestClientException e) {
            return reopenFormModal(orderForm, isEdit, existingCount, filterPage, filterOrderNumber,
                    filterStatus, "Unable to confirm order save. Check backend connection and retry.", model);
        }
    }

    private void loadOrderTable(int page, Integer orderNumber, String status, Model model) {
        int safePage = Math.max(0, page);
        List<OrderDto> orders = List.of();
        int currentPage = 0;
        int totalPages = 0;
        long totalElements = 0;

        try {
            if (orderNumber != null) {
                try {
                    OrderDto order = orderApiService.getOrderById(orderNumber);
                    if (order != null && (status.isBlank() || status.equalsIgnoreCase(order.getStatus()))) {
                        orders = List.of(order);
                    }
                } catch (HttpClientErrorException.NotFound ignored) {
                    orders = List.of();
                }
                totalPages = orders.isEmpty() ? 0 : 1;
                totalElements = orders.size();
            } else {
                OrderPageDto orderPage = !status.isBlank()
                        ? orderApiService.getOrdersByStatus(status, safePage, PAGE_SIZE)
                        : orderApiService.getPaginatedOrders(safePage, PAGE_SIZE);
                if (orderPage != null) {
                    orders = orderPage.getContent() == null ? List.of() : orderPage.getContent();
                    currentPage = orderPage.getPage().getNumber();
                    totalPages = orderPage.getPage().getTotalPages();
                    totalElements = orderPage.getPage().getTotalElements();
                }
            }
            orderApiService.populateOrderTotals(orders);
        } catch (Exception ex) {
            model.addAttribute("pageError", "Unable to load orders. Check backend connection at "
                    + orderApiService.getBackendUrl() + ".");
        }

        model.addAttribute("orders", orders);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("totalElements", totalElements);
        model.addAttribute("searchOrderNumber", orderNumber);
        model.addAttribute("selectedStatus", status);
    }

    private void prepareViewModal(Integer orderNumber, Model model) {
        try {
            Map<String, Object> complete = orderApiService.getCompleteOrder(orderNumber);
            Object rawOrder = complete.get("order");
            if (rawOrder instanceof OrderDto order) {
                List<?> rawItems = complete.get("items") instanceof List<?> list ? list : List.of();
                List<OrderItemRequest> items = new ArrayList<>();
                for (Object itemObj : rawItems) {
                    if (itemObj instanceof OrderItemRequest item) {
                        items.add(item);
                    }
                }
                model.addAttribute("modalMode", "view");
                model.addAttribute("viewOrder", order);
                model.addAttribute("viewItems", items);
                model.addAttribute("viewLineTotals", buildLineTotals(items));
                model.addAttribute("viewGrandTotal", orderApiService.calculateGrandTotal(items));
                return;
            }
        } catch (Exception ex) {
            model.addAttribute("pageError", "Unable to load order #" + orderNumber + " details.");
        }
    }

    private void prepareAddModal(Model model) {
        CreateOrderRequest form = new CreateOrderRequest();
        form.setOrderDate(LocalDate.now());
        form.setStatus("In Process");
        form.getItems().add(newDefaultItem());
        setFormModalAttributes(form, false, 0, null, model);
    }

    private void prepareEditModal(Integer orderNumber, Model model) {
        try {
            Map<String, Object> complete = orderApiService.getCompleteOrder(orderNumber);
            if (!(complete.get("order") instanceof OrderDto order)) {
                model.addAttribute("pageError", "Order #" + orderNumber + " was not found.");
                return;
            }
            CreateOrderRequest form = new CreateOrderRequest();
            form.setOrderNumber(order.getOrderNumber());
            form.setCustomerNumber(order.getCustomerNumber());
            form.setOrderDate(order.getOrderDate());
            form.setRequiredDate(order.getRequiredDate());
            form.setShippedDate(order.getShippedDate());
            form.setStatus(order.getStatus());
            form.setComments(order.getComments());

            List<OrderItemRequest> items = new ArrayList<>();
            if (complete.get("items") instanceof List<?> list) {
                for (Object obj : list) {
                    if (obj instanceof OrderItemRequest item) {
                        items.add(item);
                    }
                }
            }
            int existingCount = items.size();
            if (items.isEmpty()) {
                items.add(newDefaultItem());
            }
            form.setItems(items);
            setFormModalAttributes(form, true, existingCount, null, model);
        } catch (Exception ex) {
            model.addAttribute("pageError", "Unable to load order #" + orderNumber + " for editing.");
        }
    }

    private String reopenFormModal(
            CreateOrderRequest orderForm,
            boolean isEdit,
            int existingCount,
            int filterPage,
            Integer filterOrderNumber,
            String filterStatus,
            String error,
            Model model) {
        loadOrderTable(filterPage, filterOrderNumber, filterStatus, model);
        model.addAttribute("statuses", ORDER_STATUSES);
        setFormModalAttributes(orderForm, isEdit, existingCount, error, model);
        return "order/order-list";
    }

    private void setFormModalAttributes(
            CreateOrderRequest form,
            boolean isEdit,
            int existingCount,
            String modalError,
            Model model) {
        model.addAttribute("modalMode", isEdit ? "edit" : "add");
        model.addAttribute("isEdit", isEdit);
        model.addAttribute("existingCount", existingCount);
        model.addAttribute("orderForm", form);
        model.addAttribute("rowTotals", buildLineTotals(form.getItems()));
        model.addAttribute("formGrandTotal", orderApiService.calculateGrandTotal(form.getItems()));
        model.addAttribute("modalError", modalError);
    }

    private List<BigDecimal> buildLineTotals(List<OrderItemRequest> items) {
        List<BigDecimal> totals = new ArrayList<>();
        if (items != null) {
            for (OrderItemRequest item : items) {
                totals.add(orderApiService.calculateLineTotal(item));
            }
        }
        return totals;
    }

    private void ensureAtLeastOneItem(CreateOrderRequest form) {
        if (form.getItems() == null) {
            form.setItems(new ArrayList<>());
        }
        if (form.getItems().isEmpty()) {
            form.getItems().add(newDefaultItem());
        }
    }

    private OrderItemRequest newDefaultItem() {
        OrderItemRequest item = new OrderItemRequest();
        item.setQuantityOrdered(1);
        return item;
    }

    private int parseIndex(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private String validateOrder(CreateOrderRequest request) {
        if (request == null) {
            return "Order information is required.";
        }
        if (request.getOrderNumber() == null || request.getOrderNumber() <= 0) {
            return "Enter a valid order number.";
        }
        if (request.getCustomerNumber() == null || request.getCustomerNumber() <= 0) {
            return "Enter a valid customer number.";
        }
        if (request.getOrderDate() == null) {
            return "Order date is required.";
        }
        if (request.getRequiredDate() == null) {
            return "Required date is required.";
        }
        if (request.getRequiredDate().isBefore(request.getOrderDate())) {
            return "Required date cannot be before order date.";
        }
        if (request.getShippedDate() != null && request.getShippedDate().isBefore(request.getOrderDate())) {
            return "Shipped date cannot be before order date.";
        }
        if (request.getStatus() == null || !ORDER_STATUSES.contains(request.getStatus())) {
            return "Select a valid order status.";
        }
        if ("Shipped".equals(request.getStatus()) && request.getShippedDate() == null) {
            return "Shipped date is required for shipped orders.";
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            return "Add at least one product.";
        }
        if (request.getItems().size() > MAX_ITEMS) {
            return "Maximum 256 products are allowed.";
        }
        return validateOrderItems(request.getItems());
    }

    private String validateOrderItems(List<OrderItemRequest> items) {
        Set<String> productCodes = new HashSet<>();
        for (OrderItemRequest item : items) {
            if (item == null || item.getProductCode() == null || item.getProductCode().isBlank()) {
                return "Product code is required.";
            }
            String productCode = item.getProductCode().trim();
            item.setProductCode(productCode);
            if (productCode.length() > 15) {
                return "Product code cannot exceed 15 characters.";
            }
            if (!productCodes.add(productCode.toUpperCase(Locale.ROOT))) {
                return "Duplicate product code: " + productCode;
            }
            if (item.getQuantityOrdered() == null || item.getQuantityOrdered() <= 0) {
                return "Quantity must be greater than zero.";
            }
            if (item.getPriceEach() == null || item.getPriceEach().compareTo(BigDecimal.ZERO) <= 0) {
                return "Price must be greater than zero.";
            }
            if (item.getPriceEach().stripTrailingZeros().scale() > 2) {
                return "Price can have maximum two decimal places.";
            }
            if (item.getPriceEach().compareTo(new BigDecimal("99999999.99")) > 0) {
                return "Price exceeds the allowed limit.";
            }
        }
        return null;
    }
}
