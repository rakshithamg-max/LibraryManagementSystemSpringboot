/* =====================================================================
   Product Management System - frontend logic (Vanilla JS + Fetch API)
   Talks to the Spring Boot REST API at /api/v1/products
   ===================================================================== */
'use strict';

const API_BASE = '/api/v1/products';
const LOW_STOCK_LIMIT = 5; // quantity below this value = low stock

/* ----------------------------- State ----------------------------- */
let allProducts = [];
let tableSource = [];
let deleteTarget = null;
let deleteModal = null;

const $ = (id) => document.getElementById(id);

/* ----------------------------- Helpers ----------------------------- */
class ApiError extends Error {
    constructor(message, status, fieldErrors) {
        super(message);
        this.status = status;
        this.fieldErrors = fieldErrors || null;
    }
}

function escapeHtml(value) {
    return String(value ?? '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

const currencyFormat = new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR'
});

function formatPrice(value) {
    return currencyFormat.format(Number(value));
}

/* Wrapper around fetch(): returns parsed JSON (or null for 204) and throws ApiError on failure. */
async function apiRequest(url, options = {}) {
    const headers = { Accept: 'application/json' };

    if (options.body) {
        headers['Content-Type'] = 'application/json';
    }

    let response;

    try {
        response = await fetch(url, { ...options, headers });
    } catch (networkError) {
        throw new ApiError(
            'Cannot reach the server. Make sure the Spring Boot application is running.',
            0
        );
    }

    let data = null;

    if (response.status !== 204) {
        const text = await response.text();

        if (text) {
            try {
                data = JSON.parse(text);
            } catch (e) {
                data = null;
            }
        }
    }

    if (!response.ok) {
        let message = (data && data.message)
            ? data.message
            : 'Request failed (HTTP ' + response.status + ').';

        if (data && data.fieldErrors) {
            message += ': ' + Object.values(data.fieldErrors).join('; ');
        }

        throw new ApiError(
            message,
            response.status,
            data ? data.fieldErrors : null
        );
    }

    return data;
}

/* ----------------------------- Alerts / loading ----------------------------- */
function showAlert(type, message) {
    const alert = document.createElement('div');
    alert.className = 'alert alert-' + type + ' alert-dismissible fade show';
    alert.setAttribute('role', 'alert');

    const text = document.createElement('span');
    text.textContent = message;

    const close = document.createElement('button');
    close.type = 'button';
    close.className = 'btn-close';
    close.setAttribute('data-bs-dismiss', 'alert');
    close.setAttribute('aria-label', 'Close');

    alert.append(text, close);
    $('alertArea').prepend(alert);

    setTimeout(() => {
        if (alert.isConnected) {
            bootstrap.Alert.getOrCreateInstance(alert).close();
        }
    }, type === 'danger' ? 9000 : 5000);
}

function setLoading(isLoading) {
    $('tableLoading').classList.toggle('d-none', !isLoading);
}

/* ----------------------------- Stock status ----------------------------- */
function isLowStock(quantity) {
    return Number(quantity) < LOW_STOCK_LIMIT;
}

function stockBadge(quantity) {
    const q = Number(quantity);

    if (q === 0) {
        return '<span class="badge badge-low">Out of stock</span>';
    }

    if (q < LOW_STOCK_LIMIT) {
        return '<span class="badge badge-low">Low stock: only ' + q + ' left</span>';
    }

    return '<span class="badge badge-ok">In stock</span>';
}

/* ----------------------------- Rendering ----------------------------- */
function renderDashboardSummary() {
    const totalProducts = allProducts.length;
    const totalQuantity = allProducts.reduce(
        (sum, p) => sum + Number(p.quantity),
        0
    );
    const lowStockCount = allProducts.filter(
        (p) => isLowStock(p.quantity)
    ).length;

    $('statTotal').textContent = totalProducts.toLocaleString('en-IN');
    $('statQuantity').textContent = totalQuantity.toLocaleString('en-IN');
    $('statLow').textContent = lowStockCount.toLocaleString('en-IN');
}

function renderCategorySuggestions() {
    const categories = [
        ...new Set(allProducts.map((p) => p.category))
    ].sort((a, b) => a.localeCompare(b));

    $('categoryList').innerHTML = categories
        .map((c) => '<option value="' + escapeHtml(c) + '"></option>')
        .join('');
}

