package com.classicbusinessmodel.classicbusinessmodel;

import com.classicbusinessmodel.classicbusinessmodel.dto.CustomerDetailsDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.CustomerDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.EmployeeDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.EmployeePageDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.OfficeDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.OrderDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.OrderItemRequest;
import com.classicbusinessmodel.classicbusinessmodel.dto.OrderPageDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.ProductDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.ProductLineDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.ProductPageDto;
import com.classicbusinessmodel.classicbusinessmodel.service.CustomerApiService;
import com.classicbusinessmodel.classicbusinessmodel.service.EmployeeApiService;
import com.classicbusinessmodel.classicbusinessmodel.service.OfficeApiService;
import com.classicbusinessmodel.classicbusinessmodel.service.OrderApiService;
import com.classicbusinessmodel.classicbusinessmodel.service.ProductApiService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ClassicbusinessmodelApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OfficeApiService officeApi;

    @MockitoBean
    private EmployeeApiService employeeApi;

    @MockitoBean
    private CustomerApiService customerApi;

    @MockitoBean
    private ProductApiService productApi;

    @MockitoBean
    private OrderApiService orderApi;

    @BeforeEach
    void setupMocks() {
        OfficeDto sfOffice = new OfficeDto();
        sfOffice.setOfficeCode("1");
        sfOffice.setCity("San Francisco");
        sfOffice.setPhone("+1 650 219 4782");
        sfOffice.setAddressLine1("100 Market Street");
        sfOffice.setAddressLine2("Suite 300");
        sfOffice.setState("CA");
        sfOffice.setCountry("USA");
        sfOffice.setPostalCode("94080");
        sfOffice.setTerritory("NA");

        EmployeeDto emp1 = new EmployeeDto();
        emp1.setEmployeeNumber(1002);
        emp1.setFirstName("Diane");
        emp1.setLastName("Murphy");
        emp1.setJobTitle("President");
        emp1.setEmail("dmurphy@classicmodelcars.com");
        emp1.setExtension("x5800");
        emp1.setOfficeCode("1");
        emp1.setOfficeCity("San Francisco");

        EmployeeDto emp2 = new EmployeeDto();
        emp2.setEmployeeNumber(1056);
        emp2.setFirstName("Mary");
        emp2.setLastName("Patterson");
        emp2.setJobTitle("VP Sales");
        emp2.setEmail("mpatterson@classicmodelcars.com");
        emp2.setExtension("x4611");
        emp2.setOfficeCode("1");
        emp2.setOfficeCity("San Francisco");

        List<EmployeeDto> emps = List.of(emp1, emp2);
        EmployeePageDto empPage = new EmployeePageDto();
        empPage.setContent(emps);
        empPage.setNumber(0);
        empPage.setTotalPages(1);
        empPage.setTotalElements(2);

        when(officeApi.getAllOffices()).thenReturn(List.of(sfOffice));
        when(officeApi.getOfficeByCode("1")).thenReturn(sfOffice);
        when(officeApi.findOfficeByCodeOrCity(any(), anyString(), anyString())).thenReturn(sfOffice);
        when(officeApi.filterEmployeesByOffice(any(), any())).thenReturn(emps);

        when(employeeApi.getEmployeesPage(anyInt(), anyInt(), anyString())).thenReturn(empPage);
        when(employeeApi.getAllEmployees()).thenReturn(emps);
        when(employeeApi.getEmployeeById(1002)).thenReturn(emp1);
        when(employeeApi.getManagers()).thenReturn(List.of(emp1));
        when(employeeApi.getExistingJobTitles()).thenReturn(List.of("President", "VP Sales"));
        when(employeeApi.resolveOfficeForEmployee(1002)).thenReturn(sfOffice);

        CustomerDto customer = new CustomerDto();
        customer.setCustomerNumber(103);
        customer.setCustomerName("Atelier graphique");
        customer.setContactFirstName("Carine");
        customer.setContactLastName("Schmitt");
        customer.setPhone("40.32.2555");
        customer.setAddressLine1("54, rue Royale");
        customer.setCity("Nantes");
        customer.setCountry("France");
        customer.setCreditLimit(new BigDecimal("21000.00"));

        CustomerDetailsDto customerDetails = new CustomerDetailsDto();
        customerDetails.setCustomer(customer);
        customerDetails.setSalesRepresentative(emp2);
        customerDetails.setOrders(List.of());
        customerDetails.setPayments(List.of());
        customerDetails.setFormattedCreditLimit("21,000.00");

        when(customerApi.getCustomers(anyString())).thenReturn(List.of(customer));
        when(customerApi.getCustomerForUpdate(103)).thenReturn(customer);
        when(customerApi.getCustomerDetails(103)).thenReturn(customerDetails);

        ProductDto product = new ProductDto();
        product.setProductCode("S10_1678");
        product.setProductName("1969 Harley Davidson");
        product.setProductLine("Classic Cars");
        product.setProductScale("1:10");
        product.setProductVendor("Min Lin Diecast");
        product.setQuantityInStock(7933);
        product.setBuyPrice(new BigDecimal("48.81"));
        product.setMsrp(new BigDecimal("95.70"));
        product.setProductDescription("Collector model");

        ProductPageDto productPage = new ProductPageDto();
        productPage.setContent(List.of(product));
        productPage.setNumber(0);
        productPage.setTotalPages(1);

        when(productApi.getProductLines(anyString())).thenReturn(List.of(new ProductLineDto("Classic Cars")));
        when(productApi.getProductsByLine(anyString(), anyInt(), anyInt(), anyString())).thenReturn(productPage);
        when(productApi.getProductByCode("S10_1678")).thenReturn(product);

        OrderDto orderDto = new OrderDto();
        orderDto.setOrderNumber(10100);
        orderDto.setCustomerNumber(363);
        orderDto.setOrderDate(LocalDate.of(2026, 1, 1));
        orderDto.setRequiredDate(LocalDate.of(2026, 1, 10));
        orderDto.setStatus("In Process");
        orderDto.setTotalAmount(new BigDecimal("10223.83"));

        OrderPageDto orderPage = new OrderPageDto();
        orderPage.setContent(List.of(orderDto));
        orderPage.setNumber(0);
        orderPage.setTotalPages(1);
        orderPage.setTotalElements(1);

        OrderItemRequest orderItem = new OrderItemRequest();
        orderItem.setProductCode("S10_1678");
        orderItem.setQuantityOrdered(2);
        orderItem.setPriceEach(new BigDecimal("50.00"));

        when(orderApi.getPaginatedOrders(anyInt(), anyInt())).thenReturn(orderPage);
        when(orderApi.getCompleteOrder(10100)).thenReturn(Map.of("order", orderDto, "items", List.of(orderItem)));
        when(orderApi.calculateLineTotal(any())).thenReturn(new BigDecimal("100.00"));
        when(orderApi.calculateGrandTotal(any())).thenReturn(new BigDecimal("100.00"));
    }

    @Test
    void homeAndCategoriesRenderWithoutJs() throws Exception {
        assertRenderedWithoutJs("/");
        assertRenderedWithoutJs("/products");
    }

    @Test
    void productsAndModalsRenderWithoutJs() throws Exception {
        assertRenderedWithoutJs("/product-list/Classic Cars");
        assertRenderedWithoutJs("/product-list/Classic Cars?modal=add");
        assertRenderedWithoutJs("/product-list/Classic Cars?modal=update&productCode=S10_1678");
        assertRenderedWithoutJs("/product-list/Classic Cars?modal=view&productCode=S10_1678");
    }

    @Test
    void ordersAndModalsRenderWithoutJs() throws Exception {
        assertRenderedWithoutJs("/orders");
        assertRenderedWithoutJs("/orders?modal=add");
        assertRenderedWithoutJs("/orders?modal=edit&editOrder=10100");
        assertRenderedWithoutJs("/orders?modal=view&editOrder=10100");

        mockMvc.perform(post("/orders/save")
                        .param("formAction", "addItem")
                        .param("orderNumber", "10500")
                        .param("customerNumber", "103")
                        .param("status", "In Process")
                        .param("items[0].productCode", "S10_1678")
                        .param("items[0].quantityOrdered", "2")
                        .param("items[0].priceEach", "45.00"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("items[1].productCode")));
    }

    @Test
    void employeesAndDetailsRenderWithoutJs() throws Exception {
        assertRenderedWithoutJs("/employees");
        assertRenderedWithoutJs("/employees?modal=add");
        assertRenderedWithoutJs("/employees?modal=edit&editId=1002");
        assertRenderedWithoutJs("/employees/view/1002");
    }

    @Test
    void customersAndViewsRenderWithoutJs() throws Exception {
        assertRenderedWithoutJs("/customer-list");
        assertRenderedWithoutJs("/customer-add");
        assertRenderedWithoutJs("/customer-update/103");
        assertRenderedWithoutJs("/customer-view/103");
    }

    @Test
    void officesHidePkOnTableEditAndShowEmployeeCount() throws Exception {
        mockMvc.perform(get("/offices"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sr. No.")))
                .andExpect(content().string(not(containsString("<th>Office Code</th>"))));

        mockMvc.perform(get("/offices?modal=view&editCode=1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("2 Employees")))
                .andExpect(content().string(containsString("Diane Murphy")));

        mockMvc.perform(get("/offices?modal=edit&editCode=1"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("for=\"officeCode\""))));

        mockMvc.perform(get("/offices?modal=add"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("for=\"officeCode\"")));

        assertRenderedWithoutJs("/offices");
    }

    private void assertRenderedWithoutJs(String url) throws Exception {
        MvcResult result = mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andReturn();
        String html = result.getResponse().getContentAsString().toLowerCase();
        assertFalse(html.contains("<script"), "Rendered HTML must not contain <script> for " + url);
        assertFalse(html.contains("onclick="), "Rendered HTML must not contain onclick= for " + url);
        assertFalse(html.contains("onchange="), "Rendered HTML must not contain onchange= for " + url);
        assertFalse(html.contains("onerror="), "Rendered HTML must not contain onerror= for " + url);
    }
}
