package com.classicbusinessmodel.classicbusinessmodel;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HomeController.class)
class HomeControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void homePageRendersStylesheetLinkAndTeamMembers() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("href=\"/css/style.css\"")))
				.andExpect(content().string(containsString("Prachi")))
				.andExpect(content().string(containsString("Ujjval")));
	}

	@Test
	void cssFileLoadsSuccessfully() throws Exception {
		mockMvc.perform(get("/css/style.css"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith("text/css"))
				.andExpect(content().string(containsString(".navbar")))
				.andExpect(content().string(containsString(".team-grid")))
				.andExpect(content().string(containsString(".module-avatar")))
				.andExpect(content().string(containsString(".open-btn")));
	}
}