function productRowHtml(p, withActions) {
    const low = isLowStock(p.quantity);

    let html = '<tr class="' + (low ? 'low-stock-row' : '') + '">' +
        '<td>' + escapeHtml(p.productId) + '</td>' +
        '<td class="fw-semibold">' + escapeHtml(p.productName) + '</td>' +
        '<td>' + escapeHtml(p.category) + '</td>' +
        '<td class="text-end">' + formatPrice(p.price) + '</td>' +
        '<td class="text-end qty-cell">' + escapeHtml(p.quantity) + '</td>' +
        '<td>' + stockBadge(p.quantity) + '</td>';

    if (withActions) {
        html += '<td class="text-end action-buttons">' +
            '<button type="button" class="btn btn-sm btn-outline-primary me-1" data-action="edit" data-id="' + escapeHtml(p.productId) + '">Edit</button>' +
            '<button type="button" class="btn btn-sm btn-outline-danger" data-action="delete" data-id="' + escapeHtml(p.productId) + '">Delete</button>' +
            '</td>';
    }

    return html + '</tr>';
}

function renderProductTable() {
    const term = $('searchInput').value.trim().toLowerCase();

    const rows = tableSource.filter((p) => {
        if (!term) {
            return true;
        }

        return String(p.productId).includes(term) ||
            p.productName.toLowerCase().includes(term) ||
            p.category.toLowerCase().includes(term);
    });

    $('productTableBody').innerHTML = rows
        .map((p) => productRowHtml(p, true))
        .join('');

    const empty = rows.length === 0;

    $('productTable').classList.toggle('d-none', empty);
    $('emptyState').classList.toggle('d-none', !empty);

    if (empty) {
        if (allProducts.length === 0) {
            $('emptyTitle').textContent = 'No products yet';
            $('emptyText').textContent = 'Use the form to add your first product.';
        } else {
            $('emptyTitle').textContent = 'No matching products';
            $('emptyText').textContent = 'Try a different search or filter, or choose Show all.';
        }
    }
}

function setActiveFilter(label) {
    $('activeFilter').classList.toggle('d-none', !label);
    $('activeFilterText').textContent = label || '';
}

/* ----------------------------- API functions ----------------------------- */

/* GET all products and refresh the table, summary cards and category suggestions. */
async function loadProducts() {
    setLoading(true);

    try {
        allProducts = await apiRequest(API_BASE);
        tableSource = allProducts;

        setActiveFilter('');
        renderDashboardSummary();
        renderCategorySuggestions();
        renderProductTable();
    } catch (error) {
        showAlert('danger', 'Could not load products. ' + error.message);
    } finally {
        setLoading(false);
    }
}

/* POST a new product. */
async function addProduct(payload) {
    const created = await apiRequest(API_BASE, {
        method: 'POST',
        body: JSON.stringify(payload)
    });

    showAlert(
        'success',
        'Product "' + created.productName +
        '" was added with ID ' + created.productId + '.'
    );

    return created;
}

/* GET one product by ID. */
async function getProductById(productId) {
    return apiRequest(API_BASE + '/' + encodeURIComponent(productId));
}

/* PUT (update) an existing product. */
async function updateProduct(productId, payload) {
    const updated = await apiRequest(
        API_BASE + '/' + encodeURIComponent(productId),
        {
            method: 'PUT',
            body: JSON.stringify(payload)
        }
    );

    showAlert('success', 'Product "' + updated.productName + '" was updated.');
    return updated;
}

/* DELETE a product. */
async function deleteProduct(productId) {
    await apiRequest(API_BASE + '/' + encodeURIComponent(productId), {
        method: 'DELETE'
    });

    showAlert('success', 'Product ' + productId + ' was deleted.');
}

/* GET products priced at or above minPrice. Returns an array. */
function filterByPrice(minPrice) {
    const params = new URLSearchParams({ minPrice: minPrice });
    return apiRequest(API_BASE + '/reports/price?' + params.toString());
}

function filterByCategory(category) {
    const params = new URLSearchParams({ category: category });
    return apiRequest(API_BASE + '/reports/category?' + params.toString());
}

function loadTopStock(limit) {
    const params = new URLSearchParams({ limit: limit });
    return apiRequest(API_BASE + '/reports/top-stock?' + params.toString());
}

