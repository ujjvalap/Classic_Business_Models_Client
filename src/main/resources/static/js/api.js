// Same-origin base URL so frontend JS never triggers CORS; Java api/ package forwards /api/** to backend.
const API_BASE_URL = "";

const API = {
    PRODUCT_LINES: `${API_BASE_URL}/api/v1/product-lines`,
    PRODUCTS: `${API_BASE_URL}/api/v1/products`,
    PRODUCTS_BY_LINE: function (productLine) {
        return `${API_BASE_URL}/api/v1/products/by-line/${encodeURIComponent(productLine)}`;
    },
    PRODUCT_BY_CODE: function (productCode) {
        return `${API_BASE_URL}/api/v1/products/${encodeURIComponent(productCode)}`;
    }
};
