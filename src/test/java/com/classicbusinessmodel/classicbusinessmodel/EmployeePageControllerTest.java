package com.classicbusinessmodel.classicbusinessmodel;

import com.classicbusinessmodel.classicbusinessmodel.api.BackendApiClient;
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
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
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
		BackendApiClient backendApiClient() {
			return new BackendApiClient("http://localhost:5000", builder);
		}
	}

	@BeforeEach
	void resetMockServer() {
		mockServer.reset();
	}

	@Test
	void firstPageDefaultsToFiveHasInlineJsAutoSearchRowStepperAndActionPills() throws Exception {
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/get-all?page=0&size=5"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{
						  "content": [
						    {"employeeNumber":1002,"firstName":"Diane","lastName":"Murphy","jobTitle":"President","officeCity":"San Francisco"}
						  ],
						  "number": 0,
						  "size": 5,
						  "totalPages": 2
						}
						""", MediaType.APPLICATION_JSON));

		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/get-all?page=0&size=8"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{
						  "content": [
						    {"employeeNumber":1002,"firstName":"Diane","lastName":"Murphy","jobTitle":"President","officeCity":"San Francisco"}
						  ],
						  "number": 0,
						  "size": 8,
						  "totalPages": 1
						}
						""", MediaType.APPLICATION_JSON));

		mockMvc.perform(get("/employees"))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("/js/"))))
				.andExpect(content().string(containsString("fetchAndSwapEmployees")))
				.andExpect(content().string(containsString("decreaseRowsBtn")))
				.andExpect(content().string(containsString("increaseRowsBtn")))
				.andExpect(content().string(containsString("id=\"currentRowSize\" class=\"stepper-value\">5</span>")))
				.andExpect(content().string(not(containsString("<datalist"))))
				.andExpect(content().string(not(containsString("btn-delete"))))
				.andExpect(content().string(not(containsString("search-clear-btn"))))
				.andExpect(content().string(not(containsString("<span>Previous</span>"))))
				.andExpect(content().string(containsString("<span>Next</span>")))
				.andExpect(content().string(containsString("ClassicModels")))
				.andExpect(content().string(containsString("action-pill-view")))
				.andExpect(content().string(containsString("action-pill-edit")))
				.andExpect(content().string(containsString("#1002")));

		mockMvc.perform(get("/employees").param("size", "8"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("id=\"currentRowSize\" class=\"stepper-value\">8</span>")));

		mockServer.verify();
	}

	@Test
	void secondPageShowsPreviousAndKeywordSearchWorks() throws Exception {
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
				.andExpect(content().string(containsString("editId=1056")))
				.andExpect(content().string(containsString("Pamela")));

		mockServer.verify();
	}

	@Test
	void addAndEditModalsUseInputFieldsWithDbSuggestionsWithoutCodes() throws Exception {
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
						[{"employeeNumber":1002,"managerName":"Diane Murphy"}]
						""", MediaType.APPLICATION_JSON));
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/get-all?page=0&size=100"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{"content":[{"jobTitle":"VP Sales"},{"jobTitle":"Sales Rep"}]}
						""", MediaType.APPLICATION_JSON));

		mockMvc.perform(get("/employees").param("modal", "add"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Add Employee")))
				.andExpect(content().string(not(containsString("<select"))))
				.andExpect(content().string(containsString("id=\"formJobTitle\"")))
				.andExpect(content().string(containsString("id=\"formOfficeInput\"")))
				.andExpect(content().string(containsString("id=\"formManagerInput\"")))
				.andExpect(content().string(containsString("input-suggest-menu")))
				.andExpect(content().string(containsString("data-value=\"San Francisco\"")))
				.andExpect(content().string(containsString("data-value=\"Diane Murphy\"")))
				.andExpect(content().string(not(containsString("(Code:"))))
				.andExpect(content().string(not(containsString("(#1002)"))))
				.andExpect(content().string(containsString("VP Sales")))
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
						[{"officeCode":"1","city":"San Francisco"}]
						""", MediaType.APPLICATION_JSON));
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/managers"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						[{"employeeNumber":1002,"managerName":"Diane Murphy"}]
						""", MediaType.APPLICATION_JSON));
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/get-all?page=0&size=100"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{"content":[{"jobTitle":"Sales Manager (NA)"}]}
						""", MediaType.APPLICATION_JSON));

		mockMvc.perform(get("/employees").param("modal", "edit").param("editId", "1056"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Update Employee")))
				.andExpect(content().string(not(containsString("<select"))))
				.andExpect(content().string(containsString("value=\"Sales Manager (NA)\"")))
				.andExpect(content().string(containsString("value=\"San Francisco\"")))
				.andExpect(content().string(containsString("value=\"Diane Murphy\"")))
				.andExpect(content().string(containsString(">Update<")));

		mockServer.verify();
	}

	@Test
	void saveUpdateValidateBackendErrorsAndViewDetailsWorks() throws Exception {
		mockServer.expect(requestTo("http://localhost:5000/api/offices"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						[{"officeCode":"1","city":"San Francisco"}]
						""", MediaType.APPLICATION_JSON));
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/managers"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						[{"employeeNumber":1002,"managerName":"Diane Murphy"}]
						""", MediaType.APPLICATION_JSON));
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/add"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(jsonPath("$.officeCode").value("1"))
				.andExpect(jsonPath("$.managerNumber").value(1002))
				.andRespond(withSuccess());

		mockServer.expect(requestTo("http://localhost:5000/api/offices"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						[{"officeCode":"1","city":"San Francisco"}]
						""", MediaType.APPLICATION_JSON));
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/add"))
				.andExpect(method(HttpMethod.POST))
				.andRespond(withBadRequest()
						.contentType(MediaType.APPLICATION_JSON)
						.body("{\"status\":400,\"message\":\"Validation failed\",\"errors\":{\"email\":\"Email already exists\"}}"));

		mockServer.expect(requestTo("http://localhost:5000/api/offices"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						[{"officeCode":"1","city":"San Francisco"}]
						""", MediaType.APPLICATION_JSON));
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/1002"))
				.andExpect(method(HttpMethod.PUT))
				.andExpect(jsonPath("$.officeCode").value("1"))
				.andExpect(jsonPath("$.employeeNumber").value(1002))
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
						.param("officeInput", "San Francisco")
						.param("managerInput", "Diane Murphy"))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("toastType", "success"))
				.andExpect(redirectedUrl("/employees?search=&page=0&size=5"));

		mockMvc.perform(post("/employees/save")
						.param("firstName", "Aarav")
						.param("lastName", "Mehta")
						.param("jobTitle", "Sales Manager")
						.param("email", "bad@company.com")
						.param("extension", "x9001")
						.param("officeInput", "1")
						.param("managerInput", "1002"))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("statusMessage", "Validation failed: Email already exists"));

		mockMvc.perform(post("/employees/save")
						.param("employeeNumber", "1002")
						.param("firstName", "Diane")
						.param("lastName", "Murphy")
						.param("jobTitle", "President")
						.param("email", "diane.murphy@classicmodelcars.com")
						.param("extension", "x5800")
						.param("officeInput", "San Francisco"))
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
	void edgeCasesHandleSelfManagerNoManagerPlainErrorAndMissingEdit() throws Exception {
		mockServer.expect(requestTo("http://localhost:5000/api/offices"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						[{"officeCode":"1","city":"San Francisco"}]
						""", MediaType.APPLICATION_JSON));

		mockServer.expect(requestTo("http://localhost:5000/api/offices"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						[{"officeCode":"1","city":"San Francisco"}]
						""", MediaType.APPLICATION_JSON));
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/add"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(jsonPath("$.officeCode").value("1"))
				.andRespond(withBadRequest()
						.contentType(MediaType.TEXT_PLAIN)
						.body("Duplicate email address"));

		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/get-all?page=0&size=5"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{"content":[],"number":0,"size":5,"totalPages":1}
						""", MediaType.APPLICATION_JSON));
		mockServer.expect(requestTo("http://localhost:5000/api/v1/employees/9999"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withResourceNotFound());

		mockMvc.perform(post("/employees/save")
						.param("employeeNumber", "1056")
						.param("firstName", "Mary")
						.param("lastName", "Patterson")
						.param("jobTitle", "VP Sales")
						.param("email", "mpatterso@classicmodelcars.com")
						.param("extension", "x4611")
						.param("officeInput", "San Francisco")
						.param("managerInput", "1056"))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("statusMessage",
						"An employee cannot report to themselves. Please choose a different manager."))
				.andExpect(redirectedUrl("/employees?search=&page=0&size=5"));

		mockMvc.perform(post("/employees/save")
						.param("firstName", "Aarav")
						.param("lastName", "Mehta")
						.param("jobTitle", "President")
						.param("email", "dup@company.com")
						.param("extension", "x9001")
						.param("officeInput", "San Francisco")
						.param("managerInput", "No Manager"))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("statusMessage", "Duplicate email address"));

		mockMvc.perform(get("/employees").param("modal", "edit").param("editId", "9999"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Employee #9999 was not found.")));

		mockServer.verify();
	}
}