/* GET products with quantity below 5. Returns an array. */
function loadLowStock() {
    return apiRequest(API_BASE + '/reports/low-stock');
}

/* ----------------------------- Form handling ----------------------------- */
const FIELD_IDS = ['productName', 'category', 'price', 'quantity'];

function clearFieldErrors() {
    FIELD_IDS.forEach((id) => {
        $(id).classList.remove('is-invalid');
        $(id + 'Error').textContent = '';
    });
}

function setFieldError(id, message) {
    $(id).classList.add('is-invalid');
    $(id + 'Error').textContent = message;
}

/* Validates the form. Returns the payload, or null when something is invalid. */
function validateForm() {
    clearFieldErrors();

    let valid = true;

    const productName = $('productName').value.trim();
    const category = $('category').value.trim();
    const priceText = $('price').value.trim();
    const quantityText = $('quantity').value.trim();

    if (!productName) {
        setFieldError('productName', 'Enter a product name.');
        valid = false;
    } else if (productName.length > 100) {
        setFieldError('productName', 'Use at most 100 characters.');
        valid = false;
    }

    if (!category) {
        setFieldError('category', 'Enter a category.');
        valid = false;
    } else if (category.length > 100) {
        setFieldError('category', 'Use at most 100 characters.');
        valid = false;
    }

	if (!priceText) {
	    setFieldError('price', 'Enter a price.');
	    valid = false;
	} else if (!/^\d{1,8}(\.\d{1,2})?$/.test(priceText)) {
	    setFieldError('price', 'Use a positive number with at most 2 decimal places.');
	    valid = false;
	} else if (Number(priceText) <= 0) {
	    setFieldError('price', 'Price must be greater than 0.00.');
	    valid = false;
	} else if (Number(priceText) > 99999) {
	    setFieldError('price', 'Price must not exceed 99999.');
	    valid = false;
	}

    if (!quantityText) {
        setFieldError('quantity', 'Enter a quantity.');
        valid = false;
    } else if (!/^\d+$/.test(quantityText) || Number(quantityText) > 2147483647) {
        setFieldError('quantity', 'Quantity must be a whole number, 0 or more.');
        valid = false;
    }

    if (!valid) {
        return null;
    }

    return {
        productName,
        category,
        price: Number(priceText),
        quantity: Number(quantityText)
    };
}

function resetForm() {
    $('productForm').reset();
    $('productId').value = '';
    clearFieldErrors();

    $('formTitle').textContent = 'Add product';
    $('saveBtn').textContent = 'Add product';
    $('formCard').classList.remove('editing');
}

function fillFormForEdit(product) {
    clearFieldErrors();

    $('productId').value = product.productId;
    $('productName').value = product.productName;
    $('category').value = product.category;
    $('price').value = product.price;
    $('quantity').value = product.quantity;

    $('formTitle').textContent = 'Edit product #' + product.productId;
    $('saveBtn').textContent = 'Update product';
    $('formCard').classList.add('editing');

    $('formCard').scrollIntoView({
        behavior: 'smooth',
        block: 'start'
    });

    $('productName').focus();
}

async function handleFormSubmit(event) {
    event.preventDefault();

    const payload = validateForm();

    if (!payload) {
        return;
    }

    const editingId = $('productId').value;
    const saveBtn = $('saveBtn');

    saveBtn.disabled = true;

    try {
        if (editingId) {
            await updateProduct(editingId, payload);
        } else {
            await addProduct(payload);
        }

        resetForm();
        await loadProducts();
    } catch (error) {
        if (error.fieldErrors) {
            Object.entries(error.fieldErrors).forEach(([field, message]) => {
                if (FIELD_IDS.includes(field)) {
                    setFieldError(field, message);
                }
            });
        }

        showAlert(
            'danger',
            (editingId ? 'Update failed. ' : 'Could not add product. ') +
            error.message
        );

        if (error.status === 404) {
            resetForm();
            await loadProducts();
        }
    } finally {
        saveBtn.disabled = false;
    }
}

/* ----------------------------- Table actions ----------------------------- */
async function handleEdit(productId) {
    try {
        const product = await getProductById(productId);
        fillFormForEdit(product);
    } catch (error) {
        showAlert('danger', 'Could not load the product. ' + error.message);

        if (error.status === 404) {
            await loadProducts();
        }
    }
}

