const state = {
  page: 0,
  totalPages: 0,
  lastRequest: null,
  controller: null,
};

const apiBase = (() => {
  const path = window.location.pathname;
  if (path.startsWith("/api/v1")) {
    return "/api/v1";
  }
  return "";
})();

const els = {
  form: document.querySelector("#searchForm"),
  products: document.querySelector("#products"),
  stateRegion: document.querySelector("#stateRegion"),
  facets: document.querySelector("#facets"),
  totalCount: document.querySelector("#totalCount"),
  pageLabel: document.querySelector("#pageLabel"),
  prevPage: document.querySelector("#prevPage"),
  nextPage: document.querySelector("#nextPage"),
  refreshSearch: document.querySelector("#refreshSearch"),
  reindexButton: document.querySelector("#reindexButton"),
  clearFilters: document.querySelector("#clearFilters"),
  toast: document.querySelector("#toast"),
  apiStatus: document.querySelector("#apiStatus"),
  indexStatus: document.querySelector("#indexStatus"),
  themeToggle: document.querySelector("#themeToggle"),
  themeLabel: document.querySelector("[data-theme-label]"),
  createDialog: document.querySelector("#createDialog"),
  openCreate: document.querySelector("#openCreate"),
  closeCreate: document.querySelector("#closeCreate"),
  cancelCreate: document.querySelector("#cancelCreate"),
  createForm: document.querySelector("#createForm"),
  formError: document.querySelector("#formError"),
  submitCreate: document.querySelector("#submitCreate"),
};

const currency = new Intl.NumberFormat("en-US", {
  style: "currency",
  currency: "USD",
});

function setTheme(theme) {
  document.documentElement.dataset.theme = theme;
  localStorage.setItem("catalog-theme", theme);
  els.themeLabel.textContent = theme === "dark" ? "Light" : "Dark";
}

function initTheme() {
  const saved = localStorage.getItem("catalog-theme");
  if (saved) {
    setTheme(saved);
    return;
  }
  const prefersDark = window.matchMedia("(prefers-color-scheme: dark)").matches;
  setTheme(prefersDark ? "dark" : "light");
}

function showToast(message) {
  els.toast.textContent = message;
  els.toast.hidden = false;
  window.clearTimeout(showToast.timer);
  showToast.timer = window.setTimeout(() => {
    els.toast.hidden = true;
  }, 3600);
}

function setLoading() {
  els.stateRegion.innerHTML = `
    <div class="skeleton-grid" aria-label="Loading products">
      ${Array.from({ length: 6 }, () => '<div class="skeleton-card"></div>').join("")}
    </div>
  `;
  els.products.innerHTML = "";
}

function setError(title, detail) {
  els.stateRegion.innerHTML = `
    <div class="error-state">
      <h3>${escapeHtml(title)}</h3>
      <p>${escapeHtml(detail)}</p>
    </div>
  `;
  els.products.innerHTML = "";
}

function setEmpty() {
  els.stateRegion.innerHTML = `
    <div class="empty-state">
      <h3>No products found</h3>
      <p>Adjust filters, clear brand/category constraints, or create a product and reindex.</p>
    </div>
  `;
  els.products.innerHTML = "";
}

function clearState() {
  els.stateRegion.innerHTML = "";
}

function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}

function buildSearchParams() {
  const formData = new FormData(els.form);
  const params = new URLSearchParams();

  for (const [key, rawValue] of formData.entries()) {
    const value = String(rawValue).trim();
    if (!value || key === "tags") {
      continue;
    }
    params.set(key, value);
  }

  const tags = String(formData.get("tags") ?? "")
    .split(",")
    .map((tag) => tag.trim())
    .filter(Boolean);

  tags.forEach((tag) => params.append("tags", tag));
  params.set("page", String(state.page));

  if (document.querySelector("#inStock").checked) {
    params.set("inStock", "true");
  }
  if (document.querySelector("#discounted").checked) {
    params.set("discounted", "true");
  }

  state.lastRequest = params;
  return params;
}

