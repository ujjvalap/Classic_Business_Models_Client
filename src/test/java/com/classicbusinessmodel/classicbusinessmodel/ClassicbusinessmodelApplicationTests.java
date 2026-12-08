package com.classicbusinessmodel.classicbusinessmodel;

import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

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
	void error404RendersCustomPageNotFoundTemplate() throws Exception {
		mockMvc.perform(get("/error")
						.accept(MediaType.TEXT_HTML)
						.requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 404)
						.requestAttr(RequestDispatcher.ERROR_REQUEST_URI, "/page-does-not-exist"))
				.andExpect(status().isNotFound())
				.andExpect(content().string(containsString("404")))
				.andExpect(content().string(containsString("Page Not Found")))
				.andExpect(content().string(containsString("Back to Home")));
	}

	@Test
	void categoriesSidebarLinksPointToAppRoutesIncludingEmployees() throws Exception {
		mockMvc.perform(get("/products"))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("href=\"@{"))))
				.andExpect(content().string(containsString("href=\"/employees\"")))
				.andExpect(content().string(containsString("href=\"/orders\"")))
				.andExpect(content().string(containsString("href=\"/customers\"")))
				.andExpect(content().string(containsString("href=\"/offices\"")))
				.andExpect(content().string(containsString("href=\"/payments\"")));

		mockMvc.perform(get("/product-list/Classic%20Cars"))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("href=\"@{"))))
				.andExpect(content().string(containsString("href=\"/employees\"")));
	}

}