function handleDeleteClick(productId) {
    const product = allProducts.find(
        (p) => String(p.productId) === String(productId)
    );

    if (!product) {
        return;
    }

    deleteTarget = product;

    $('deleteProductName').textContent = product.productName;
    $('deleteProductId').textContent = product.productId;

    deleteModal.show();
}

async function confirmDelete() {
    if (!deleteTarget) {
        return;
    }

    const target = deleteTarget;
    const btn = $('confirmDeleteBtn');

    btn.disabled = true;

    try {
        await deleteProduct(target.productId);

        if ($('productId').value === String(target.productId)) {
            resetForm();
        }
    } catch (error) {
        showAlert('danger', 'Delete failed. ' + error.message);
    } finally {
        btn.disabled = false;
        deleteTarget = null;
        deleteModal.hide();
        await loadProducts();
    }
}

/* ----------------------------- Table filters ----------------------------- */
async function applyTableFilter(fetcher, label) {
    setLoading(true);

    try {
        tableSource = await fetcher();
        setActiveFilter(label);
        renderProductTable();
    } catch (error) {
        showAlert('danger', 'Filter failed. ' + error.message);
    } finally {
        setLoading(false);
    }
}

function handlePriceFilter() {
    const text = $('filterMinPrice').value.trim();

    if (text === '' || isNaN(Number(text)) || Number(text) < 0) {
        showAlert('warning', 'Enter a minimum price of 0 or more.');
        return;
    }

    applyTableFilter(
        () => filterByPrice(text),
        'Price at or above ' + formatPrice(text)
    );
}

function handleCategoryFilter() {
    const text = $('filterCategory').value.trim();

    if (!text) {
        showAlert('warning', 'Enter a category to filter by.');
        return;
    }

    applyTableFilter(
        () => filterByCategory(text),
        'Category: ' + text
    );
}

function clearTableFilters() {
    $('searchInput').value = '';
    $('filterMinPrice').value = '';
    $('filterCategory').value = '';

    loadProducts();
}

/* ----------------------------- Reports ----------------------------- */
async function showReport(title, fetcher) {
    $('reportResult').classList.remove('d-none');
    $('reportTitle').textContent = title;
    $('reportLoading').classList.remove('d-none');
    $('reportEmpty').classList.add('d-none');

    try {
        const rows = await fetcher();

        $('reportTableBody').innerHTML = rows
            .map((p) => productRowHtml(p, false))
            .join('');

        $('reportEmpty').classList.toggle('d-none', rows.length > 0);
        $('reportTitle').textContent = title + ' (' + rows.length + ' found)';
    } catch (error) {
        $('reportTableBody').innerHTML = '';
        $('reportResult').classList.add('d-none');

        showAlert('danger', 'Report failed. ' + error.message);
    } finally {
        $('reportLoading').classList.add('d-none');
    }
}

function handlePriceReport(event) {
    event.preventDefault();

    const text = $('reportMinPrice').value.trim();

    if (text === '' || isNaN(Number(text)) || Number(text) < 0) {
        showAlert('warning', 'Enter a minimum price of 0 or more for the price report.');
        return;
    }

    showReport(
        'Price report: priced at or above ' + formatPrice(text),
        () => filterByPrice(text)
    );
}

function handleCategoryReport(event) {
    event.preventDefault();

    const text = $('reportCategory').value.trim();

    if (!text) {
        showAlert('warning', 'Enter a category for the category report.');
        return;
    }

    showReport(
        'Category report: ' + text,
        () => filterByCategory(text)
    );
}

function handleTopStockReport(event) {
    event.preventDefault();

    const text = $('reportLimit').value.trim();

    if (!/^\d+$/.test(text) || Number(text) < 1) {
        showAlert('warning', 'Enter a whole number of 1 or more for the top-stock report.');
        return;
    }

    showReport(
        'Top-stock report: top ' + text + ' by quantity',
        () => loadTopStock(text)
    );
}

function handleLowStockReport() {
    showReport(
        'Low-stock report: quantity below ' + LOW_STOCK_LIMIT,
        () => loadLowStock()
    );
}