async function searchProducts() {
  if (state.controller) {
    state.controller.abort();
  }
  state.controller = new AbortController();
  setLoading();

  try {
    const params = buildSearchParams();
    const response = await fetch(`${apiBase}/products/search?${params.toString()}`, {
      signal: state.controller.signal,
      headers: { Accept: "application/json" },
    });

    if (!response.ok) {
      const body = await safeJson(response);
      throw new Error(body.message || `Search failed with status ${response.status}`);
    }

    const data = await response.json();
    renderSearch(data);
    els.indexStatus.textContent = "Synced";
  } catch (error) {
    if (error.name === "AbortError") {
      return;
    }
    els.indexStatus.textContent = "Unavailable";
    setError("Search unavailable", error.message || "Check Elasticsearch and the app logs, then retry.");
  }
}

function renderSearch(data) {
  const products = data.products || [];
  state.totalPages = data.totalPages || 0;
  els.totalCount.textContent = String(data.totalElements || 0);
  els.pageLabel.textContent = `Page ${state.page + 1} of ${Math.max(state.totalPages, 1)}`;
  els.prevPage.disabled = state.page <= 0;
  els.nextPage.disabled = state.page + 1 >= state.totalPages;
  renderFacets(data.facets || {});

  if (!products.length) {
    setEmpty();
    return;
  }

  clearState();
  els.products.innerHTML = products.map(productTemplate).join("");
}

function productTemplate(product) {
  const image = product.imageUrls && product.imageUrls.length
    ? product.imageUrls[0]
    : `https://picsum.photos/seed/${encodeURIComponent(product.sku || product.id || "catalog")}/640/480`;
  const tags = (product.tags || []).slice(0, 4);
  const stockLabel = product.inStock ? `${product.stock ?? 0} in stock` : "Out of stock";
  const statusClass = product.inStock ? "" : " neutral";

  return `
    <article class="product-card">
      <div class="product-media">
        <img src="${escapeHtml(image)}" alt="${escapeHtml(product.name || "Product image")}" loading="lazy" width="640" height="480">
      </div>
      <div class="product-body">
        <div class="product-topline">
          <span class="badge${statusClass}">${escapeHtml(stockLabel)}</span>
          <span class="price">${currency.format(Number(product.price || 0))}</span>
        </div>
        <div>
          <h3 class="product-title">${escapeHtml(product.name)}</h3>
          <p class="product-description">${escapeHtml(product.description || "No description yet.")}</p>
        </div>
        <div class="product-meta">
          <span>${escapeHtml(product.brand || "No brand")}</span>
          <span>${escapeHtml(product.categoryName || product.categorySlug || "No category")}</span>
        </div>
        <div class="tag-list" aria-label="Product tags">
          ${tags.map((tag) => `<span class="tag-chip">${escapeHtml(tag)}</span>`).join("")}
        </div>
      </div>
    </article>
  `;
}

function renderFacets(facets) {
  const entries = Object.entries(facets);
  if (!entries.length) {
    els.facets.innerHTML = '<p class="muted">No facet data for this query.</p>';
    return;
  }

  els.facets.innerHTML = entries.map(([group, values]) => `
    <div class="facet-group">
      <h4>${escapeHtml(group)}</h4>
      ${Object.entries(values).slice(0, 6).map(([label, count]) => `
        <button class="facet-button" type="button" data-facet-group="${escapeHtml(group)}" data-facet-value="${escapeHtml(label)}">
          <span>${escapeHtml(label)}</span>
          <span>${count}</span>
        </button>
      `).join("")}
    </div>
  `).join("");
}

async function checkHealth() {
  try {
    const response = await fetch(`${apiBase}/actuator/health`, { headers: { Accept: "application/json" } });
    if (!response.ok) {
      throw new Error("Health endpoint is not ready");
    }
    const data = await response.json();
    els.apiStatus.textContent = data.status || "UP";
  } catch {
    els.apiStatus.textContent = "Offline";
  }
}

