(() => {
    const GSTIN_REGEX = /^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$/;

    const VIEW_TITLES = {
        dashboard: "Overview",
        pos: "Register",
        products: "Catalog",
        sales: "Orders & Returns",
        shifts: "Shifts & Drawers",
        reports: "Reports"
    };

    const CATEGORIES = {
        ALL: { key: "ALL", label: "All", cls: "cat-def", svg: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/></svg>` },
        GRC: { key: "GRC", label: "Grocery", cls: "cat-grc", svg: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2v20M5 7c3 0 7 2 7 5M19 7c-3 0-7 2-7 5M6 13c2.5 0 6 1.5 6 4M18 13c-2.5 0-6 1.5-6 4"/></svg>` },
        DRY: { key: "DRY", label: "Dairy", cls: "cat-dry", svg: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M8 2h8l1 5v13a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2V7l1-5Z"/><path d="M7 11h10"/></svg>` },
        BEV: { key: "BEV", label: "Drinks", cls: "cat-bev", svg: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 8h1a4 4 0 1 1 0 8h-1"/><path d="M3 8h14v9a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4Z"/><line x1="6" y1="2" x2="6" y2="4"/><line x1="10" y1="2" x2="10" y2="4"/><line x1="14" y1="2" x2="14" y2="4"/></svg>` },
        BKR: { key: "BKR", label: "Bakery", cls: "cat-bkr", svg: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 11a4 4 0 0 1 4-4h8a4 4 0 0 1 4 4v5a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-5Z"/><path d="M8 11v3M12 10v4M16 11v3"/></svg>` },
        PKD: { key: "PKD", label: "Pantry", cls: "cat-pkd", svg: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M7 6h10l1 14H6L7 6Z"/><path d="M9 6V3h6v3"/><path d="M9 12h6"/></svg>` },
        SNK: { key: "SNK", label: "Snacks", cls: "cat-snk", svg: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="9"/><circle cx="9" cy="10" r="1" fill="currentColor"/><circle cx="15" cy="11" r="1" fill="currentColor"/><circle cx="11" cy="15" r="1" fill="currentColor"/></svg>` },
        PER: { key: "PER", label: "Care", cls: "cat-per", svg: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 22c4-4 6-7.5 6-11a6 6 0 1 0-12 0c0 3.5 2 7 6 11Z"/><circle cx="12" cy="11" r="2"/></svg>` },
        HSH: { key: "HSH", label: "Home", cls: "cat-hsh", svg: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="m3 9 9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2Z"/><polyline points="9 22 9 12 15 12 15 22"/></svg>` }
    };

    const state = {
        user: null,
        currentShift: null,
        storeConfig: {
            storeName: "Supermarket POS",
            storeAddress: "Counter #1, Local Retail Store",
            storeGstin: ""
        },
        activeView: "dashboard",
        salesSubtab: "invoices",
        posCategory: "ALL",
        products: [],
        sales: [],
        returns: [],
        counters: [],
        shifts: [],
        users: [],
        cart: [],
        pendingSaleKey: null,
        isSubmittingSale: false,
        activeReturnSale: null,
        pendingReturnKey: null
    };

    const $ = (id) => document.getElementById(id);

    function escapeHtml(value) {
        return String(value ?? "")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    function getCategory(product) {
        const prefix = String(product?.sku || "").split("-")[0].toUpperCase();
        if (CATEGORIES[prefix]) return CATEGORIES[prefix];
        const name = String(product?.name || "").toLowerCase();
        if (/(milk|butter|egg|paneer|curd|cheese)/.test(name)) return CATEGORIES.DRY;
        if (/(tea|coffee|juice|cola|water)/.test(name)) return CATEGORIES.BEV;
        if (/(bread|cake|bun|biscuit)/.test(name)) return CATEGORIES.BKR;
        if (/(chips|snack|namkeen)/.test(name)) return CATEGORIES.SNK;
        if (/(soap|paste|shampoo)/.test(name)) return CATEGORIES.PER;
        if (/(dish|clean|detergent)/.test(name)) return CATEGORIES.HSH;
        return CATEGORIES.GRC;
    }

    function toPaise(amount) {
        const num = Number(amount);
        if (!Number.isFinite(num)) return 0;
        return Math.round(num * 100);
    }

    function fromPaise(paise) {
        return (paise / 100).toFixed(2);
    }

    function formatMoney(amount) {
        return `\u20B9${Number(amount || 0).toFixed(2)}`;
    }

    function formatGstLabel(gstRate) {
        const val = Number(gstRate || 0);
        return Number.isInteger(val) ? `${val}%` : `${val.toFixed(2)}%`;
    }

    function formatDateTime(isoString) {
        if (!isoString) return "-";
        const dt = new Date(isoString);
        if (Number.isNaN(dt.getTime())) return isoString;
        return dt.toLocaleString("en-IN", {
            month: "short",
            day: "2-digit",
            hour: "2-digit",
            minute: "2-digit"
        });
    }

    function toIsoDate(date) {
        const y = date.getFullYear();
        const m = String(date.getMonth() + 1).padStart(2, "0");
        const d = String(date.getDate()).padStart(2, "0");
        return `${y}-${m}-${d}`;
    }

    function generateUuid() {
        if (window.crypto && typeof window.crypto.randomUUID === "function") {
            return window.crypto.randomUUID();
        }
        const bytes = new Uint8Array(16);
        window.crypto.getRandomValues(bytes);
        bytes[6] = (bytes[6] & 0x0f) | 0x40;
        bytes[8] = (bytes[8] & 0x3f) | 0x80;
        const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, "0"));
        return `${hex.slice(0, 4).join("")}-${hex.slice(4, 6).join("")}-${hex.slice(6, 8).join("")}-${hex.slice(8, 10).join("")}-${hex.slice(10, 16).join("")}`;
    }

    function isAdmin() {
        return state.user && state.user.role === "ADMIN";
    }

    function showToast(message, type = "info") {
        const container = $("toast-container");
        const toast = document.createElement("div");
        toast.className = `toast toast-${type}`;
        toast.textContent = message;
        container.appendChild(toast);
        setTimeout(() => toast.remove(), 3000);
    }

    function setFormError(elementId, message) {
        const el = $(elementId);
        if (!message) {
            el.textContent = "";
            el.classList.add("hidden");
        } else {
            el.textContent = message;
            el.classList.remove("hidden");
        }
    }

    function openModal(id) {
        $(id).classList.remove("hidden");
    }

    function closeModal(id) {
        $(id).classList.add("hidden");
    }

    function updateClock() {
        const now = new Date();
        $("live-clock").textContent = now.toLocaleTimeString("en-IN", {
            hour: "2-digit",
            minute: "2-digit",
            second: "2-digit"
        });
    }

    // Auth & Shell Lifecycle
    async function bootstrapApp() {
        try {
            const [cfg, auth] = await Promise.all([Api.getConfig(), Api.getAuthMe()]);
            state.storeConfig = cfg;
            $("login-store-name").textContent = cfg.storeName || "Supermarket POS";
            $("header-store-name").textContent = cfg.storeName || "Supermarket";
            $("header-store-gstin").textContent = `GSTIN ${cfg.storeGstin || "-"}`;

            if (auth.authenticated && auth.user) {
                await onAuthenticated(auth.user);
            } else {
                showLoginScreen();
            }
        } catch (err) {
            showLoginScreen();
            showToast(err.message, "error");
        }
    }

    function showLoginScreen() {
        state.user = null;
        state.currentShift = null;
        $("app-shell").classList.add("hidden");
        $("login-screen").classList.remove("hidden");
        $("login-password").value = "";
        setFormError("login-error", "");
        $("login-username").focus();
    }

    async function onAuthenticated(user) {
        state.user = user;
        $("login-screen").classList.add("hidden");
        $("app-shell").classList.remove("hidden");

        $("current-user-name").textContent = user.fullName;
        $("current-user-role").textContent = user.role;
        $("current-user-avatar").textContent = (user.fullName || user.username || "U").charAt(0).toUpperCase();

        document.querySelectorAll(".admin-only").forEach((el) => {
            el.classList.toggle("hidden", !isAdmin());
        });

        await refreshCurrentShift();
        await switchView("dashboard");
    }

    async function handleLoginSubmit(event) {
        event.preventDefault();
        setFormError("login-error", "");

        const username = $("login-username").value.trim();
        const password = $("login-password").value;
        if (!username || !password) {
            setFormError("login-error", "Username and password required.");
            return;
        }

        const btn = $("btn-login");
        btn.disabled = true;
        btn.textContent = "Signing in...";
        try {
            const res = await Api.login(username, password);
            if (res.authenticated && res.user) {
                await onAuthenticated(res.user);
            }
        } catch (err) {
            setFormError("login-error", err.message);
        } finally {
            btn.disabled = false;
            btn.textContent = "Open Terminal";
        }
    }

    async function handleLogout() {
        try {
            await Api.logout();
        } catch {
            // ignore
        }
        clearCart();
        showLoginScreen();
    }

    async function refreshCurrentShift() {
        try {
            const shift = await Api.getCurrentShift();
            state.currentShift = shift && shift.id ? shift : null;
        } catch {
            state.currentShift = null;
        }

        const pill = $("shift-status-pill");
        if (state.currentShift) {
            pill.textContent = `${state.currentShift.counterCode} \u00B7 Open`;
            pill.classList.remove("shift-closed");
            pill.classList.add("shift-open");
        } else {
            pill.textContent = "No Shift";
            pill.classList.remove("shift-open");
            pill.classList.add("shift-closed");
        }
    }

    // Navigation
    async function switchView(viewName) {
        if (viewName === "reports" && !isAdmin()) {
            showToast("Reports require Admin role.", "error");
            return;
        }
        state.activeView = viewName;
        $("topbar-view-title").textContent = VIEW_TITLES[viewName] || "POS";

        document.querySelectorAll(".side-nav .nav-tab").forEach((tab) => {
            tab.classList.toggle("active", tab.dataset.view === viewName);
        });
        document.querySelectorAll(".view").forEach((view) => {
            view.classList.toggle("active", view.id === `view-${viewName}`);
        });

        if (viewName === "dashboard") {
            await loadDashboard();
        } else if (viewName === "pos") {
            await refreshCurrentShift();
            await loadPosCatalog();
            $("pos-search-input").focus();
        } else if (viewName === "products") {
            await loadProductsTable();
        } else if (viewName === "sales") {
            await loadSalesAndReturnsView();
        } else if (viewName === "shifts") {
            await loadShiftsView();
        } else if (viewName === "reports") {
            initReportDatesIfEmpty();
            await loadReportsView();
        }
    }

    // Dashboard
    async function loadDashboard() {
        try {
            const [summary, products, sales] = await Promise.all([
                Api.getDashboard(),
                Api.listProducts(),
                Api.listSales()
            ]);

            state.products = products;
            state.sales = sales;

            $("kpi-today-net-sales").textContent = formatMoney(summary.todayNetSales);
            $("kpi-today-gross-sub").textContent = `Gross ${formatMoney(summary.todaySales)} \u00B7 GST ${formatMoney(summary.todayTax)}`;
            $("kpi-today-invoices").textContent = String(summary.todayInvoiceCount);
            $("kpi-today-returns").textContent = `${summary.todayReturnCount} returns (${formatMoney(summary.todayReturns)})`;
            $("kpi-total-products").textContent = String(summary.totalProducts);
            $("kpi-active-products").textContent = `${summary.activeProducts} active`;
            $("kpi-out-of-stock").textContent = String(summary.outOfStockProducts);
            $("kpi-low-stock").textContent = `${summary.lowStockProducts} low (\u22645)`;

            const alertProducts = products
                .filter((p) => p.availableStock <= 5)
                .sort((a, b) => a.availableStock - b.availableStock)
                .slice(0, 6);

            const alertsBody = $("dashboard-alerts-body");
            if (alertProducts.length === 0) {
                alertsBody.innerHTML = `<tr><td colspan="3" class="empty-cell">All stocked</td></tr>`;
            } else {
                alertsBody.innerHTML = alertProducts.map((p) => {
                    const cat = getCategory(p);
                    return `
                        <tr>
                            <td>
                                <div class="item-cell">
                                    <div class="cat-badge-icon ${cat.cls}">${cat.svg}</div>
                                    <div>
                                        <strong>${escapeHtml(p.name)}</strong>
                                        <div class="item-cell-sub">${escapeHtml(p.sku)}</div>
                                    </div>
                                </div>
                            </td>
                            <td class="num">
                                <span class="badge ${p.availableStock === 0 ? "badge-danger" : "badge-warning"}">
                                    ${p.availableStock} ${escapeHtml(p.unit)}
                                </span>
                            </td>
                            <td class="right">
                                ${isAdmin()
                                    ? `<button type="button" class="btn btn-secondary btn-xs" data-add-stock="${p.id}">+ Stock</button>`
                                    : `<span class="muted">Admin</span>`}
                            </td>
                        </tr>
                    `;
                }).join("");
            }

            const recentSales = sales.slice(0, 6);
            const recentBody = $("dashboard-recent-sales-body");
            if (recentSales.length === 0) {
                recentBody.innerHTML = `<tr><td colspan="4" class="empty-cell">No bills today</td></tr>`;
            } else {
                recentBody.innerHTML = recentSales.map((s) => `
                    <tr>
                        <td><strong>${escapeHtml(s.invoiceNumber)}</strong></td>
                        <td>${escapeHtml(formatDateTime(s.createdAt))}</td>
                        <td class="num"><strong>${formatMoney(s.totalPayable)}</strong></td>
                        <td class="right">
                            <div class="actions-cell">
                                <button type="button" class="btn btn-secondary btn-xs" data-view-sale="${s.id}">Print</button>
                                <button type="button" class="btn btn-secondary btn-xs" data-open-return="${s.id}">Return</button>
                            </div>
                        </td>
                    </tr>
                `).join("");
            }
        } catch (err) {
            if (err.status === 401) showLoginScreen();
            else showToast(err.message, "error");
        }
    }

    // POS Register
    async function loadPosCatalog() {
        try {
            state.products = await Api.listProducts("", false);
            syncCartStockLimits();
            renderCategoryPills();
            renderPosCatalog();
            renderCart();
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    function syncCartStockLimits() {
        const byId = new Map(state.products.map((p) => [p.id, p]));
        state.cart.forEach((item) => {
            const latest = byId.get(item.productId);
            if (latest) {
                item.availableStock = latest.availableStock;
                item.unitPrice = Number(latest.sellingPrice);
                item.gstRate = Number(latest.gstRate || 0);
                item.hsnCode = latest.hsnCode || "";
                item.name = latest.name;
            }
        });
    }

    function renderCategoryPills() {
        const activeProducts = state.products.filter((p) => p.isActive);
        const counts = new Map();
        activeProducts.forEach((p) => {
            const key = getCategory(p).key;
            counts.set(key, (counts.get(key) || 0) + 1);
        });

        const pills = [CATEGORIES.ALL];
        Object.values(CATEGORIES).forEach((cat) => {
            if (cat.key !== "ALL" && counts.has(cat.key)) {
                pills.push(cat);
            }
        });

        $("pos-category-pills").innerHTML = pills.map((cat) => {
            const isActive = state.posCategory === cat.key;
            const count = cat.key === "ALL" ? activeProducts.length : counts.get(cat.key);
            return `
                <button type="button" class="cat-pill ${isActive ? "active" : ""}" data-pos-cat="${cat.key}">
                    ${cat.svg}
                    <span>${cat.label} (${count})</span>
                </button>
            `;
        }).join("");
    }

    function getFilteredPosProducts() {
        const q = $("pos-search-input").value.trim().toLowerCase();
        return state.products.filter((p) => {
            if (!p.isActive) return false;
            if (state.posCategory !== "ALL" && getCategory(p).key !== state.posCategory) return false;
            if (!q) return true;
            return (
                p.name.toLowerCase().includes(q) ||
                p.sku.toLowerCase().includes(q) ||
                p.barcode.toLowerCase().includes(q)
            );
        });
    }

    function renderPosCatalog() {
        const container = $("pos-product-grid");
        const list = getFilteredPosProducts();

        if (list.length === 0) {
            container.innerHTML = `<div class="empty-cell" style="grid-column: 1 / -1;">No matching items</div>`;
            return;
        }

        container.innerHTML = list.map((p) => {
            const outOfStock = p.availableStock <= 0;
            const lowStock = p.availableStock > 0 && p.availableStock <= 5;
            const stockBadgeClass = outOfStock ? "badge-danger" : (lowStock ? "badge-warning" : "badge-success");
            const stockText = outOfStock ? "Out" : `${p.availableStock}`;
            const cat = getCategory(p);

            return `
                <button type="button" class="product-tile" data-add-to-cart="${p.id}" ${outOfStock ? "disabled" : ""}>
                    <div class="tile-top">
                        <div class="cat-badge-icon ${cat.cls}">${cat.svg}</div>
                        <span class="badge ${stockBadgeClass}">${stockText}</span>
                    </div>
                    <div>
                        <div class="tile-title">${escapeHtml(p.name)}</div>
                        <div class="tile-sub">${escapeHtml(p.unit)} &middot; GST ${formatGstLabel(p.gstRate)}</div>
                    </div>
                    <div class="tile-price">${formatMoney(p.sellingPrice)}</div>
                </button>
            `;
        }).join("");
    }

    function invalidatePendingSaleKey() {
        state.pendingSaleKey = null;
    }

    function addToCart(productId) {
        const product = state.products.find((p) => p.id === productId);
        if (!product) return;
        if (!product.isActive || product.availableStock <= 0) {
            showToast(`${product.name} unavailable.`, "error");
            return;
        }

        const existing = state.cart.find((item) => item.productId === productId);
        if (existing) {
            if (existing.quantity + 1 > product.availableStock) {
                showToast(`Max ${product.availableStock} ${product.unit} available.`, "error");
                return;
            }
            existing.quantity += 1;
        } else {
            state.cart.push({
                productId: product.id,
                name: product.name,
                sku: product.sku,
                unit: product.unit,
                hsnCode: product.hsnCode || "",
                gstRate: Number(product.gstRate || 0),
                unitPrice: Number(product.sellingPrice),
                availableStock: product.availableStock,
                quantity: 1
            });
        }

        invalidatePendingSaleKey();
        setFormError("pos-validation-error", "");
        renderCart();
    }

    function updateCartQty(productId, nextQty) {
        const item = state.cart.find((c) => c.productId === productId);
        if (!item) return;

        if (!Number.isInteger(nextQty) || nextQty <= 0) {
            removeFromCart(productId);
            return;
        }
        if (nextQty > item.availableStock) {
            showToast(`Max ${item.availableStock} available.`, "error");
            item.quantity = item.availableStock;
        } else {
            item.quantity = nextQty;
        }

        invalidatePendingSaleKey();
        setFormError("pos-validation-error", "");
        renderCart();
    }

    function removeFromCart(productId) {
        state.cart = state.cart.filter((item) => item.productId !== productId);
        invalidatePendingSaleKey();
        setFormError("pos-validation-error", "");
        renderCart();
    }

    function clearCart() {
        state.cart = [];
        $("pos-discount").value = "0.00";
        $("pos-cash-received").value = "";
        $("pos-customer-name").value = "";
        $("pos-customer-gstin").value = "";
        $("pos-customer-panel").classList.add("hidden");
        invalidatePendingSaleKey();
        setFormError("pos-validation-error", "");
        renderCart();
    }

    function allocateLineDiscountsPaise(lineTotals, subtotalPaise, discountPaise) {
        const n = lineTotals.length;
        const discounts = new Array(n).fill(0);
        if (n === 0 || discountPaise <= 0 || subtotalPaise <= 0) return discounts;
        if (discountPaise >= subtotalPaise) return [...lineTotals];

        let largestIdx = 0;
        for (let i = 1; i < n; i++) {
            if (lineTotals[i] > lineTotals[largestIdx]) largestIdx = i;
        }

        let remaining = discountPaise;
        for (let i = 0; i < n; i++) {
            if (i === largestIdx) continue;
            let share = Math.round((discountPaise * lineTotals[i]) / subtotalPaise);
            share = Math.min(share, lineTotals[i], remaining);
            discounts[i] = share;
            remaining -= share;
        }
        discounts[largestIdx] = remaining;
        return discounts;
    }

    function computeBillSummary() {
        const lineTotals = state.cart.map((item) => toPaise(item.unitPrice) * item.quantity);
        const subtotalPaise = lineTotals.reduce((sum, val) => sum + val, 0);

        const rawDiscount = $("pos-discount").value;
        const discountPaise = rawDiscount === "" ? 0 : toPaise(rawDiscount);
        const effectiveDiscountPaise = Math.min(Math.max(0, discountPaise), subtotalPaise);
        const totalPayablePaise = Math.max(0, subtotalPaise - Math.max(0, discountPaise));

        const lineDiscounts = allocateLineDiscountsPaise(lineTotals, subtotalPaise, effectiveDiscountPaise);
        let taxablePaise = 0;
        let gstTotalPaise = 0;

        state.cart.forEach((item, idx) => {
            const netPaise = Math.max(0, lineTotals[idx] - lineDiscounts[idx]);
            const rate = Number(item.gstRate || 0);
            if (rate <= 0 || netPaise <= 0) {
                taxablePaise += netPaise;
            } else {
                const lineTaxable = Math.round((netPaise * 100) / (100 + rate));
                taxablePaise += lineTaxable;
                gstTotalPaise += (netPaise - lineTaxable);
            }
        });

        const rawCash = $("pos-cash-received").value;
        const cashPaise = rawCash === "" ? 0 : toPaise(rawCash);
        const changePaise = cashPaise - totalPayablePaise;

        return {
            subtotalPaise,
            discountPaise,
            taxablePaise,
            gstTotalPaise,
            totalPayablePaise,
            cashPaise,
            changePaise,
            hasCashInput: rawCash !== ""
        };
    }

    function renderBillTotals() {
        const summary = computeBillSummary();
        $("pos-subtotal").textContent = formatMoney(fromPaise(summary.subtotalPaise));
        $("pos-taxable").textContent = formatMoney(fromPaise(summary.taxablePaise));
        $("pos-gst-total").textContent = formatMoney(fromPaise(summary.gstTotalPaise));
        $("pos-total-payable").textContent = formatMoney(fromPaise(summary.totalPayablePaise));

        const payBtn = $("btn-complete-sale");
        if (!state.isSubmittingSale) {
            payBtn.textContent = summary.totalPayablePaise > 0
                ? `Pay & Print (${formatMoney(fromPaise(summary.totalPayablePaise))})`
                : "Pay & Print";
        }

        const changeRow = $("pos-change-row");
        const changeEl = $("pos-change-amount");

        if (state.cart.length === 0 || !summary.hasCashInput) {
            changeRow.classList.remove("shortfall");
            changeEl.textContent = formatMoney(0);
        } else if (summary.changePaise < 0) {
            changeRow.classList.add("shortfall");
            changeEl.textContent = `-${formatMoney(fromPaise(Math.abs(summary.changePaise)))}`;
        } else {
            changeRow.classList.remove("shortfall");
            changeEl.textContent = formatMoney(fromPaise(summary.changePaise));
        }
    }

    function renderCart() {
        const listEl = $("pos-cart-list");
        const totalUnits = state.cart.reduce((sum, item) => sum + item.quantity, 0);
        $("cart-item-summary").textContent = `${state.cart.length} items \u00B7 ${totalUnits} units`;

        if (state.cart.length === 0) {
            listEl.innerHTML = `
                <div class="ticket-empty">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M6 2 3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4Z"/><path d="M3 6h18M16 10a4 4 0 0 1-8 0"/></svg>
                    <span>Tap items or scan barcode</span>
                </div>
            `;
            renderBillTotals();
            return;
        }

        listEl.innerHTML = state.cart.map((item) => {
            const linePaise = toPaise(item.unitPrice) * item.quantity;
            const cat = getCategory(item);
            return `
                <div class="ticket-row">
                    <div class="ticket-row-top">
                        <div class="cat-badge-icon ${cat.cls}" style="width:30px;height:30px;">${cat.svg}</div>
                        <div class="ticket-row-info">
                            <div class="ticket-row-name">${escapeHtml(item.name)}</div>
                            <div class="ticket-row-meta">${formatMoney(item.unitPrice)} &middot; GST ${formatGstLabel(item.gstRate)}</div>
                        </div>
                        <button type="button" class="btn-icon" data-remove-cart="${item.productId}" title="Remove" aria-label="Remove ${escapeHtml(item.name)}">&times;</button>
                    </div>
                    <div class="ticket-row-bottom">
                        <div class="qty-control">
                            <button type="button" class="qty-btn" data-qty-dec="${item.productId}" aria-label="Decrease quantity">-</button>
                            <input type="number" class="qty-input" data-qty-input="${item.productId}" min="1" max="${item.availableStock}" value="${item.quantity}" aria-label="Quantity">
                            <button type="button" class="qty-btn" data-qty-inc="${item.productId}" aria-label="Increase quantity">+</button>
                        </div>
                        <div class="ticket-row-amt">${formatMoney(fromPaise(linePaise))}</div>
                    </div>
                </div>
            `;
        }).join("");

        renderBillTotals();
    }

    async function handleCheckoutSubmit(event) {
        event.preventDefault();
        if (state.isSubmittingSale) return;

        setFormError("pos-validation-error", "");

        if (state.cart.length === 0) {
            setFormError("pos-validation-error", "Cart is empty.");
            return;
        }

        for (const item of state.cart) {
            if (!Number.isInteger(item.quantity) || item.quantity <= 0 || item.quantity > item.availableStock) {
                setFormError("pos-validation-error", `Invalid quantity for ${item.name}.`);
                return;
            }
        }

        const customerName = $("pos-customer-name").value.trim();
        const customerGstin = $("pos-customer-gstin").value.trim().toUpperCase();
        if (customerGstin && !GSTIN_REGEX.test(customerGstin)) {
            $("pos-customer-panel").classList.remove("hidden");
            setFormError("pos-validation-error", "Invalid 15-character GSTIN.");
            $("pos-customer-gstin").focus();
            return;
        }

        const summary = computeBillSummary();
        if (summary.discountPaise < 0 || summary.discountPaise > summary.subtotalPaise) {
            setFormError("pos-validation-error", "Invalid discount amount.");
            return;
        }

        const rawCash = $("pos-cash-received").value.trim();
        if (rawCash === "" || !Number.isFinite(Number(rawCash)) || summary.cashPaise < summary.totalPayablePaise) {
            setFormError("pos-validation-error", `Cash must be at least ${formatMoney(fromPaise(summary.totalPayablePaise))}.`);
            $("pos-cash-received").focus();
            return;
        }

        if (!state.pendingSaleKey) {
            state.pendingSaleKey = generateUuid();
        }

        const payload = {
            idempotencyKey: state.pendingSaleKey,
            items: state.cart.map((item) => ({ productId: item.productId, quantity: item.quantity })),
            discount: Number(fromPaise(summary.discountPaise)),
            cashReceived: Number(fromPaise(summary.cashPaise)),
            customerName: customerName || null,
            customerGstin: customerGstin || null
        };

        const submitBtn = $("btn-complete-sale");
        state.isSubmittingSale = true;
        submitBtn.disabled = true;
        submitBtn.textContent = "Processing...";

        try {
            const sale = await Api.createSale(payload);
            showToast(`Bill ${sale.invoiceNumber} saved`, "success");
            clearCart();
            await loadPosCatalog();
            openInvoiceModal(sale);
        } catch (err) {
            if (err.status && err.status >= 400 && err.status < 500) {
                state.pendingSaleKey = null;
            }
            setFormError("pos-validation-error", err.message);
        } finally {
            state.isSubmittingSale = false;
            submitBtn.disabled = false;
            renderBillTotals();
        }
    }

    // Catalog / Products
    async function loadProductsTable() {
        try {
            const q = $("products-search-input").value.trim();
            const filter = $("products-filter-select").value;
            const products = await Api.listProducts(q, filter === "active");
            state.products = products;

            let filtered = products;
            if (filter === "out") filtered = products.filter((p) => p.availableStock <= 0);
            else if (filter === "low") filtered = products.filter((p) => p.availableStock > 0 && p.availableStock <= 5);

            const tbody = $("products-table-body");
            const showActions = isAdmin();
            if (filtered.length === 0) {
                tbody.innerHTML = `<tr><td colspan="${showActions ? 8 : 7}" class="empty-cell">No items found</td></tr>`;
                return;
            }

            tbody.innerHTML = filtered.map((p) => {
                const cat = getCategory(p);
                const stockClass = p.availableStock === 0 ? "badge-danger" : (p.availableStock <= 5 ? "badge-warning" : "badge-success");
                const statusClass = p.isActive ? "badge-success" : "badge-muted";

                return `
                    <tr>
                        <td>
                            <div class="item-cell">
                                <div class="cat-badge-icon ${cat.cls}">${cat.svg}</div>
                                <div>
                                    <strong>${escapeHtml(p.name)}</strong>
                                    <div class="item-cell-sub">#${p.id} &middot; ${escapeHtml(p.unit)}</div>
                                </div>
                            </div>
                        </td>
                        <td>
                            <div>${escapeHtml(p.sku)}</div>
                            <div class="item-cell-sub">${escapeHtml(p.barcode)}</div>
                        </td>
                        <td>${escapeHtml(p.hsnCode || "-")}</td>
                        <td class="num">${formatGstLabel(p.gstRate)}</td>
                        <td class="num"><strong>${formatMoney(p.sellingPrice)}</strong></td>
                        <td class="num"><span class="badge ${stockClass}">${p.availableStock}</span></td>
                        <td><span class="badge ${statusClass}">${p.isActive ? "Active" : "Inactive"}</span></td>
                        ${showActions ? `
                            <td class="right">
                                <div class="actions-cell">
                                    <button type="button" class="btn btn-secondary btn-xs" data-edit-product="${p.id}">Edit</button>
                                    <button type="button" class="btn btn-secondary btn-xs" data-add-stock="${p.id}">+ Stock</button>
                                </div>
                            </td>
                        ` : ""}
                    </tr>
                `;
            }).join("");
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    function openAddProductModal() {
        $("product-modal-title").textContent = "Add Item";
        $("prod-id").value = "";
        $("prod-name").value = "";
        $("prod-sku").value = "";
        $("prod-barcode").value = "";
        $("prod-price").value = "";
        $("prod-stock").value = "0";
        $("prod-unit").value = "pack";
        $("prod-hsn").value = "";
        $("prod-gst").value = "0.00";
        $("prod-active").checked = true;
        setFormError("product-form-error", "");
        openModal("product-modal");
        $("prod-name").focus();
    }

    function openEditProductModal(productId) {
        const product = state.products.find((p) => p.id === productId);
        if (!product) return;

        $("product-modal-title").textContent = `Edit #${product.id}`;
        $("prod-id").value = String(product.id);
        $("prod-name").value = product.name;
        $("prod-sku").value = product.sku;
        $("prod-barcode").value = product.barcode;
        $("prod-price").value = Number(product.sellingPrice).toFixed(2);
        $("prod-stock").value = String(product.availableStock);
        $("prod-unit").value = product.unit;
        $("prod-hsn").value = product.hsnCode || "";
        $("prod-gst").value = Number(product.gstRate || 0).toFixed(2);
        $("prod-active").checked = Boolean(product.isActive);
        setFormError("product-form-error", "");
        openModal("product-modal");
        $("prod-name").focus();
    }

    async function handleProductFormSubmit(event) {
        event.preventDefault();
        setFormError("product-form-error", "");

        const id = $("prod-id").value;
        const name = $("prod-name").value.trim();
        const sku = $("prod-sku").value.trim();
        const barcode = $("prod-barcode").value.trim();
        const price = Number($("prod-price").value);
        const stock = Number($("prod-stock").value);
        const unit = $("prod-unit").value.trim();
        const hsnCode = $("prod-hsn").value.trim();
        const gstRate = Number($("prod-gst").value);
        const isActive = $("prod-active").checked;

        if (!name || !sku || !barcode || !unit || !Number.isFinite(price) || price <= 0 || !Number.isInteger(stock) || stock < 0) {
            setFormError("product-form-error", "Please complete all required fields with valid values.");
            return;
        }

        const payload = {
            name,
            sku,
            barcode,
            sellingPrice: Number(price.toFixed(2)),
            availableStock: stock,
            unit,
            hsnCode: hsnCode || null,
            gstRate: Number.isFinite(gstRate) ? Number(gstRate.toFixed(2)) : 0,
            isActive
        };

        const btn = $("btn-save-product");
        btn.disabled = true;
        try {
            if (id) await Api.updateProduct(id, payload);
            else await Api.createProduct(payload);
            showToast(id ? "Item updated" : "Item added", "success");
            closeModal("product-modal");
            await loadProductsTable();
        } catch (err) {
            setFormError("product-form-error", err.message);
        } finally {
            btn.disabled = false;
        }
    }

    function openAddStockModal(productId) {
        const product = state.products.find((p) => p.id === productId);
        if (!product) return;

        $("stock-prod-id").value = String(product.id);
        $("stock-prod-name").textContent = product.name;
        $("stock-current-qty").textContent = `${product.availableStock} ${product.unit}`;
        $("stock-add-qty").value = "10";
        setFormError("stock-form-error", "");
        openModal("stock-modal");
        $("stock-add-qty").focus();
        $("stock-add-qty").select();
    }

    async function handleStockFormSubmit(event) {
        event.preventDefault();
        setFormError("stock-form-error", "");

        const id = $("stock-prod-id").value;
        const qty = Number($("stock-add-qty").value);
        if (!Number.isInteger(qty) || qty <= 0) {
            setFormError("stock-form-error", "Enter a positive quantity.");
            return;
        }

        const btn = $("btn-save-stock");
        btn.disabled = true;
        try {
            const updated = await Api.addStock(id, qty);
            showToast(`${updated.name}: ${updated.availableStock} ${updated.unit}`, "success");
            closeModal("stock-modal");
            if (state.activeView === "dashboard") await loadDashboard();
            else await loadProductsTable();
        } catch (err) {
            setFormError("stock-form-error", err.message);
        } finally {
            btn.disabled = false;
        }
    }

    // Orders / Sales & Returns
    async function switchSalesSubtab(subtab) {
        state.salesSubtab = subtab;
        document.querySelectorAll("[data-sales-subtab]").forEach((btn) => {
            btn.classList.toggle("active", btn.dataset.salesSubtab === subtab);
        });
        $("sales-subview-invoices").classList.toggle("hidden", subtab !== "invoices");
        $("sales-subview-returns").classList.toggle("hidden", subtab !== "returns");
        await loadSalesAndReturnsView();
    }

    async function loadSalesAndReturnsView() {
        if (state.salesSubtab === "invoices") await loadSalesTable();
        else await loadReturnsTable();
    }

    async function loadSalesTable() {
        try {
            const invoice = $("sales-search-input").value.trim();
            const sales = await Api.listSales(invoice);
            state.sales = sales;

            const tbody = $("sales-table-body");
            if (sales.length === 0) {
                tbody.innerHTML = `<tr><td colspan="9" class="empty-cell">No invoices found</td></tr>`;
                return;
            }

            tbody.innerHTML = sales.map((s) => {
                const customerCell = s.customerGstin
                    ? `<span class="badge badge-success">B2B</span> ${escapeHtml(s.customerGstin)}`
                    : (s.customerName ? escapeHtml(s.customerName) : `<span class="badge badge-muted">Walk-in</span>`);
                const counterCashier = [s.counterName, s.cashierName].filter(Boolean).join(" / ") || "-";
                const refundedBadge = Number(s.totalRefunded || 0) > 0
                    ? `<span class="badge badge-warning">${formatMoney(s.totalRefunded)}</span>`
                    : `<span class="muted">&#8377;0.00</span>`;

                return `
                    <tr>
                        <td><strong>${escapeHtml(s.invoiceNumber)}</strong></td>
                        <td>${escapeHtml(formatDateTime(s.createdAt))}</td>
                        <td>${customerCell}</td>
                        <td>${escapeHtml(counterCashier)}</td>
                        <td class="num">${s.itemCount} (${s.totalUnits})</td>
                        <td class="num">${formatMoney(s.totalTax)}</td>
                        <td class="num"><strong>${formatMoney(s.totalPayable)}</strong></td>
                        <td class="num">${refundedBadge}</td>
                        <td class="right">
                            <div class="actions-cell">
                                <button type="button" class="btn btn-secondary btn-xs" data-view-sale="${s.id}">Print</button>
                                <button type="button" class="btn btn-secondary btn-xs" data-open-return="${s.id}">Return</button>
                            </div>
                        </td>
                    </tr>
                `;
            }).join("");
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    async function loadReturnsTable() {
        try {
            const q = $("returns-search-input").value.trim();
            const returns = await Api.listReturns(q);
            state.returns = returns;

            const tbody = $("returns-table-body");
            if (returns.length === 0) {
                tbody.innerHTML = `<tr><td colspan="8" class="empty-cell">No returns found</td></tr>`;
                return;
            }

            tbody.innerHTML = returns.map((r) => `
                <tr>
                    <td><strong>${escapeHtml(r.returnNumber)}</strong></td>
                    <td>${escapeHtml(r.invoiceNumber)}</td>
                    <td>${escapeHtml(formatDateTime(r.createdAt))}</td>
                    <td>${escapeHtml(r.reason || "-")}</td>
                    <td>${escapeHtml(r.cashierName || "-")}</td>
                    <td class="num">${formatMoney(r.totalTaxRefund)}</td>
                    <td class="num"><strong>${formatMoney(r.totalRefund)}</strong></td>
                    <td class="right">
                        <button type="button" class="btn btn-secondary btn-xs" data-view-return="${r.id}">Credit Note</button>
                    </td>
                </tr>
            `).join("");
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    async function openCreateReturnModal(saleId) {
        try {
            const sale = await Api.getSale(saleId);
            state.activeReturnSale = sale;
            state.pendingReturnKey = null;
            $("ret-sale-id").value = String(sale.id);
            $("ret-invoice-info").textContent = `${sale.invoiceNumber} \u00B7 Paid ${formatMoney(sale.totalPayable)} \u00B7 Refunded ${formatMoney(sale.totalRefunded)}`;
            $("ret-reason").value = "";
            setFormError("return-form-error", "");

            $("ret-items-body").innerHTML = sale.items.map((item) => {
                const remaining = Math.max(0, item.quantity - (item.returnedQuantity || 0));
                const netPaid = Number(item.taxableAmount) + Number(item.gstAmount);
                const paidPerUnit = item.quantity > 0 ? netPaid / item.quantity : Number(item.unitPrice);

                return `
                    <tr>
                        <td><strong>${escapeHtml(item.productName)}</strong></td>
                        <td class="num">${item.quantity}</td>
                        <td class="num">${item.returnedQuantity || 0}</td>
                        <td class="num">${remaining}</td>
                        <td class="num">${formatMoney(paidPerUnit)}</td>
                        <td class="center">
                            <input
                                type="number"
                                class="qty-input ret-qty-input"
                                style="border: 1px solid var(--border); border-radius: 6px; width: 60px;"
                                data-sale-item-id="${item.id}"
                                data-unit-paid="${paidPerUnit}"
                                min="0"
                                max="${remaining}"
                                value="0"
                                ${remaining === 0 ? "disabled" : ""}>
                        </td>
                    </tr>
                `;
            }).join("");

            updateEstimatedRefund();
            openModal("return-modal");
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    function updateEstimatedRefund() {
        let totalPaise = 0;
        document.querySelectorAll(".ret-qty-input").forEach((input) => {
            const qty = parseInt(input.value, 10) || 0;
            const unitPaid = Number(input.dataset.unitPaid || 0);
            if (qty > 0) totalPaise += Math.round(unitPaid * 100) * qty;
        });
        $("ret-estimated-refund").textContent = formatMoney(fromPaise(totalPaise));
    }

    async function handleReturnSubmit(event) {
        event.preventDefault();
        setFormError("return-form-error", "");

        const saleId = Number($("ret-sale-id").value);
        const items = [];
        let validationMsg = "";

        document.querySelectorAll(".ret-qty-input").forEach((input) => {
            const qty = parseInt(input.value, 10) || 0;
            const max = parseInt(input.max, 10) || 0;
            if (qty < 0 || qty > max) validationMsg = `Quantity must be 0–${max}.`;
            else if (qty > 0) items.push({ saleItemId: Number(input.dataset.saleItemId), quantity: qty });
        });

        if (validationMsg) { setFormError("return-form-error", validationMsg); return; }
        if (items.length === 0) { setFormError("return-form-error", "Select at least 1 unit to return."); return; }

        if (!state.pendingReturnKey) state.pendingReturnKey = generateUuid();

        const btn = $("btn-submit-return");
        btn.disabled = true;
        btn.textContent = "Processing...";
        try {
            const ret = await Api.createReturn({
                idempotencyKey: state.pendingReturnKey,
                saleId,
                reason: $("ret-reason").value.trim() || null,
                items
            });
            showToast(`Return ${ret.returnNumber} completed`, "success");
            closeModal("return-modal");
            state.pendingReturnKey = null;
            await loadSalesAndReturnsView();
            openReturnNoteModal(ret);
        } catch (err) {
            if (err.status && err.status >= 400 && err.status < 500) state.pendingReturnKey = null;
            setFormError("return-form-error", err.message);
        } finally {
            btn.disabled = false;
            btn.textContent = "Confirm Refund";
        }
    }

    // Printable A4 Invoice & Credit Note
    async function viewSaleInvoice(saleId) {
        try { openInvoiceModal(await Api.getSale(saleId)); }
        catch (err) { showToast(err.message, "error"); }
    }

    async function viewReturnNote(returnId) {
        try { openReturnNoteModal(await Api.getReturn(returnId)); }
        catch (err) { showToast(err.message, "error"); }
    }

    function applyStoreHeader() {
        $("inv-store-name").textContent = (state.storeConfig.storeName || "SUPERMARKET POS").toUpperCase();
        $("inv-store-address").textContent = state.storeConfig.storeAddress || "Counter #1, Local Retail Store";
        $("inv-store-gstin").textContent = state.storeConfig.storeGstin || "-";
    }

    function openInvoiceModal(sale) {
        applyStoreHeader();
        const hasCustomerGstin = Boolean(sale.customerGstin);
        const hasCustomerInfo = hasCustomerGstin || Boolean(sale.customerName);

        $("invoice-modal-title").textContent = "Tax Invoice (A4)";
        $("inv-doc-type").textContent = hasCustomerGstin ? "TAX INVOICE (B2B)" : "RETAIL TAX INVOICE";
        $("inv-number-label").textContent = "Invoice #:";
        $("inv-number").textContent = sale.invoiceNumber;
        $("inv-date").textContent = formatDateTime(sale.createdAt);

        const extraLines = [];
        if (sale.counterName) extraLines.push(`<div><strong>Counter:</strong> ${escapeHtml(sale.counterName)}</div>`);
        if (sale.cashierName) extraLines.push(`<div><strong>Cashier:</strong> ${escapeHtml(sale.cashierName)}</div>`);
        $("inv-meta-extra").innerHTML = extraLines.join("");

        const customerBlock = $("inv-customer-block");
        if (hasCustomerInfo) {
            customerBlock.classList.remove("hidden");
            $("inv-customer-label").textContent = "Bill To:";
            $("inv-customer-name").textContent = sale.customerName || "Customer";
            $("inv-customer-right-label").textContent = "Customer GSTIN:";
            $("inv-customer-gstin").textContent = sale.customerGstin || "Not provided";
        } else {
            customerBlock.classList.add("hidden");
        }

        $("inv-items-body").innerHTML = (sale.items || []).map((item) => {
            const metaParts = [];
            if (item.hsnCode) metaParts.push(`HSN ${escapeHtml(item.hsnCode)}`);
            metaParts.push(`GST ${formatGstLabel(item.gstRate)}`);
            return `
                <tr>
                    <td>
                        <div>${escapeHtml(item.productName)}</div>
                        <div class="inv-item-sub">${metaParts.join(" &bull; ")}</div>
                    </td>
                    <td class="num">${item.quantity}</td>
                    <td class="num">${Number(item.unitPrice).toFixed(2)}</td>
                    <td class="num">${Number(item.lineTotal).toFixed(2)}</td>
                </tr>
            `;
        }).join("");

        $("inv-totals-block").innerHTML = `
            <div class="invoice-total-row"><span>Subtotal</span><span>${formatMoney(sale.subtotal)}</span></div>
            <div class="invoice-total-row"><span>Discount</span><span>${formatMoney(sale.discount)}</span></div>
            <div class="invoice-total-row"><span>Taxable Value</span><span>${formatMoney(sale.taxableAmount)}</span></div>
            <div class="invoice-total-row"><span>CGST</span><span>${formatMoney(sale.cgstAmount)}</span></div>
            <div class="invoice-total-row"><span>SGST</span><span>${formatMoney(sale.sgstAmount)}</span></div>
            <div class="invoice-total-row"><span>Total GST (Incl.)</span><span>${formatMoney(sale.totalTax)}</span></div>
            <div class="invoice-total-row invoice-grand-total"><span>Total Payable</span><span>${formatMoney(sale.totalPayable)}</span></div>
            <div class="invoice-total-row"><span>Cash Received</span><span>${formatMoney(sale.cashReceived)}</span></div>
            <div class="invoice-total-row"><span>Change Returned</span><span>${formatMoney(sale.changeAmount)}</span></div>
        `;
        $("inv-footer-text").textContent = "Thank you for shopping with us!";
        openModal("invoice-modal");
    }

    function openReturnNoteModal(ret) {
        applyStoreHeader();
        $("invoice-modal-title").textContent = "Credit Note (A4)";
        $("inv-doc-type").textContent = "CREDIT NOTE / SALES RETURN";
        $("inv-number-label").textContent = "Return #:";
        $("inv-number").textContent = ret.returnNumber;
        $("inv-date").textContent = formatDateTime(ret.createdAt);

        const extraLines = [`<div><strong>Orig. Invoice:</strong> ${escapeHtml(ret.invoiceNumber)}</div>`];
        if (ret.cashierName) extraLines.push(`<div><strong>Staff:</strong> ${escapeHtml(ret.cashierName)}</div>`);
        $("inv-meta-extra").innerHTML = extraLines.join("");

        $("inv-customer-block").classList.remove("hidden");
        $("inv-customer-label").textContent = "Reason:";
        $("inv-customer-name").textContent = ret.reason || "Customer Return";
        $("inv-customer-right-label").textContent = "Counter:";
        $("inv-customer-gstin").textContent = ret.counterName || "Counter #1";

        $("inv-items-body").innerHTML = (ret.items || []).map((item) => {
            const metaParts = [];
            if (item.hsnCode) metaParts.push(`HSN ${escapeHtml(item.hsnCode)}`);
            metaParts.push(`GST ${formatGstLabel(item.gstRate)}`);
            return `
                <tr>
                    <td>
                        <div>${escapeHtml(item.productName)}</div>
                        <div class="inv-item-sub">${metaParts.join(" &bull; ")}</div>
                    </td>
                    <td class="num">${item.quantity}</td>
                    <td class="num">${Number(item.unitRefund).toFixed(2)}</td>
                    <td class="num">${Number(item.refundTotal).toFixed(2)}</td>
                </tr>
            `;
        }).join("");

        $("inv-totals-block").innerHTML = `
            <div class="invoice-total-row"><span>Taxable Reversal</span><span>${formatMoney(ret.taxableRefund)}</span></div>
            <div class="invoice-total-row"><span>CGST Reversal</span><span>${formatMoney(ret.cgstRefund)}</span></div>
            <div class="invoice-total-row"><span>SGST Reversal</span><span>${formatMoney(ret.sgstRefund)}</span></div>
            <div class="invoice-total-row"><span>Total GST Reversed</span><span>${formatMoney(ret.totalTaxRefund)}</span></div>
            <div class="invoice-total-row invoice-grand-total"><span>Total Cash Refunded</span><span>${formatMoney(ret.totalRefund)}</span></div>
        `;
        $("inv-footer-text").textContent = "Returned items restored to store inventory.";
        openModal("invoice-modal");
    }

    // Shifts & Counters
    async function loadShiftsView() {
        try {
            const calls = [Api.listCounters(), Api.listShifts(), refreshCurrentShift()];
            if (isAdmin()) calls.push(Api.listUsers());
            const results = await Promise.all(calls);
            state.counters = results[0];
            state.shifts = results[1];
            if (isAdmin()) state.users = results[3];

            renderActiveShiftPanel();
            renderShiftsTable();
            if (isAdmin()) {
                renderCountersList();
                renderUsersList();
            }
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    function renderActiveShiftPanel() {
        const container = $("active-shift-content");
        const active = state.currentShift;

        if (!active) {
            const activeCounters = state.counters.filter((c) => c.active);
            const optionsHtml = activeCounters.map((c) =>
                `<option value="${c.id}">${escapeHtml(c.code)} - ${escapeHtml(c.name)}</option>`
            ).join("");

            container.innerHTML = `
                <form id="open-shift-form" class="form-grid" novalidate>
                    <div class="form-field">
                        <label for="open-shift-counter">Counter</label>
                        <select id="open-shift-counter" class="input" required>${optionsHtml}</select>
                    </div>
                    <div class="form-field">
                        <label for="open-shift-cash">Opening Float (&#8377;)</label>
                        <input type="number" id="open-shift-cash" class="input" min="0" step="0.01" value="500.00" required>
                    </div>
                    <div class="full-span">
                        <div id="open-shift-error" class="form-error hidden"></div>
                        <button type="submit" class="btn btn-emerald" style="margin-top: 6px;">Open Shift</button>
                    </div>
                </form>
            `;
            $("open-shift-form").addEventListener("submit", handleOpenShiftSubmit);
            return;
        }

        container.innerHTML = `
            <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:10px;">
                <div>
                    <strong>${escapeHtml(active.counterCode)} &mdash; ${escapeHtml(active.counterName)}</strong>
                    <div class="muted">${escapeHtml(formatDateTime(active.openedAt))}</div>
                </div>
                <span class="badge badge-success">OPEN</span>
            </div>
            <div class="cash-pad" style="margin-bottom: 12px;">
                <div class="summary-row"><span>Opening Float</span><strong>${formatMoney(active.openingCash)}</strong></div>
                <div class="summary-row"><span>Sales (${active.invoiceCount})</span><strong>+ ${formatMoney(active.cashSalesTotal)}</strong></div>
                <div class="summary-row"><span>Refunds</span><strong>- ${formatMoney(active.cashRefundsTotal)}</strong></div>
                <div class="summary-row summary-grand"><span>Expected Cash</span><strong>${formatMoney(active.expectedCash)}</strong></div>
            </div>
            <form id="close-shift-form" class="form-grid" novalidate>
                <div class="form-field">
                    <label for="close-shift-actual">Counted Cash (&#8377;)</label>
                    <input type="number" id="close-shift-actual" class="input" min="0" step="0.01" value="${Number(active.expectedCash).toFixed(2)}" required>
                </div>
                <div class="form-field">
                    <label for="close-shift-notes">Notes</label>
                    <input type="text" id="close-shift-notes" class="input" maxlength="255" placeholder="Optional">
                </div>
                <div class="full-span">
                    <div id="close-shift-error" class="form-error hidden"></div>
                    <button type="submit" class="btn btn-primary" style="margin-top: 6px;">Close &amp; Reconcile</button>
                </div>
            </form>
        `;
        $("close-shift-form").addEventListener("submit", (e) => handleCloseShiftSubmit(e, active.id));
    }

    async function handleOpenShiftSubmit(event) {
        event.preventDefault();
        setFormError("open-shift-error", "");
        const counterId = Number($("open-shift-counter").value);
        const openingCash = Number($("open-shift-cash").value);
        if (!counterId || !Number.isFinite(openingCash) || openingCash < 0) {
            setFormError("open-shift-error", "Invalid counter or opening cash.");
            return;
        }
        try {
            await Api.openShift(counterId, Number(openingCash.toFixed(2)));
            showToast("Shift opened", "success");
            await loadShiftsView();
        } catch (err) {
            setFormError("open-shift-error", err.message);
        }
    }

    async function handleCloseShiftSubmit(event, shiftId) {
        event.preventDefault();
        setFormError("close-shift-error", "");
        const actualCash = Number($("close-shift-actual").value);
        const notes = $("close-shift-notes").value.trim();
        if (!Number.isFinite(actualCash) || actualCash < 0) {
            setFormError("close-shift-error", "Enter valid counted cash.");
            return;
        }
        try {
            const closed = await Api.closeShift(shiftId, Number(actualCash.toFixed(2)), notes || null);
            showToast(`Shift #${closed.id} closed (Var: ${formatMoney(closed.cashVariance)})`, "success");
            await loadShiftsView();
        } catch (err) {
            setFormError("close-shift-error", err.message);
        }
    }

    function renderShiftsTable() {
        const tbody = $("shifts-table-body");
        if (state.shifts.length === 0) {
            tbody.innerHTML = `<tr><td colspan="12" class="empty-cell">No shifts yet</td></tr>`;
            return;
        }

        tbody.innerHTML = state.shifts.map((s) => {
            const varianceVal = s.cashVariance != null ? Number(s.cashVariance) : null;
            const varianceStr = varianceVal == null ? "-" : formatMoney(varianceVal);
            const varianceClass = varianceVal == null ? "" : (varianceVal === 0 ? "badge-success" : "badge-warning");

            return `
                <tr>
                    <td>#${s.id}</td>
                    <td>${escapeHtml(s.counterCode)}</td>
                    <td>${escapeHtml(s.cashierName)}</td>
                    <td><span class="badge ${s.status === "OPEN" ? "badge-success" : "badge-muted"}">${s.status}</span></td>
                    <td>${escapeHtml(formatDateTime(s.openedAt))}</td>
                    <td>${s.closedAt ? escapeHtml(formatDateTime(s.closedAt)) : "-"}</td>
                    <td class="num">${formatMoney(s.openingCash)}</td>
                    <td class="num">${formatMoney(s.cashSalesTotal)}</td>
                    <td class="num">${formatMoney(s.cashRefundsTotal)}</td>
                    <td class="num">${formatMoney(s.expectedCash)}</td>
                    <td class="num">${s.actualCash != null ? formatMoney(s.actualCash) : "-"}</td>
                    <td class="num">${varianceVal == null ? "-" : `<span class="badge ${varianceClass}">${varianceStr}</span>`}</td>
                </tr>
            `;
        }).join("");
    }

    function renderCountersList() {
        $("counters-list").innerHTML = state.counters.map((c) => `
            <div class="mini-list-row">
                <span><strong>${escapeHtml(c.code)}</strong> &mdash; ${escapeHtml(c.name)}</span>
                <div class="actions-cell">
                    <span class="badge ${c.active ? "badge-success" : "badge-muted"}">${c.active ? "Active" : "Off"}</span>
                    <button type="button" class="btn btn-secondary btn-xs" data-toggle-counter="${c.id}">Toggle</button>
                </div>
            </div>
        `).join("");
    }

    function renderUsersList() {
        $("users-list").innerHTML = state.users.map((u) => `
            <div class="mini-list-row">
                <span><strong>${escapeHtml(u.username)}</strong> &middot; ${escapeHtml(u.fullName)} (${u.role})</span>
                <div class="actions-cell">
                    <span class="badge ${u.active ? "badge-success" : "badge-muted"}">${u.active ? "Active" : "Off"}</span>
                    ${u.id !== state.user.id
                        ? `<button type="button" class="btn btn-secondary btn-xs" data-toggle-user="${u.id}">Toggle</button>`
                        : ""}
                </div>
            </div>
        `).join("");
    }

    // Reports & CSV
    function initReportDatesIfEmpty() {
        if (!$("report-to").value) {
            const today = new Date();
            const weekAgo = new Date();
            weekAgo.setDate(today.getDate() - 6);
            $("report-from").value = toIsoDate(weekAgo);
            $("report-to").value = toIsoDate(today);
        }
    }

    async function loadReportsView() {
        const from = $("report-from").value;
        const to = $("report-to").value;
        try {
            const rep = await Api.getReportSummary(from, to);
            $("rep-net-revenue").textContent = formatMoney(rep.netRevenue);
            $("rep-sales-sub").textContent = `Sales ${formatMoney(rep.netSales)} \u00B7 Refunds ${formatMoney(rep.totalRefunds)}`;
            $("rep-total-gst").textContent = formatMoney(rep.totalGst);
            $("rep-taxable-sub").textContent = `Taxable ${formatMoney(rep.taxableSales)}`;
            $("rep-invoice-count").textContent = String(rep.invoiceCount);
            $("rep-avg-bill").textContent = `Avg ${formatMoney(rep.averageBillValue)}`;
            $("rep-discounts").textContent = formatMoney(rep.totalDiscount);
            $("rep-return-count").textContent = `${rep.returnCount} returns`;

            $("rep-daily-body").innerHTML = rep.dailyBreakdown.length === 0
                ? `<tr><td colspan="6" class="empty-cell">No data</td></tr>`
                : rep.dailyBreakdown.map((d) => `
                    <tr>
                        <td><strong>${escapeHtml(d.date)}</strong></td>
                        <td class="num">${d.invoiceCount}</td>
                        <td class="num">${formatMoney(d.netSales)}</td>
                        <td class="num">${formatMoney(d.totalGst)}</td>
                        <td class="num">${formatMoney(d.refunds)}</td>
                        <td class="num"><strong>${formatMoney(d.netRevenue)}</strong></td>
                    </tr>
                `).join("");

            $("rep-gst-body").innerHTML = rep.gstSlabBreakdown.length === 0
                ? `<tr><td colspan="5" class="empty-cell">No data</td></tr>`
                : rep.gstSlabBreakdown.map((g) => `
                    <tr>
                        <td><strong>${formatGstLabel(g.gstRate)}</strong></td>
                        <td class="num">${formatMoney(g.taxableAmount)}</td>
                        <td class="num">${formatMoney(g.cgstAmount)}</td>
                        <td class="num">${formatMoney(g.sgstAmount)}</td>
                        <td class="num"><strong>${formatMoney(g.totalTax)}</strong></td>
                    </tr>
                `).join("");

            $("rep-top-body").innerHTML = rep.topProducts.length === 0
                ? `<tr><td colspan="3" class="empty-cell">No data</td></tr>`
                : rep.topProducts.map((p) => `
                    <tr>
                        <td><strong>${escapeHtml(p.productName)}</strong></td>
                        <td class="num">${p.unitsSold}</td>
                        <td class="num"><strong>${formatMoney(p.revenue)}</strong></td>
                    </tr>
                `).join("");

            $("rep-lowstock-body").innerHTML = rep.lowStockProducts.length === 0
                ? `<tr><td colspan="3" class="empty-cell">All stocked</td></tr>`
                : rep.lowStockProducts.map((p) => `
                    <tr>
                        <td><strong>${escapeHtml(p.name)}</strong></td>
                        <td>${escapeHtml(p.sku)}</td>
                        <td class="num">
                            <span class="badge ${p.availableStock === 0 ? "badge-danger" : "badge-warning"}">
                                ${p.availableStock} ${escapeHtml(p.unit)}
                            </span>
                        </td>
                    </tr>
                `).join("");
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    function downloadCsv(endpoint) {
        const from = $("report-from").value;
        const to = $("report-to").value;
        const params = new URLSearchParams();
        if (from) params.set("from", from);
        if (to) params.set("to", to);
        window.location.href = `${endpoint}?${params.toString()}`;
    }

    // Event Wiring
    function wireEvents() {
        $("login-form").addEventListener("submit", handleLoginSubmit);
        $("btn-demo-admin").addEventListener("click", () => {
            $("login-username").value = "admin";
            $("login-password").value = "admin123";
            $("login-form").requestSubmit();
        });
        $("btn-demo-cashier").addEventListener("click", () => {
            $("login-username").value = "cashier";
            $("login-password").value = "cashier123";
            $("login-form").requestSubmit();
        });
        $("btn-logout").addEventListener("click", handleLogout);
        $("shift-status-pill").addEventListener("click", () => switchView("shifts"));

        document.querySelectorAll(".side-nav .nav-tab").forEach((tab) => {
            tab.addEventListener("click", () => switchView(tab.dataset.view));
        });
        document.querySelectorAll("[data-goto]").forEach((btn) => {
            btn.addEventListener("click", () => switchView(btn.dataset.goto));
        });
        document.querySelectorAll("[data-close-modal]").forEach((btn) => {
            btn.addEventListener("click", () => closeModal(btn.dataset.closeModal));
        });

        // POS Category pills
        $("pos-category-pills").addEventListener("click", (event) => {
            const pill = event.target.closest("[data-pos-cat]");
            if (pill) {
                state.posCategory = pill.dataset.posCat;
                renderCategoryPills();
                renderPosCatalog();
            }
        });

        $("pos-search-input").addEventListener("input", renderPosCatalog);
        $("pos-search-input").addEventListener("keydown", (event) => {
            if (event.key !== "Enter") return;
            event.preventDefault();
            const q = $("pos-search-input").value.trim().toLowerCase();
            if (!q) return;

            const exactMatch = state.products.find(
                (p) => p.isActive && (p.barcode.toLowerCase() === q || p.sku.toLowerCase() === q)
            );
            const candidates = exactMatch ? [exactMatch] : getFilteredPosProducts();

            if (candidates.length === 1) {
                addToCart(candidates[0].id);
                $("pos-search-input").value = "";
                renderPosCatalog();
            } else if (candidates.length === 0) {
                showToast("No matching active item.", "error");
            }
        });

        $("pos-search-clear").addEventListener("click", () => {
            $("pos-search-input").value = "";
            state.posCategory = "ALL";
            renderCategoryPills();
            renderPosCatalog();
            $("pos-search-input").focus();
        });

        $("pos-product-grid").addEventListener("click", (event) => {
            const tile = event.target.closest("[data-add-to-cart]");
            if (tile) addToCart(Number(tile.dataset.addToCart));
        });

        $("btn-toggle-gstin").addEventListener("click", () => {
            $("pos-customer-panel").classList.toggle("hidden");
            if (!$("pos-customer-panel").classList.contains("hidden")) {
                $("pos-customer-name").focus();
            }
        });

        // Ticket delegation
        $("pos-cart-list").addEventListener("click", (event) => {
            const dec = event.target.closest("[data-qty-dec]");
            if (dec) {
                const id = Number(dec.dataset.qtyDec);
                const item = state.cart.find((c) => c.productId === id);
                if (item) updateCartQty(id, item.quantity - 1);
                return;
            }
            const inc = event.target.closest("[data-qty-inc]");
            if (inc) {
                const id = Number(inc.dataset.qtyInc);
                const item = state.cart.find((c) => c.productId === id);
                if (item) updateCartQty(id, item.quantity + 1);
                return;
            }
            const rem = event.target.closest("[data-remove-cart]");
            if (rem) removeFromCart(Number(rem.dataset.removeCart));
        });

        $("pos-cart-list").addEventListener("change", (event) => {
            const input = event.target.closest("[data-qty-input]");
            if (input) {
                const id = Number(input.dataset.qtyInput);
                const parsed = parseInt(input.value, 10);
                updateCartQty(id, Number.isNaN(parsed) ? 1 : parsed);
            }
        });

        $("btn-clear-cart").addEventListener("click", clearCart);
        $("pos-customer-name").addEventListener("input", () => {
            invalidatePendingSaleKey();
            setFormError("pos-validation-error", "");
        });
        $("pos-customer-gstin").addEventListener("input", (event) => {
            event.target.value = event.target.value.toUpperCase();
            invalidatePendingSaleKey();
            setFormError("pos-validation-error", "");
        });
        $("pos-discount").addEventListener("input", () => {
            invalidatePendingSaleKey();
            setFormError("pos-validation-error", "");
            renderBillTotals();
        });
        $("pos-cash-received").addEventListener("input", () => {
            invalidatePendingSaleKey();
            setFormError("pos-validation-error", "");
            renderBillTotals();
        });
        $("btn-exact-cash").addEventListener("click", () => {
            const summary = computeBillSummary();
            $("pos-cash-received").value = fromPaise(summary.totalPayablePaise);
            invalidatePendingSaleKey();
            setFormError("pos-validation-error", "");
            renderBillTotals();
        });
        document.querySelectorAll(".quick-cash").forEach((chip) => {
            chip.addEventListener("click", () => {
                $("pos-cash-received").value = Number(chip.dataset.amount).toFixed(2);
                invalidatePendingSaleKey();
                setFormError("pos-validation-error", "");
                renderBillTotals();
            });
        });
        $("pos-checkout-form").addEventListener("submit", handleCheckoutSubmit);

        // Catalog view
        $("btn-open-add-product").addEventListener("click", openAddProductModal);
        $("btn-refresh-products").addEventListener("click", loadProductsTable);
        $("products-search-input").addEventListener("input", loadProductsTable);
        $("products-filter-select").addEventListener("change", loadProductsTable);
        $("product-form").addEventListener("submit", handleProductFormSubmit);
        $("stock-form").addEventListener("submit", handleStockFormSubmit);

        // Orders & Returns view
        document.querySelectorAll("[data-sales-subtab]").forEach((btn) => {
            btn.addEventListener("click", () => switchSalesSubtab(btn.dataset.salesSubtab));
        });
        $("btn-refresh-sales").addEventListener("click", loadSalesTable);
        $("sales-search-input").addEventListener("input", loadSalesTable);
        $("btn-refresh-returns").addEventListener("click", loadReturnsTable);
        $("returns-search-input").addEventListener("input", loadReturnsTable);
        $("ret-items-body").addEventListener("input", updateEstimatedRefund);
        $("return-form").addEventListener("submit", handleReturnSubmit);

        // Shifts & Counters
        $("btn-refresh-shifts").addEventListener("click", loadShiftsView);
        $("counter-form").addEventListener("submit", async (e) => {
            e.preventDefault();
            try {
                await Api.createCounter({
                    code: $("counter-code").value.trim(),
                    name: $("counter-name").value.trim()
                });
                $("counter-code").value = "";
                $("counter-name").value = "";
                showToast("Counter added", "success");
                await loadShiftsView();
            } catch (err) { showToast(err.message, "error"); }
        });
        $("user-form").addEventListener("submit", async (e) => {
            e.preventDefault();
            try {
                await Api.createUser({
                    username: $("new-user-username").value.trim(),
                    fullName: $("new-user-fullname").value.trim(),
                    password: $("new-user-password").value,
                    role: $("new-user-role").value
                });
                $("new-user-username").value = "";
                $("new-user-fullname").value = "";
                $("new-user-password").value = "";
                showToast("Staff added", "success");
                await loadShiftsView();
            } catch (err) { showToast(err.message, "error"); }
        });

        // Reports
        $("btn-run-report").addEventListener("click", loadReportsView);
        document.querySelectorAll("[data-report-preset]").forEach((chip) => {
            chip.addEventListener("click", () => {
                const today = new Date();
                const preset = chip.dataset.reportPreset;
                let from = new Date(today);
                if (preset === "7d") from.setDate(today.getDate() - 6);
                else if (preset === "month") from = new Date(today.getFullYear(), today.getMonth(), 1);
                $("report-from").value = toIsoDate(from);
                $("report-to").value = toIsoDate(today);
                loadReportsView();
            });
        });
        $("btn-export-sales-csv").addEventListener("click", () => downloadCsv("/api/reports/sales.csv"));
        $("btn-export-gst-csv").addEventListener("click", () => downloadCsv("/api/reports/gst.csv"));

        // Global table actions
        document.body.addEventListener("click", async (event) => {
            const editBtn = event.target.closest("[data-edit-product]");
            if (editBtn) { openEditProductModal(Number(editBtn.dataset.editProduct)); return; }

            const stockBtn = event.target.closest("[data-add-stock]");
            if (stockBtn) { openAddStockModal(Number(stockBtn.dataset.addStock)); return; }

            const viewSaleBtn = event.target.closest("[data-view-sale]");
            if (viewSaleBtn) { viewSaleInvoice(Number(viewSaleBtn.dataset.viewSale)); return; }

            const openRetBtn = event.target.closest("[data-open-return]");
            if (openRetBtn) { openCreateReturnModal(Number(openRetBtn.dataset.openReturn)); return; }

            const viewRetBtn = event.target.closest("[data-view-return]");
            if (viewRetBtn) { viewReturnNote(Number(viewRetBtn.dataset.viewReturn)); return; }

            const toggleCounterBtn = event.target.closest("[data-toggle-counter]");
            if (toggleCounterBtn) {
                try {
                    await Api.toggleCounter(Number(toggleCounterBtn.dataset.toggleCounter));
                    await loadShiftsView();
                } catch (err) { showToast(err.message, "error"); }
                return;
            }

            const toggleUserBtn = event.target.closest("[data-toggle-user]");
            if (toggleUserBtn) {
                try {
                    await Api.toggleUser(Number(toggleUserBtn.dataset.toggleUser));
                    await loadShiftsView();
                } catch (err) { showToast(err.message, "error"); }
            }
        });

        $("btn-print-invoice").addEventListener("click", () => window.print());

        document.addEventListener("keydown", (event) => {
            if (event.key === "Escape") {
                closeModal("product-modal");
                closeModal("stock-modal");
                closeModal("return-modal");
                closeModal("invoice-modal");
                return;
            }
            if (state.activeView === "pos" && state.user) {
                if (event.key === "F2") {
                    event.preventDefault();
                    $("pos-search-input").focus();
                    $("pos-search-input").select();
                } else if (event.key === "F9") {
                    event.preventDefault();
                    $("pos-cash-received").focus();
                    $("pos-cash-received").select();
                }
            }
        });
    }

    document.addEventListener("DOMContentLoaded", () => {
        updateClock();
        setInterval(updateClock, 1000);
        wireEvents();
        bootstrapApp();
    });
})();