/* ----------------------------- Init ----------------------------- */
document.addEventListener('DOMContentLoaded', () => {
    deleteModal = new bootstrap.Modal($('deleteModal'));

    $('productForm').addEventListener('submit', handleFormSubmit);
    $('resetBtn').addEventListener('click', resetForm);
	$('price').addEventListener('input', function () {
	    if (Number(this.value) > 99999) {
	        this.value = this.value.slice(0, -1);
	    }
	});

    $('productTableBody').addEventListener('click', (event) => {
        const button = event.target.closest('button[data-action]');

        if (!button) {
            return;
        }

        if (button.dataset.action === 'edit') {
            handleEdit(button.dataset.id);
        }

        if (button.dataset.action === 'delete') {
            handleDeleteClick(button.dataset.id);
        }
    });

    $('confirmDeleteBtn').addEventListener('click', confirmDelete);

    $('searchInput').addEventListener('input', renderProductTable);
    $('btnFilterPrice').addEventListener('click', handlePriceFilter);
    $('btnFilterCategory').addEventListener('click', handleCategoryFilter);
    $('btnShowAll').addEventListener('click', clearTableFilters);
    $('clearFilterBtn').addEventListener('click', clearTableFilters);

    $('filterMinPrice').addEventListener('keydown', (e) => {
        if (e.key === 'Enter') {
            handlePriceFilter();
        }
    });

    $('filterCategory').addEventListener('keydown', (e) => {
        if (e.key === 'Enter') {
            handleCategoryFilter();
        }
    });

    $('btnRefresh').addEventListener('click', loadProducts);

    $('priceReportForm').addEventListener('submit', handlePriceReport);
    $('categoryReportForm').addEventListener('submit', handleCategoryReport);
    $('topStockReportForm').addEventListener('submit', handleTopStockReport);
    $('btnLowStockReport').addEventListener('click', handleLowStockReport);

    $('btnClearReport').addEventListener('click', () => {
        $('reportResult').classList.add('d-none');
    });

    loadProducts();
});

/* =====================================================================
   Sidebar quick actions: Add / Edit by ID / Delete by ID
   ===================================================================== */
(function () {
    let idModal = null;
    let idAction = null;
    let pendingProduct = null;

    function openIdModal(action) {
        idAction = action;
        pendingProduct = null;

        $('idModalTitle').textContent = action === 'edit'
            ? 'Edit product by ID'
            : 'Delete product by ID';

        $('idModalSubmit').textContent = action === 'edit'
            ? 'Find and edit'
            : 'Find and delete';

        $('idModalSubmit').className = 'btn ' +
            (action === 'edit' ? 'btn-primary' : 'btn-danger');

        $('lookupId').value = '';
        $('lookupId').classList.remove('is-invalid');
        $('lookupIdError').textContent = '';

        idModal.show();
    }

    async function handleIdLookup(event) {
        event.preventDefault();

        const text = $('lookupId').value.trim();

        if (!/^\d+$/.test(text) || Number(text) < 1) {
            $('lookupId').classList.add('is-invalid');
            $('lookupIdError').textContent = 'Enter a valid Product ID (1 or more).';
            return;
        }

        const submit = $('idModalSubmit');
        submit.disabled = true;

        try {
            pendingProduct = await getProductById(text);
            idModal.hide();
        } catch (error) {
            $('lookupId').classList.add('is-invalid');
            $('lookupIdError').textContent = error.status === 404
                ? 'No product found with ID ' + text + '.'
                : error.message;
        } finally {
            submit.disabled = false;
        }
    }

    document.addEventListener('DOMContentLoaded', () => {
        idModal = new bootstrap.Modal($('idModal'));

        $('sideAddBtn').addEventListener('click', () => {
            resetForm();
            $('manage').scrollIntoView({
                behavior: 'smooth',
                block: 'start'
            });
            $('productName').focus({ preventScroll: true });
        });

        $('sideEditBtn').addEventListener('click', () => {
            openIdModal('edit');
        });

        $('sideDeleteBtn').addEventListener('click', () => {
            openIdModal('delete');
        });

        $('idForm').addEventListener('submit', handleIdLookup);

        $('idModal').addEventListener('shown.bs.modal', () => {
            $('lookupId').focus();
        });

        $('idModal').addEventListener('hidden.bs.modal', () => {
            if (!pendingProduct) {
                return;
            }

            const product = pendingProduct;
            pendingProduct = null;

            if (idAction === 'edit') {
                fillFormForEdit(product);
            } else {
                deleteTarget = product;

                $('deleteProductName').textContent = product.productName;
                $('deleteProductId').textContent = product.productId;

                deleteModal.show();
            }
        });
    });
})();