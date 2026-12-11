const Api = (() => {
    async function request(url, options = {}) {
        const config = {
            credentials: "same-origin",
            headers: {
                "Content-Type": "application/json",
                ...(options.headers || {})
            },
            ...options
        };

        const response = await fetch(url, config);
        const contentType = response.headers.get("content-type") || "";
        const payload = contentType.includes("application/json")
            ? await response.json()
            : null;

        if (!response.ok) {
            const errorMessage = payload?.message || `Request failed (${response.status})`;
            const err = new Error(errorMessage);
            err.status = response.status;
            err.payload = payload;
            throw err;
        }

        return payload;
    }

    return {
        getConfig() {
            return request("/api/config");
        },
        getAuthMe() {
            return request("/api/auth/me");
        },
        login(username, password) {
            return request("/api/auth/login", {
                method: "POST",
                body: JSON.stringify({ username, password })
            });
        },
        logout() {
            return request("/api/auth/logout", { method: "POST" });
        },
        getDashboard() {
            return request("/api/dashboard");
        },
        listProducts(q = "", activeOnly = false) {
            const params = new URLSearchParams();
            if (q && q.trim() !== "") params.set("q", q.trim());
            if (activeOnly) params.set("activeOnly", "true");
            const qs = params.toString();
            return request(qs ? `/api/products?${qs}` : "/api/products");
        },
        createProduct(data) {
            return request("/api/products", { method: "POST", body: JSON.stringify(data) });
        },
        updateProduct(id, data) {
            return request(`/api/products/${id}`, { method: "PUT", body: JSON.stringify(data) });
        },
        addStock(id, quantity) {
            return request(`/api/products/${id}/stock`, { method: "PATCH", body: JSON.stringify({ quantity }) });
        },
        createSale(data) {
            return request("/api/sales", { method: "POST", body: JSON.stringify(data) });
        },
        listSales(invoice = "") {
            const params = new URLSearchParams();
            if (invoice && invoice.trim() !== "") params.set("invoice", invoice.trim());
            const qs = params.toString();
            return request(qs ? `/api/sales?${qs}` : "/api/sales");
        },
        getSale(id) {
            return request(`/api/sales/${id}`);
        },
        createReturn(data) {
            return request("/api/returns", { method: "POST", body: JSON.stringify(data) });
        },
        listReturns(q = "") {
            const params = new URLSearchParams();
            if (q && q.trim() !== "") params.set("q", q.trim());
            const qs = params.toString();
            return request(qs ? `/api/returns?${qs}` : "/api/returns");
        },
        getReturn(id) {
            return request(`/api/returns/${id}`);
        },
        listCounters() {
            return request("/api/counters");
        },
        createCounter(data) {
            return request("/api/counters", { method: "POST", body: JSON.stringify(data) });
        },
        toggleCounter(id) {
            return request(`/api/counters/${id}/toggle`, { method: "PATCH" });
        },
        listUsers() {
            return request("/api/users");
        },
        createUser(data) {
            return request("/api/users", { method: "POST", body: JSON.stringify(data) });
        },
        toggleUser(id) {
            return request(`/api/users/${id}/toggle`, { method: "PATCH" });
        },
        getCurrentShift() {
            return request("/api/shifts/current");
        },
        openShift(counterId, openingCash) {
            return request("/api/shifts/open", {
                method: "POST",
                body: JSON.stringify({ counterId, openingCash })
            });
        },
        closeShift(shiftId, actualCash, notes) {
            return request(`/api/shifts/${shiftId}/close`, {
                method: "POST",
                body: JSON.stringify({ actualCash, notes })
            });
        },
        listShifts() {
            return request("/api/shifts");
        },
        getReportSummary(from, to) {
            const params = new URLSearchParams();
            if (from) params.set("from", from);
            if (to) params.set("to", to);
            const qs = params.toString();
            return request(qs ? `/api/reports/summary?${qs}` : "/api/reports/summary");
        }
    };
})();
