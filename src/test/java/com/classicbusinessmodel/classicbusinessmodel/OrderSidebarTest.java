package com.classicbusinessmodel.classicbusinessmodel;

import com.classicbusinessmodel.classicbusinessmodel.api.BackendApiClient;
import com.classicbusinessmodel.classicbusinessmodel.controller.OrderPageController;
import com.classicbusinessmodel.classicbusinessmodel.service.OrderApiService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderPageController.class)
@Import({OrderApiService.class, OrderSidebarTest.MockBackendConfig.class})
class OrderSidebarTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private MockRestServiceServer mockServer;

	@TestConfiguration
	static class MockBackendConfig {
		private final RestClient.Builder builder = RestClient.builder();
		private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

		@Bean
		MockRestServiceServer mockRestServiceServer() {
			return server;
		}

		@Bean
		@Primary
		BackendApiClient backendApiClient() {
			return new BackendApiClient("http://localhost:5000", builder);
		}
	}

	@Test
	void ordersPageUsesSharedEmployeeSidebarWithAllModuleLinks() throws Exception {
		mockServer.expect(requestTo("http://localhost:5000/api/orders/paginated?page=0&size=10"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("{\"content\":[],\"number\":0,\"size\":10,\"totalElements\":0,\"totalPages\":1}", MediaType.APPLICATION_JSON));

		mockMvc.perform(get("/orders"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("ClassicModels")))
				.andExpect(content().string(containsString("href=\"/css/employee-layout.css\"")))
				.andExpect(content().string(containsString("href=\"/products\"")))
				.andExpect(content().string(containsString("href=\"/orders\"")))
				.andExpect(content().string(containsString("href=\"/customer-list\"")))
				.andExpect(content().string(containsString("href=\"/employees\"")))
				.andExpect(content().string(containsString("href=\"/offices\"")));

		mockServer.verify();
	}
}
