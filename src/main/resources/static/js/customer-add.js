
// ==========================================
// CUSTOMER SCREEN 2 - ADD CUSTOMER
// ==========================================

// Backend API URL
const API_URL = "http://localhost:5000/api/customers";

// Customer Form
const customerForm = document.getElementById("customerForm");

// Handle Form Submission
customerForm.addEventListener("submit", async function (event) {

    // Prevent normal page refresh
    event.preventDefault();

    // Collect form values
    const customerData = {
        customerNumber: Number(document.getElementById("customerNumber").value),
        customerName: document.getElementById("customerName").value.trim(),
        contactFirstName: document.getElementById("contactFirstName").value.trim(),
        contactLastName: document.getElementById("contactLastName").value.trim(),
        phone: document.getElementById("phone").value.trim(),
        addressLine1: document.getElementById("addressLine1").value.trim(),
        addressLine2: getOptionalValue("addressLine2"),
        city: document.getElementById("city").value.trim(),
        state: getOptionalValue("state"),
        postalCode: getOptionalValue("postalCode"),
        country: document.getElementById("country").value.trim(),
        salesRepEmployeeNumber: getOptionalNumber("salesRepEmployeeNumber"),
        creditLimit: getOptionalNumber("creditLimit")
    };

    try {

        // Send POST request to backend
        const response = await fetch(API_URL, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(customerData)
        });

        // Read backend response
        const responseText = await response.text();

        let responseData = null;

        try {
            responseData = responseText ? JSON.parse(responseText) : null;
        } catch {
            responseData = responseText;
        }

        // Handle unsuccessful response
        if (!response.ok) {

            let errorMessage = "Unable to add customer.";

            if (response.status === 400) {
                errorMessage = "Invalid customer details. Please check the entered information.";
            } else if (response.status === 409) {
                errorMessage = "Customer number already exists. Please use another number.";
            } else if (responseData && typeof responseData === "object") {
                errorMessage = responseData.message || errorMessage;
            }

            alert(errorMessage);
            return;
        }

        // Customer successfully added
        alert("Customer added successfully!");

        // Redirect to Customer List
        window.location.href = "/customer-list";

    } catch (error) {

        console.error("Add Customer Error:", error);

        alert("Unable to connect to the backend server. Please try again.");

    }

});


// Get optional text values
function getOptionalValue(fieldId) {

    const value = document.getElementById(fieldId).value.trim();

    return value === "" ? null : value;
}


// Get optional numeric values
function getOptionalNumber(fieldId) {

    const value = document.getElementById(fieldId).value.trim();

    return value === "" ? null : Number(value);
}
