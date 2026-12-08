
document.addEventListener("DOMContentLoaded", function () {

    const categoryGrid = document.getElementById("categoryGrid");
    const noCategories = document.getElementById("noCategories");

    fetch(API.PRODUCT_LINES)
        .then(response => {
            if (!response.ok) {
                throw new Error("Failed to load categories");
            }

            return response.json();
        })
        .then(categories => {

            console.log("Categories from Backend:", categories);

            categoryGrid.innerHTML = "";

            categories.forEach(category => {

                const categoryName = category.productLine;

                const card = document.createElement("a");
                card.className = "category-card";

                card.href = "/product-list/" +
                    encodeURIComponent(categoryName);

                const heading = document.createElement("h4");
                heading.textContent = categoryName;

                card.appendChild(heading);
                categoryGrid.appendChild(card);
            });

            noCategories.hidden = categories.length !== 0;

        })
        .catch(error => {
            console.error("Category API Error:", error);
        });

});