async function reindex() {
  els.reindexButton.disabled = true;
  els.indexStatus.textContent = "Reindexing";
  try {
    const response = await fetch(`${apiBase}/products/admin/reindex`, { method: "POST" });
    if (!response.ok) {
      throw new Error(`Reindex failed with status ${response.status}`);
    }
    showToast("Reindex started. Refresh search in a few seconds.");
  } catch (error) {
    showToast(error.message || "Reindex failed.");
  } finally {
    els.reindexButton.disabled = false;
  }
}

async function createProduct(event) {
  event.preventDefault();
  els.formError.hidden = true;
  els.submitCreate.disabled = true;
  els.submitCreate.textContent = "Creating";

  const formData = new FormData(els.createForm);
  const payload = Object.fromEntries(formData.entries());
  payload.price = Number(payload.price);
  payload.stock = Number(payload.stock);
  payload.categoryId = Number(payload.categoryId);
  payload.tags = String(payload.tags || "")
    .split(",")
    .map((tag) => tag.trim())
    .filter(Boolean);

  if (payload.originalPrice) {
    payload.originalPrice = Number(payload.originalPrice);
  } else {
    delete payload.originalPrice;
  }

  try {
    const response = await fetch(`${apiBase}/products`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
      },
      body: JSON.stringify(payload),
    });

    if (!response.ok) {
      const body = await safeJson(response);
      throw new Error(body.message || `Create failed with status ${response.status}`);
    }

    els.createDialog.close();
    els.createForm.reset();
    document.querySelector("#createCategory").value = "1";
    document.querySelector("#createStock").value = "0";
    showToast("Product created. Outbox sync will update search shortly.");
    await searchProducts();
  } catch (error) {
    els.formError.textContent = error.message || "Could not create product.";
    els.formError.hidden = false;
  } finally {
    els.submitCreate.disabled = false;
    els.submitCreate.textContent = "Create";
  }
}

async function safeJson(response) {
  try {
    return await response.json();
  } catch {
    return {};
  }
}

function applyFacet(button) {
  const group = button.dataset.facetGroup;
  const value = button.dataset.facetValue;

  if (group === "brands") {
    document.querySelector("#brand").value = value;
  }
  if (group === "categories") {
    document.querySelector("#categorySlug").value = "";
  }
  if (group === "tags") {
    document.querySelector("#tags").value = value;
  }

  state.page = 0;
  searchProducts();
}

function bindEvents() {
  els.form.addEventListener("submit", (event) => {
    event.preventDefault();
    state.page = 0;
    searchProducts();
  });

  els.refreshSearch.addEventListener("click", () => searchProducts());
  els.reindexButton.addEventListener("click", reindex);

  els.clearFilters.addEventListener("click", () => {
    els.form.reset();
    state.page = 0;
    searchProducts();
  });

  els.prevPage.addEventListener("click", () => {
    if (state.page > 0) {
      state.page -= 1;
      searchProducts();
    }
  });

  els.nextPage.addEventListener("click", () => {
    if (state.page + 1 < state.totalPages) {
      state.page += 1;
      searchProducts();
    }
  });

  els.facets.addEventListener("click", (event) => {
    const button = event.target.closest(".facet-button");
    if (button) {
      applyFacet(button);
    }
  });

  els.themeToggle.addEventListener("click", () => {
    const current = document.documentElement.dataset.theme;
    setTheme(current === "dark" ? "light" : "dark");
  });

  els.openCreate.addEventListener("click", () => {
    els.formError.hidden = true;
    els.createDialog.showModal();
    document.querySelector("#createSku").focus();
  });

  els.closeCreate.addEventListener("click", () => els.createDialog.close());
  els.cancelCreate.addEventListener("click", () => els.createDialog.close());
  els.createForm.addEventListener("submit", createProduct);
}

initTheme();
bindEvents();
checkHealth();
searchProducts();
