package com.classicbusinessmodel.classicbusinessmodel;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HomeController.class)
class HomeControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void homePageRendersStylesheetLinkAndClickableTeamCards() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("<script"))))
				.andExpect(content().string(containsString("href=\"/css/style.css\"")))
				.andExpect(content().string(containsString("href=\"/employees\"")))
				.andExpect(content().string(containsString("Prachi")))
				.andExpect(content().string(containsString("Ujjval")));
	}

	@Test
	void cssFilesLoadSuccessfully() throws Exception {
		mockMvc.perform(get("/css/style.css"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith("text/css"))
				.andExpect(content().string(containsString(".navbar")))
				.andExpect(content().string(containsString(".card:hover")))
				.andExpect(content().string(containsString(".card.featured")));

		mockMvc.perform(get("/css/employee-layout.css"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith("text/css"))
				.andExpect(content().string(containsString(".main-layout")));

		mockMvc.perform(get("/css/employee-list.css"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith("text/css"))
				.andExpect(content().string(containsString(".action-pill-view")))
				.andExpect(content().string(containsString(".action-pill-edit")));

		mockMvc.perform(get("/css/employee-modal.css"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith("text/css"))
				.andExpect(content().string(containsString(".modal-backdrop")));

		mockMvc.perform(get("/css/employee-details.css"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith("text/css"))
				.andExpect(content().string(containsString(".details-container")));
	}
}
