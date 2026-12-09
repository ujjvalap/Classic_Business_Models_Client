package com.classicbusinessmodel.classicbusinessmodel;

import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.net.URI;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ClassicbusinessmodelApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoads() {
	}

	@Test
	void error404RendersCustomPageNotFoundTemplateWithSharedSidebar() throws Exception {
		mockMvc.perform(get("/error")
				.accept(MediaType.TEXT_HTML)
				.requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 404)
				.requestAttr(RequestDispatcher.ERROR_REQUEST_URI, "/page-does-not-exist"))
				.andExpect(status().isNotFound())
				.andExpect(content().string(containsString("404")))
				.andExpect(content().string(containsString("Page Not Found")))
				.andExpect(content().string(containsString("ClassicModels")))
				.andExpect(content().string(containsString("Back to Home")))
				.andExpect(content().string(containsString("href=\"/css/employee-layout.css\"")));
	}

	@Test
	void allModuleRoutesWorkWithSharedEmployeeSidebar() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("href=\"/orders\"")))
				.andExpect(content().string(containsString("href=\"/customer-list\"")))
				.andExpect(content().string(containsString("href=\"/products\"")))
				.andExpect(content().string(containsString("href=\"/employees\"")))
				.andExpect(content().string(containsString("href=\"/offices\"")));

		String[] moduleRoutes = {
				"/products",
				"/product-list/Classic%20Cars",
				"/customers",
				"/customer-list",
				"/customer-add",
				"/customer-update/103",
				"/customer-view/103",
				"/employees",
				"/employees/view/1002",
				"/offices"
		};

		for (String route : moduleRoutes) {
			mockMvc.perform(get(URI.create(route)))
					.andExpect(status().isOk())
					.andExpect(content().string(not(containsString("href=\"@{"))))
					.andExpect(content().string(not(containsString("{/products}"))))
					.andExpect(content().string(not(containsString("{/orders}"))))
					.andExpect(content().string(containsString("href=\"/css/employee-layout.css\"")))
					.andExpect(content().string(containsString("ClassicModels")))
					.andExpect(content().string(containsString("href=\"/products\"")))
					.andExpect(content().string(containsString("href=\"/orders\"")))
					.andExpect(content().string(containsString("href=\"/customer-list\"")))
					.andExpect(content().string(containsString("href=\"/employees\"")))
					.andExpect(content().string(containsString("href=\"/offices\"")));
		}
	}

	@Test
	void missingRoutesRenderPageNotFound() throws Exception {
		mockMvc.perform(get("/non-existent-module-page").accept(MediaType.TEXT_HTML))
				.andExpect(status().isNotFound())
				.andExpect(content().string(containsString("404")))
				.andExpect(content().string(containsString("Page Not Found")))
				.andExpect(content().string(containsString("/non-existent-module-page")))
				.andExpect(content().string(containsString("ClassicModels")))
				.andExpect(content().string(containsString("Back to Home")));
	}
}
