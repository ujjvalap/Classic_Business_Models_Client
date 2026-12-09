package com.classicbusinessmodel.classicbusinessmodel;

import com.classicbusinessmodel.classicbusinessmodel.controller.EmployeePageController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EmployeePageController.class)
class EmployeePageControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void employeeListPageRendersInlineJsWithAllSimpleApiOperations() throws Exception {
		mockMvc.perform(get("/employees"))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("/js/"))))
				.andExpect(content().string(not(containsString("<datalist"))))
				.andExpect(content().string(not(containsString("<select"))))
				.andExpect(content().string(not(containsString("btn-delete"))))
				.andExpect(content().string(containsString("ClassicModels")))
				.andExpect(content().string(containsString("id=\"currentRowSize\" class=\"stepper-value\">5</span>")))
				.andExpect(content().string(containsString("decreaseRowsBtn")))
				.andExpect(content().string(containsString("increaseRowsBtn")))
				.andExpect(content().string(containsString("id=\"formJobTitle\"")))
				.andExpect(content().string(containsString("id=\"formOfficeInput\"")))
				.andExpect(content().string(containsString("id=\"formManagerInput\"")))
				.andExpect(content().string(containsString("EMP_API")))
				.andExpect(content().string(containsString("/api/v1/employees/get-all")))
				.andExpect(content().string(containsString("/api/v1/employees/add")))
				.andExpect(content().string(containsString("/api/v1/employees/managers")))
				.andExpect(content().string(containsString("/api/offices")))
				.andExpect(content().string(containsString("fetchAndSwapEmployees")))
				.andExpect(content().string(containsString("openAddModal")))
				.andExpect(content().string(containsString("openEditModal")))
				.andExpect(content().string(containsString("saveEmployee")))
				.andExpect(content().string(containsString("page * currentSize + index + 1")))
				.andExpect(content().string(containsString("?empNo=")));
	}

	@Test
	void employeeListBindsQueryAndInitialModalState() throws Exception {
		mockMvc.perform(get("/employees")
						.param("search", "Sales")
						.param("page", "1")
						.param("size", "8")
						.param("modal", "edit")
						.param("editId", "1056"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("value=\"Sales\"")))
				.andExpect(content().string(containsString("id=\"currentRowSize\" class=\"stepper-value\">8</span>")))
				.andExpect(content().string(containsString("data-initial-page=\"1\"")))
				.andExpect(content().string(containsString("data-initial-modal=\"edit\"")))
				.andExpect(content().string(containsString("data-initial-edit-id=\"1056\"")));
	}

	@Test
	void employeeDetailsPageRendersInlineJsApiLoaderWithoutExternalScripts() throws Exception {
		mockMvc.perform(get("/employees/view/1056"))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("/js/"))))
				.andExpect(content().string(not(containsString("id=\"detailEmployeeNumber\">1056<"))))
				.andExpect(content().string(containsString("Employee Details")))
				.andExpect(content().string(containsString("data-employee-id=\"1056\"")))
				.andExpect(content().string(containsString("href=\"/employees?modal=edit&amp;editId=1056\"")))
				.andExpect(content().string(containsString("loadEmployeeDetails")))
				.andExpect(content().string(containsString("/api/v1/employees/")));
	}
}
