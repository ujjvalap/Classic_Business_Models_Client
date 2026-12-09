
// ==========================================
// CUSTOMER SCREEN 1 - CUSTOMER LIST
// ==========================================

// Backend API URL
const API_BASE_URL = "http://localhost:5000/api/customers";

// HTML Elements
const customerTableBody = document.getElementById("customerTableBody");
const customerSearch = document.getElementById("customerSearch");
const customerPagination = document.getElementById("customerPagination");

// Pagination Settings
const RECORDS_PER_PAGE = 10;

let customers = [];
let currentPage = 1;


// ==========================================
// 1. FETCH ALL CUSTOMERS
// ==========================================

async function loadCustomers() {

    customerTableBody.innerHTML = `
        <tr>
            <td colspan="7" class="customer-message">
                Loading customers...
            </td>
        </tr>
    `;

    try {

        const response = await fetch(API_BASE_URL);

        if (!response.ok) {
            throw new Error("Unable to fetch customer records.");
        }

        customers = await response.json();

        currentPage = 1;

        displayCustomers();

    } catch (error) {

        console.error("Customer Loading Error:", error);

        customerTableBody.innerHTML = `
            <tr>
                <td colspan="7" class="customer-message">
                    Unable to load customers. Please check the backend server.
                </td>
            </tr>
        `;

        customerPagination.innerHTML = "";
    }
}


// ==========================================
// 2. DISPLAY CUSTOMERS IN TABLE
// ==========================================

function displayCustomers() {

    customerTableBody.innerHTML = "";

    if (!customers || customers.length === 0) {

        customerTableBody.innerHTML = `
            <tr>
                <td colspan="7" class="customer-message">
                    No customers found.
                </td>
            </tr>
        `;

        customerPagination.innerHTML = "";

        return;
    }

    const startIndex = (currentPage - 1) * RECORDS_PER_PAGE;

    const endIndex = startIndex + RECORDS_PER_PAGE;

    const currentCustomers = customers.slice(startIndex, endIndex);

    currentCustomers.forEach((customer, index) => {

        const row = document.createElement("tr");

        // Serial number continues across pages
        const serialNumber = startIndex + index + 1;

        row.innerHTML = `
            <td>${serialNumber}</td>

            <td>${escapeHTML(customer.customerName)}</td>

            <td>
                ${escapeHTML(customer.contactFirstName)}
                ${escapeHTML(customer.contactLastName)}
            </td>

            <td>${escapeHTML(customer.phone)}</td>

            <td>${escapeHTML(customer.city)}</td>

            <td>${escapeHTML(customer.country)}</td>

            <td>
                <button type="button"
                        class="customer-action-btn customer-view-btn"
                        data-action="view"
                        data-customer-number="${escapeHTML(customer.customerNumber)}">
                    <i class="fa-solid fa-eye"></i>
                    View
                </button>

                <button type="button"
                        class="customer-action-btn customer-edit-btn"
                        data-action="update"
                        data-customer-number="${escapeHTML(customer.customerNumber)}">
                    <i class="fa-solid fa-pen"></i>
                    Update
                </button>
            </td>
        `;

        customerTableBody.appendChild(row);
    });

    displayPagination();
}


// ==========================================
// 3. CUSTOMER SEARCH
// ==========================================

async function searchCustomers(searchText) {

    const searchValue = searchText.trim();

    if (searchValue === "") {

        await loadCustomers();

        return;
    }

    customerTableBody.innerHTML = `
        <tr>
            <td colspan="7" class="customer-message">
                Searching customers...
            </td>
        </tr>
    `;

    try {

        const searchURL =
            `${API_BASE_URL}/search?customerName=${encodeURIComponent(searchValue)}`;

        const response = await fetch(searchURL);

        if (!response.ok) {
            throw new Error("Customer search failed.");
        }

        customers = await response.json();

        currentPage = 1;

        displayCustomers();

    } catch (error) {

        console.error("Customer Search Error:", error);

        customerTableBody.innerHTML = `
            <tr>
                <td colspan="7" class="customer-message">
                    Unable to search customers.
                </td>
            </tr>
        `;

        customerPagination.innerHTML = "";
    }
}


// ==========================================
// 4. DISPLAY PAGINATION
// ==========================================

function displayPagination() {

    customerPagination.innerHTML = "";

    const totalPages = Math.ceil(customers.length / RECORDS_PER_PAGE);

    if (totalPages <= 1) {
        return;
    }

    // Previous Button
    const previousButton = document.createElement("button");

    previousButton.type = "button";
    previousButton.textContent = "Previous";
    previousButton.disabled = currentPage === 1;

    previousButton.addEventListener("click", () => {

        if (currentPage > 1) {

            currentPage--;

            displayCustomers();
        }
    });

    customerPagination.appendChild(previousButton);


    // Page Number Buttons
    for (let page = 1; page <= totalPages; page++) {

        const pageButton = document.createElement("button");

        pageButton.type = "button";
        pageButton.textContent = page;

        if (page === currentPage) {
            pageButton.classList.add("active");
        }

        pageButton.addEventListener("click", () => {

            currentPage = page;

            displayCustomers();
        });

        customerPagination.appendChild(pageButton);
    }


    // Next Button
    const nextButton = document.createElement("button");

    nextButton.type = "button";
    nextButton.textContent = "Next";
    nextButton.disabled = currentPage === totalPages;

    nextButton.addEventListener("click", () => {

        if (currentPage < totalPages) {

            currentPage++;

            displayCustomers();
        }
    });

    customerPagination.appendChild(nextButton);
}


// ==========================================
// 5. SAFE HTML TEXT
// ==========================================

function escapeHTML(value) {

    if (value === null || value === undefined) {
        return "";
    }

    return String(value).replace(/[&<>"']/g, character => {

        const entities = {
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#39;"
        };

        return entities[character];
    });
}


// ==========================================
// 6. VIEW AND UPDATE BUTTON ACTIONS
// ==========================================

customerTableBody.addEventListener("click", event => {

    const button = event.target.closest("button[data-action]");

    if (!button) {
        return;
    }

    // Actual database primary key is used internally
    const customerNumber = button.dataset.customerNumber;

    const action = button.dataset.action;

    if (action === "view") {

        window.location.href =
            `/customer-view/${encodeURIComponent(customerNumber)}`;
    }

    if (action === "update") {

        window.location.href =
            `/customer-update/${encodeURIComponent(customerNumber)}`;
    }
});


// ==========================================
// 7. SEARCH INPUT EVENT
// ==========================================

customerSearch.addEventListener("input", () => {

    searchCustomers(customerSearch.value);
});


// ==========================================
// 8. LOAD CUSTOMERS WHEN PAGE OPENS
// ==========================================

document.addEventListener("DOMContentLoaded", () => {

    loadCustomers();

});
