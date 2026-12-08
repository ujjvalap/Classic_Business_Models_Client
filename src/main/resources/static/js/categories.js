document.addEventListener("DOMContentLoaded", function () {

    const categoryGrid = document.getElementById("categoryGrid");
    const noCategories = document.getElementById("noCategories");
    const searchInput = document.getElementById("categorySearch");

    fetch(API.PRODUCT_LINES)
        .then(response => {
            if (!response.ok) {
                throw new Error("Failed to load categories (" + response.status + ")");
            }

            return response.json();
        })
        .then(data => {

            const categories = Array.isArray(data)
                ? data
                : (data && (data.content || data.data)) || [];

            categoryGrid.innerHTML = "";

            categories.forEach(category => {

                const categoryName = category.productLine;
                if (!categoryName) {
                    return;
                }

                const card = document.createElement("a");
                card.className = "category-card";

                card.href = "/product-list/" +
                    encodeURIComponent(categoryName);

                const heading = document.createElement("h4");
                heading.textContent = categoryName;

                card.appendChild(heading);
                categoryGrid.appendChild(card);
            });

            if (searchInput && searchInput.value.trim().length > 0) {
                searchInput.dispatchEvent(new Event("input"));
            } else {
                noCategories.hidden = categories.length !== 0;
            }

        })
        .catch(error => {
            console.error("Category API Error:", error);
        });

});
