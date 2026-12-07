package com.classicbusinessmodel.classicbusinessmodel;

import com.classicbusinessmodel.classicbusinessmodel.controller.EmployeePageController;
import org.junit.jupiter.api.BeforeEach;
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
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EmployeePageController.class)
@Import(EmployeePageControllerTest.MockBackendConfig.class)
class EmployeePageControllerTest {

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
		EmployeePageController employeePageController() throws Exception {
			var ctor = EmployeePageController.class.getDeclaredConstructor(String.class, RestClient.Builder.class);
			ctor.setAccessible(true);
			return ctor.newInstance("http://localhost:5000", builder);
		}
	}

	@BeforeEach
	void resetMockServer() {
		mockServer.reset();
	}

	@Test
	void firstPageCapsAtFiveHasZeroJsUsesActionPillsAndDatalist() throws Exception {
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/get-all?page=0&size=5"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{
						  "content": [
						    {"employeeNumber":1002,"firstName":"Gerard","lastName":"Bond","jobTitle":"Sales Manager","officeCity":"New York"},
						    {"employeeNumber":1056,"firstName":"Pamela","lastName":"Castillo","jobTitle":"Sales Representative","officeCity":"New York"},
						    {"employeeNumber":1076,"firstName":"Jeff","lastName":"Firrelli","jobTitle":"VP Marketing","officeCity":"San Francisco"},
						    {"employeeNumber":1088,"firstName":"William","lastName":"Patterson","jobTitle":"Sales Manager","officeCity":"Sydney"},
						    {"employeeNumber":1102,"firstName":"Gerard","lastName":"Bondur","jobTitle":"Sales Manager","officeCity":"Paris"},
						    {"employeeNumber":1143,"firstName":"Anthony","lastName":"Bow","jobTitle":"President","officeCity":"San Francisco"}
						  ],
						  "number": 0,
						  "size": 6,
						  "totalPages": 2
						}
						""", MediaType.APPLICATION_JSON));

		mockMvc.perform(get("/employees").param("size", "10"))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("<script"))))
				.andExpect(content().string(not(containsString("btn-delete"))))
				.andExpect(content().string(not(containsString("search-clear-btn"))))
				.andExpect(content().string(not(containsString("page-size-pills"))))
				.andExpect(content().string(not(containsString("fa-eye"))))
				.andExpect(content().string(not(containsString("<span>Previous</span>"))))
				.andExpect(content().string(containsString("<span>Next</span>")))
				.andExpect(content().string(containsString("ClassicModels")))
				.andExpect(content().string(containsString("employeeSearchSuggestions")))
				.andExpect(content().string(containsString("action-pill-view")))
				.andExpect(content().string(containsString("action-pill-edit")))
				.andExpect(content().string(containsString("fa-id-card")))
				.andExpect(content().string(containsString("fa-user-pen")))
				.andExpect(content().string(containsString("#1002")))
				.andExpect(content().string(containsString("#1102")))
				.andExpect(content().string(not(containsString("#1143"))));

		mockServer.verify();
	}

	@Test
	void secondPageShowsPreviousAndKeywordSearchWorksWithoutCutButton() throws Exception {
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/get-all?page=1&size=5"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{
						  "content": [
						    {"employeeNumber":1143,"firstName":"Anthony","lastName":"Bow","jobTitle":"President","officeCity":"San Francisco"}
						  ],
						  "number": 1,
						  "size": 5,
						  "totalPages": 2
						}
						""", MediaType.APPLICATION_JSON));

		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/get-all?page=0&size=5&keyword=Sales"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{
						  "content": [
						    {"employeeNumber":1056,"firstName":"Pamela","lastName":"Castillo","jobTitle":"Sales Representative","officeCity":"New York"}
						  ],
						  "number": 0,
						  "size": 5,
						  "totalPages": 1
						}
						""", MediaType.APPLICATION_JSON));

		mockMvc.perform(get("/employees").param("page", "1"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("<span>Previous</span>")))
				.andExpect(content().string(not(containsString("<span>Next</span>"))));

		mockMvc.perform(get("/employees").param("search", "Sales"))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("search-clear-btn"))))
				.andExpect(content().string(containsString("editId=1056")))
				.andExpect(content().string(containsString("Pamela")));

		mockServer.verify();
	}

	@Test
	void addAndEditModalsLoadDropdownsAndPreselectExistingFields() throws Exception {
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/get-all?page=0&size=5"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{"content":[],"number":0,"size":5,"totalPages":1}
						""", MediaType.APPLICATION_JSON));
		mockServer.expect(requestTo("http://localhost:5000/api/offices"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						[{"officeCode":"1","city":"San Francisco"}]
						""", MediaType.APPLICATION_JSON));
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/managers"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						[{"employeeNumber":1002,"managerName":"Diane Murphy"},{"employeeNumber":1056,"firstName":"Pamela","lastName":null}]
						""", MediaType.APPLICATION_JSON));

		mockMvc.perform(get("/employees").param("modal", "add"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Add Employee")))
				.andExpect(content().string(containsString("San Francisco")))
				.andExpect(content().string(containsString("Diane Murphy")))
				.andExpect(content().string(containsString(">Pamela<")))
				.andExpect(content().string(not(containsString("Pamela null"))))
				.andExpect(content().string(containsString("name=\"managerNumber\" required=\"required\"")))
				.andExpect(content().string(not(containsString("(optional)"))))
				.andExpect(content().string(containsString(">Save<")));

		mockServer.reset();
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/get-all?page=0&size=5"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{"content":[],"number":0,"size":5,"totalPages":1}
						""", MediaType.APPLICATION_JSON));
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/1056"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{
						  "employeeNumber": 1056,
						  "firstName": "Mary",
						  "lastName": "Patterson",
						  "jobTitle": "Sales Manager (NA)",
						  "email": "mpatterso@classicmodelcars.com",
						  "extension": "x4611",
						  "officeCity": "San Francisco",
						  "managerName": "Diane Murphy"
						}
						""", MediaType.APPLICATION_JSON));
		mockServer.expect(requestTo("http://localhost:5000/api/offices"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						[{"officeCode":"1","city":"San Francisco"},{"officeCode":"2","city":"Boston"}]
						""", MediaType.APPLICATION_JSON));
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/managers"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						[{"employeeNumber":1002,"managerName":"Diane Murphy"},{"employeeNumber":1056,"managerName":"Mary Patterson"}]
						""", MediaType.APPLICATION_JSON));

		mockMvc.perform(get("/employees").param("modal", "edit").param("editId", "1056"))
				.andExpect(status().isOk())
				.andExpect(content().string(matchesPattern("(?s).*<option value=\"1\"\\s+selected=\"selected\">San Francisco</option>.*")))
				.andExpect(content().string(matchesPattern("(?s).*<option value=\"1002\"\\s+selected=\"selected\">Diane Murphy</option>.*")))
				.andExpect(content().string(matchesPattern("(?s).*<option value=\"Sales Manager \\(NA\\)\"\\s+selected=\"selected\">Sales Manager \\(NA\\)</option>.*")))
				.andExpect(content().string(containsString("name=\"managerNumber\" required=\"required\"")));

		mockServer.verify();
	}

	@Test
	void saveUpdateAndViewDetailsWorkWithoutJavaScript() throws Exception {
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/add"))
				.andExpect(method(HttpMethod.POST))
				.andRespond(withSuccess());

		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/1002"))
				.andExpect(method(HttpMethod.PUT))
				.andRespond(withSuccess());

		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/1056"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{
						  "data": {
						    "employeeNumber": 1056,
						    "firstName": "Mary",
						    "lastName": "Patterson",
						    "jobTitle": "VP Sales",
						    "reportsTo": 1002
						  }
						}
						""", MediaType.APPLICATION_JSON));
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/managers"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						[{"employeeNumber":1002,"fullName":"Diane Murphy"}]
						""", MediaType.APPLICATION_JSON));

		mockMvc.perform(post("/employees/save")
						.param("firstName", "Aarav")
						.param("lastName", "Mehta")
						.param("jobTitle", "Sales Manager")
						.param("email", "aarav.mehta@company.com")
						.param("extension", "x9001")
						.param("officeCode", "1")
						.param("managerNumber", "1002"))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("toastType", "success"))
				.andExpect(redirectedUrl("/employees?search=&page=0&size=5"));

		mockMvc.perform(post("/employees/save")
						.param("employeeNumber", "1002")
						.param("firstName", "Diane")
						.param("lastName", "Murphy")
						.param("jobTitle", "President")
						.param("email", "diane.murphy@classicmodelcars.com")
						.param("extension", "x5800")
						.param("officeCode", "1"))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("toastType", "info"))
				.andExpect(redirectedUrl("/employees?search=&page=0&size=5"));

		mockMvc.perform(get("/employees/view/1056"))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("<script"))))
				.andExpect(content().string(containsString("Employee Details")))
				.andExpect(content().string(containsString("Mary Patterson")))
				.andExpect(content().string(containsString("Diane Murphy")));

		mockServer.verify();
	}

	@Test
	void corsAllowsRequestsAcrossOrigins() throws Exception {
		mockMvc.perform(options("/employees")
						.header("Origin", "http://localhost:5000")
						.header("Access-Control-Request-Method", "POST"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5000"));
	}
}
