
const API_BASE_URL = "http://localhost:5000/api/customers";

// Get customer number from the current URL
const customerNumber = window.location.pathname.split("/").pop();

// HTML special characters safely display
function escapeHtml(value) {
    return String(value ?? "—").replace(/[&<>"']/g, function (character) {
        const characters = {
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#39;"
        };

        return characters[character];
    });
}

// Display a value safely
function displayValue(value) {
    return escapeHtml(value);
}

// Format currency values
function formatAmount(value) {
    if (value === null || value === undefined) {
        return "—";
    }

    return Number(value).toLocaleString("en-IN", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });
}

// Display customer information
function displayCustomer(customer) {

    if (!customer) {
        throw new Error("Customer data is empty.");
    }

    document.getElementById("customerNumber").textContent =
        displayValue(customer.customerNumber);

    document.getElementById("customerName").textContent =
        displayValue(customer.customerName);

    document.getElementById("contactFirstName").textContent =
        displayValue(customer.contactFirstName);

    document.getElementById("contactLastName").textContent =
        displayValue(customer.contactLastName);

    document.getElementById("phone").textContent =
        displayValue(customer.phone);

    document.getElementById("addressLine1").textContent =
        displayValue(customer.addressLine1);

    document.getElementById("addressLine2").textContent =
        displayValue(customer.addressLine2);

    document.getElementById("city").textContent =
        displayValue(customer.city);

    document.getElementById("state").textContent =
        displayValue(customer.state);

    document.getElementById("postalCode").textContent =
        displayValue(customer.postalCode);

    document.getElementById("country").textContent =
        displayValue(customer.country);

    document.getElementById("creditLimit").textContent =
        customer.creditLimit == null
            ? "—"
            : formatAmount(customer.creditLimit);
}

// Display assigned sales representative
function displaySalesRepresentative(salesRepresentative) {

    const container =
        document.getElementById("salesRepresentativeContent");

    if (!salesRepresentative) {
        container.innerHTML =
            "<p>No sales representative assigned.</p>";
        return;
    }

    container.innerHTML = `
        <div class="customer-detail-grid">
            <div>
                <label>Employee Number</label>
                <p>${displayValue(salesRepresentative.employeeNumber)}</p>
            </div>

            <div>
                <label>First Name</label>
                <p>${displayValue(salesRepresentative.firstName)}</p>
            </div>

            <div>
                <label>Last Name</label>
                <p>${displayValue(salesRepresentative.lastName)}</p>
            </div>

            <div>
                <label>Email</label>
                <p>${displayValue(salesRepresentative.email)}</p>
            </div>

            <div>
                <label>Job Title</label>
                <p>${displayValue(salesRepresentative.jobTitle)}</p>
            </div>
        </div>
    `;
}

// Display customer orders and purchased products
function displayOrders(orders) {

    const container = document.getElementById("customerOrders");

    if (!orders || orders.length === 0) {
        container.innerHTML = "<p>No orders found.</p>";
        return;
    }

    container.innerHTML = orders.map(order => {

        const products = order.products || [];

        const productRows = products.length > 0
            ? products.map(product => `
                <tr>
                    <td>${displayValue(product.productCode)}</td>
                    <td>${displayValue(product.productName)}</td>
                    <td>${displayValue(product.quantityOrdered)}</td>
                    <td>${formatAmount(product.priceEach)}</td>
                    <td>${displayValue(product.orderLineNumber)}</td>
                </tr>
            `).join("")
            : `<tr><td colspan="5">No products found.</td></tr>`;

        return `
            <div class="customer-order-card">

                <h4>Order #${displayValue(order.orderNumber)}</h4>

                <div class="customer-detail-grid">
                    <div>
                        <label>Order Date</label>
                        <p>${displayValue(order.orderDate)}</p>
                    </div>

                    <div>
                        <label>Required Date</label>
                        <p>${displayValue(order.requiredDate)}</p>
                    </div>

                    <div>
                        <label>Shipped Date</label>
                        <p>${displayValue(order.shippedDate)}</p>
                    </div>

                    <div>
                        <label>Status</label>
                        <p>${displayValue(order.status)}</p>
                    </div>

                    <div>
                        <label>Comments</label>
                        <p>${displayValue(order.comments)}</p>
                    </div>
                </div>

                <h4>Purchased Products</h4>

                <div class="customer-table-container">
                    <table class="customer-table">
                        <thead>
                            <tr>
                                <th>Product Code</th>
                                <th>Product Name</th>
                                <th>Quantity</th>
                                <th>Price Each</th>
                                <th>Order Line</th>
                            </tr>
                        </thead>

                        <tbody>
                            ${productRows}
                        </tbody>
                    </table>
                </div>

            </div>
        `;

    }).join("");
}

// Display payment history
function displayPayments(payments) {

    const container = document.getElementById("customerPayments");

    if (!payments || payments.length === 0) {
        container.innerHTML = `
            <tr>
                <td colspan="3" class="customer-message">
                    No payments found.
                </td>
            </tr>
        `;
        return;
    }

    container.innerHTML = payments.map(payment => `
        <tr>
            <td>${displayValue(payment.checkNumber)}</td>
            <td>${displayValue(payment.paymentDate)}</td>
            <td>${formatAmount(payment.amount)}</td>
        </tr>
    `).join("");
}

// Fetch customer details from backend
async function loadCustomerDetails() {

    const message =
        document.getElementById("customerDetailsMessage");

    const content =
        document.getElementById("customerDetailsContent");

    if (!/^\d+$/.test(customerNumber)) {
        message.textContent = "Invalid customer number.";
        return;
    }

    try {

        const response = await fetch(
            `${API_BASE_URL}/${customerNumber}/details`
        );

        if (!response.ok) {
            throw new Error(
                response.status === 404
                    ? "Customer not found."
                    : `Unable to load customer details. Status: ${response.status}`
            );
        }

        const data = await response.json();

        console.log("Customer API Response:", data);

        // Backend returns Customer object directly
        displayCustomer(data);

        // Current backend API does not return these sections
        displaySalesRepresentative(null);
        displayOrders([]);
        displayPayments([]);

        message.hidden = true;
        content.hidden = false;

    } catch (error) {

        message.textContent = error.message;
        content.hidden = true;

        console.error("Customer Details Error:", error);
    }
}

// Load details when page opens
document.addEventListener("DOMContentLoaded", loadCustomerDetails);
