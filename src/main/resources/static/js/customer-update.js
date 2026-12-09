
// ==========================================
// CUSTOMER SCREEN 3 - UPDATE CUSTOMER
// ==========================================

const API_URL = "http://localhost:5000/api/customers";

// Get customer number from the page URL
const customerNumber = window.location.pathname.split("/").pop();

// Get form element
const customerUpdateForm =
    document.getElementById("customerUpdateForm");


// 1. LOAD EXISTING CUSTOMER DETAILS
async function loadCustomerDetails() {

    try {

        const response = await fetch(
            `${API_URL}/search/${encodeURIComponent(customerNumber)}`
        );

        if (!response.ok) {
            throw new Error("Unable to load customer details.");
        }

        const customer = await response.json();

        // Fill form with existing customer data
        document.getElementById("customerNumber").value =
            customer.customerNumber ?? "";

        document.getElementById("customerName").value =
            customer.customerName ?? "";

        document.getElementById("contactFirstName").value =
            customer.contactFirstName ?? "";

        document.getElementById("contactLastName").value =
            customer.contactLastName ?? "";

        document.getElementById("phone").value =
            customer.phone ?? "";

        document.getElementById("addressLine1").value =
            customer.addressLine1 ?? "";

        document.getElementById("addressLine2").value =
            customer.addressLine2 ?? "";

        document.getElementById("city").value =
            customer.city ?? "";

        document.getElementById("state").value =
            customer.state ?? "";

        document.getElementById("postalCode").value =
            customer.postalCode ?? "";

        document.getElementById("country").value =
            customer.country ?? "";

        document.getElementById("salesRepEmployeeNumber").value =
            customer.salesRepEmployeeNumber ?? "";

        document.getElementById("creditLimit").value =
            customer.creditLimit ?? "";

    } catch (error) {

        console.error("Customer Loading Error:", error);

        alert("Unable to load customer details.");

        window.location.href = "/customer-list";
    }
}


// 2. UPDATE CUSTOMER DETAILS
customerUpdateForm.addEventListener("submit", async function (event) {

    event.preventDefault();

    const customerData = {

        customerName:
            document.getElementById("customerName").value.trim(),

        contactFirstName:
            document.getElementById("contactFirstName").value.trim(),

        contactLastName:
            document.getElementById("contactLastName").value.trim(),

        phone:
            document.getElementById("phone").value.trim(),

        addressLine1:
            document.getElementById("addressLine1").value.trim(),

        addressLine2:
            getOptionalValue("addressLine2"),

        city:
            document.getElementById("city").value.trim(),

        state:
            getOptionalValue("state"),

        postalCode:
            getOptionalValue("postalCode"),

        country:
            document.getElementById("country").value.trim(),

        salesRepEmployeeNumber:
            getOptionalNumber("salesRepEmployeeNumber"),

        creditLimit:
            getOptionalNumber("creditLimit")
    };

    try {

        const response = await fetch(
            `${API_URL}/${encodeURIComponent(customerNumber)}`,
            {
                method: "PUT",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(customerData)
            }
        );

        if (!response.ok) {

            let errorMessage = "Unable to update customer.";

            if (response.status === 400) {
                errorMessage =
                    "Invalid customer details. Please check the entered information.";
            } else if (response.status === 404) {
                errorMessage = "Customer not found.";
            } else if (response.status === 409) {
                errorMessage =
                    "Customer update conflicts with existing data.";
            }

            alert(errorMessage);
            return;
        }

        alert("Customer updated successfully!");

        window.location.href = "/customer-list";

    } catch (error) {

        console.error("Customer Update Error:", error);

        alert("Unable to connect to the backend server.");

    }

});


// 3. GET OPTIONAL TEXT VALUE
function getOptionalValue(fieldId) {

    const value = document.getElementById(fieldId).value.trim();

    return value === "" ? null : value;
}


// 4. GET OPTIONAL NUMBER VALUE
function getOptionalNumber(fieldId) {

    const value = document.getElementById(fieldId).value.trim();

    return value === "" ? null : Number(value);
}


// 5. LOAD CUSTOMER WHEN PAGE OPENS
loadCustomerDetails();