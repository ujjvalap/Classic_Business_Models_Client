package com.classicbusinessmodel.classicbusinessmodel.service;

import com.classicbusinessmodel.classicbusinessmodel.api.BackendApiClient;
import com.classicbusinessmodel.classicbusinessmodel.dto.CustomerDetailsDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.CustomerDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.EmployeeDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/**
 * Clean Java API client for the Customers module (/api/customers).
 */
@Service
public class CustomerApiService {

    private final BackendApiClient api;
    private final RestClient restClient;
    private final EmployeeApiService employeeApi;

    @Autowired
    public CustomerApiService(BackendApiClient apiClient, EmployeeApiService employeeApi) {
        this.api = apiClient;
        this.restClient = apiClient.restClient();
        this.employeeApi = employeeApi;
    }

    // 1. Get all customers or search by customer name
    public List<CustomerDto> getCustomers(String searchName) {
        String cleanSearch = searchName == null ? "" : searchName.trim();
        if (cleanSearch.isEmpty()) {
            return api.getList("/api/customers", CustomerDto.class);
        }
        JsonNode root = restClient.get()
                .uri(b -> b.path("/api/customers/search")
                        .queryParam("customerName", cleanSearch)
                        .build())
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(JsonNode.class);
        return api.readList(root, CustomerDto.class);
    }

    // 2. Get customer by customer number for edit
    public CustomerDto getCustomerForUpdate(Integer customerNumber) {
        List<String> endpoints = List.of(
                "/api/customers/search/" + customerNumber,
                "/api/customers/" + customerNumber
        );
        for (String uri : endpoints) {
            try {
                CustomerDetailsDto bundle = getCustomerDetails(customerNumber);
                if (bundle != null && bundle.getCustomer() != null) {
                    return bundle.getCustomer();
                }
                CustomerDto direct = api.getOne(uri, CustomerDto.class);
                if (direct != null && direct.getEffectiveCustomerNumber() != null) {
                    return direct;
                }
            } catch (Exception ignored) {
                // Try next lookup endpoint
            }
        }
        return null;
    }

    // 3. Get complete customer details (profile, sales representative, orders & products, payments)
    public CustomerDetailsDto getCustomerDetails(Integer customerNumber) {
        List<String> endpoints = List.of(
                "/api/customers/" + customerNumber + "/details",
                "/api/customers/search/" + customerNumber,
                "/api/customers/" + customerNumber
        );

        CustomerDetailsDto resolved = null;
        for (String uri : endpoints) {
            try {
                JsonNode root = restClient.get()
                        .uri(uri)
                        .accept(MediaType.APPLICATION_JSON)
                        .retrieve()
                        .body(JsonNode.class);
                resolved = parseCustomerDetails(root);
                if (resolved != null && resolved.getCustomer() != null) {
                    break;
                }
            } catch (Exception ignored) {
                // Try next fallback endpoint
            }
        }

        if (resolved == null || resolved.getCustomer() == null) {
            return null;
        }

        enrichDetails(resolved);
        return resolved;
    }

    // 4. Create new customer
    public void createCustomer(CustomerDto customer) {
        restClient.post()
                .uri("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .body(customer)
                .retrieve()
                .toBodilessEntity();
    }

    // 5. Update existing customer
    public void updateCustomer(Integer customerNumber, CustomerDto customer) {
        restClient.put()
                .uri("/api/customers/{customerNumber}", customerNumber)
                .contentType(MediaType.APPLICATION_JSON)
                .body(customer)
                .retrieve()
                .toBodilessEntity();
    }

    public String extractCustomerSaveError(Exception ex, boolean isEdit) {
        if (ex instanceof RestClientResponseException resEx) {
            int code = resEx.getStatusCode().value();
            if (code == HttpStatus.BAD_REQUEST.value()) {
                return "Invalid customer details. Please check the entered information.";
            }
            if (code == HttpStatus.NOT_FOUND.value() && isEdit) {
                return "Customer not found.";
            }
            if (code == HttpStatus.CONFLICT.value()) {
                return isEdit
                        ? "Customer update conflicts with existing data."
                        : "Customer number already exists. Please use another number.";
            }
        }
        return api.extractErrorMessage(ex, isEdit ? "Unable to update customer." : "Unable to add customer.");
    }

    public String formatAmount(BigDecimal amount) {
        if (amount == null) {
            return "—";
        }
        NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"));
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format.format(amount);
    }

    public String getBackendUrl() {
        return api.getBackendUrl();
    }

    private CustomerDetailsDto parseCustomerDetails(JsonNode root) {
        JsonNode target = api.unwrapNode(root);
        if (target == null || !target.isObject()) {
            return null;
        }
        CustomerDetailsDto details = api.convert(target, CustomerDetailsDto.class);
        if (details == null) {
            return null;
        }
        CustomerDto resolvedCustomer = details.getResolvedCustomer();
        if (resolvedCustomer == null && (target.has("customerNumber") || target.has("customerName") || target.has("id"))) {
            resolvedCustomer = api.convert(target, CustomerDto.class);
        }
        if (resolvedCustomer == null) {
            return null;
        }
        details.setCustomer(resolvedCustomer);
        details.setSalesRepresentative(details.getResolvedSalesRep());
        details.setOrders(details.getResolvedOrders());
        details.setPayments(details.getResolvedPayments());
        return details;
    }

    private void enrichDetails(CustomerDetailsDto details) {
        CustomerDto customer = details.getCustomer();
        details.setFormattedCreditLimit(formatAmount(customer.getCreditLimit()));

        if (details.getSalesRepresentative() == null && customer.getSalesRepEmployeeNumber() != null) {
            EmployeeDto rep = employeeApi.getEmployeeById(customer.getSalesRepEmployeeNumber());
            details.setSalesRepresentative(rep);
        }

        if (details.getOrders() != null) {
            for (CustomerDetailsDto.CustomerOrderDto order : details.getOrders()) {
                for (CustomerDetailsDto.CustomerProductDto product : order.getResolvedProducts()) {
                    product.setFormattedPrice(formatAmount(product.getPriceEach()));
                }
            }
        }
        if (details.getPayments() != null) {
            for (CustomerDetailsDto.CustomerPaymentDto payment : details.getPayments()) {
                payment.setFormattedAmount(formatAmount(payment.getAmount()));
            }
        }
    }
}
