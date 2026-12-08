package com.classicbusinessmodel.classicbusinessmodel;

import com.classicbusinessmodel.classicbusinessmodel.api.BackendApiClient;
import com.classicbusinessmodel.classicbusinessmodel.api.BackendApiProxyController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

import java.net.URI;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BackendApiProxyController.class)
@Import(BackendApiProxyTest.MockGatewayConfig.class)
class BackendApiProxyTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private MockRestServiceServer mockServer;

	@TestConfiguration
	static class MockGatewayConfig {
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

	@BeforeEach
	void resetMockServer() {
		mockServer.reset();
	}

	@Test
	void proxiesProductLinesAndEncodedProductListWithoutSendingOrigin() throws Exception {
		mockServer.expect(requestTo("http://localhost:5000/api/v1/product-lines"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(headerDoesNotExist(HttpHeaders.ORIGIN))
				.andRespond(withSuccess("""
						[{"productLine":"Classic Cars"}]
						""", MediaType.APPLICATION_JSON));

		mockServer.expect(requestTo("http://localhost:5000/api/v1/products/by-line/Classic%20Cars?page=0&size=5&search=Ford"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(headerDoesNotExist(HttpHeaders.ORIGIN))
				.andRespond(withSuccess("""
						{"content":[{"productCode":"S10_1678","productName":"1969 Ford Falcon"}],"totalPages":1}
						""", MediaType.APPLICATION_JSON));

		mockMvc.perform(get("/api/v1/product-lines").header(HttpHeaders.ORIGIN, "http://localhost:8080"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].productLine").value("Classic Cars"));

		mockMvc.perform(get(URI.create("/api/v1/products/by-line/Classic%20Cars?page=0&size=5&search=Ford")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].productCode").value("S10_1678"));

		mockServer.verify();
	}

	@Test
	void proxiesPostPutAndFutureComponentApiEndpoints() throws Exception {
		mockServer.expect(requestTo("http://localhost:5000/api/v1/products"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andRespond(withSuccess("{\"productCode\":\"S99_001\"}", MediaType.APPLICATION_JSON));

		mockServer.expect(requestTo("http://localhost:5000/api/v1/products/S10_1678"))
				.andExpect(method(HttpMethod.PUT))
				.andRespond(withBadRequest()
						.contentType(MediaType.APPLICATION_JSON)
						.body("{\"message\":\"Buy price must be positive\"}"));

		mockServer.expect(requestTo("http://localhost:5000/api/v1/customers?page=0"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("{\"content\":[{\"customerName\":\"Atelier Graphique\"}]}", MediaType.APPLICATION_JSON));

		mockMvc.perform(post("/api/v1/products")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"productCode\":\"S99_001\",\"productName\":\"Test Car\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.productCode").value("S99_001"));

		mockMvc.perform(put("/api/v1/products/S10_1678")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"productCode\":\"S10_1678\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Buy price must be positive"));

		mockMvc.perform(get("/api/v1/customers").param("page", "0"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].customerName").value("Atelier Graphique"));

		mockServer.verify();
	}
}
