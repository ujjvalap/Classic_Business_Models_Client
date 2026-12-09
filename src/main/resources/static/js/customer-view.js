const API_BASE_URL = "/api/customers";
const EMPLOYEE_API_URL = "/api/v1/employees";

// Get customer number safely from the current URL (handles trailing slash)
const customerNumber = window.location.pathname.split("/").filter(Boolean).pop() || "";

function escapeHtml(value) {
    if (value === null || value === undefined || String(value).trim() === "") {
        return "—";
    }
    return String(value).replace(/[&<>"']/g, function (character) {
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

function displayValue(value) {
    return escapeHtml(value);
}

function formatAmount(value) {
    if (value === null || value === undefined || String(value).trim() === "") {
        return "—";
    }
    const num = Number(value);
    if (!Number.isFinite(num)) {
        return "—";
    }
    return num.toLocaleString("en-IN", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });
}

function unwrapCustomerPayload(payload) {
    let root = Array.isArray(payload) ? payload[0] : payload;
    if (root && typeof root === "object" && root.data && typeof root.data === "object" && !Array.isArray(root.data)) {
        root = root.data;
    }
    if (!root || typeof root !== "object") {
        return { customer: null, salesRep: null, orders: [], payments: [] };
    }

    const wrappedCustomer = root.customer || root.customerDetails || root.customerInfo;
    const customer = (wrappedCustomer && typeof wrappedCustomer === "object")
        ? wrappedCustomer
        : ((root.customerNumber != null || root.customerName != null || root.id != null) ? root : null);

    const salesRep = root.salesRepresentative || root.salesRep || root.employee
        || (customer && (customer.salesRepresentative || customer.salesRep || customer.employee))
        || null;

    const orders = root.orders || root.orderHistory || (customer && customer.orders) || [];
    const payments = root.payments || root.paymentHistory || (customer && customer.payments) || [];

    return { customer, salesRep, orders, payments };
}

function displayCustomer(customer) {
    if (!customer) {
        throw new Error("Customer data is empty.");
    }

    document.getElementById("customerNumber").textContent =
        displayValue(customer.customerNumber ?? customer.id);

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
        formatAmount(customer.creditLimit);
}

function displaySalesRepresentative(salesRepresentative) {
    const container = document.getElementById("salesRepresentativeContent");

    if (!salesRepresentative) {
        container.innerHTML = "<p>No sales representative assigned.</p>";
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

function displayOrders(orders) {
    const container = document.getElementById("customerOrders");

    if (!Array.isArray(orders) || orders.length === 0) {
        container.innerHTML = "<p>No orders found.</p>";
        return;
    }

    container.innerHTML = orders.map(order => {
        const products = order.products || order.items || order.orderDetails || [];

        const productRows = products.length > 0
            ? products.map(product => `
                <tr>
                    <td>${displayValue(product.productCode ?? product.id?.productCode)}</td>
                    <td>${displayValue(product.productName ?? product.product?.productName)}</td>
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

function displayPayments(payments) {
    const container = document.getElementById("customerPayments");

    if (!Array.isArray(payments) || payments.length === 0) {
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
            <td>${displayValue(payment.checkNumber ?? payment.id?.checkNumber)}</td>
            <td>${displayValue(payment.paymentDate)}</td>
            <td>${formatAmount(payment.amount)}</td>
        </tr>
    `).join("");
}

async function fetchJsonIfOk(url) {
    const response = await fetch(url, { headers: { "Accept": "application/json" } });
    if (!response.ok) {
        return { ok: false, status: response.status, data: null };
    }
    return { ok: true, status: response.status, data: await response.json() };
}

async function loadSalesRepFallback(salesRepEmployeeNumber) {
    if (salesRepEmployeeNumber === null || salesRepEmployeeNumber === undefined || String(salesRepEmployeeNumber).trim() === "") {
        return null;
    }
    try {
        const res = await fetchJsonIfOk(`${EMPLOYEE_API_URL}/${encodeURIComponent(salesRepEmployeeNumber)}`);
        if (!res.ok || !res.data) {
            return null;
        }
        return (res.data.data && typeof res.data.data === "object") ? res.data.data : res.data;
    } catch (ignored) {
        return null;
    }
}

async function loadCustomerDetails() {
    const message = document.getElementById("customerDetailsMessage");
    const content = document.getElementById("customerDetailsContent");

    if (!/^\d+$/.test(customerNumber)) {
        message.textContent = "Invalid customer number.";
        content.hidden = true;
        return;
    }

    try {
        const endpoints = [
            `${API_BASE_URL}/${encodeURIComponent(customerNumber)}/details`,
            `${API_BASE_URL}/search/${encodeURIComponent(customerNumber)}`,
            `${API_BASE_URL}/${encodeURIComponent(customerNumber)}`
        ];

        let parsed = null;
        let lastStatus = 404;

        for (const url of endpoints) {
            const result = await fetchJsonIfOk(url);
            lastStatus = result.status;
            if (result.ok && result.data) {
                const candidate = unwrapCustomerPayload(result.data);
                if (candidate.customer) {
                    parsed = candidate;
                    break;
                }
            }
        }

        if (!parsed || !parsed.customer) {
            throw new Error(
                lastStatus === 404
                    ? "Customer not found."
                    : `Unable to load customer details. Status: ${lastStatus}`
            );
        }

        let salesRep = parsed.salesRep;
        if (!salesRep && parsed.customer.salesRepEmployeeNumber != null) {
            salesRep = await loadSalesRepFallback(parsed.customer.salesRepEmployeeNumber);
        }

        displayCustomer(parsed.customer);
        displaySalesRepresentative(salesRep);
        displayOrders(parsed.orders);
        displayPayments(parsed.payments);

        message.hidden = true;
        content.hidden = false;
    } catch (error) {
        message.textContent = error.message;
        content.hidden = true;
        console.error("Customer Details Error:", error);
    }
}

document.addEventListener("DOMContentLoaded", loadCustomerDetails);
