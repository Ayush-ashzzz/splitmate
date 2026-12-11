const ICONS = {
	grid: '<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/>',
	users: '<path d="M16 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="10" cy="7" r="4"/><path d="M20 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75"/>',
	scale: '<path d="m16 16 3-8 3 8a5 5 0 0 1-6 0Z"/><path d="m2 16 3-8 3 8a5 5 0 0 1-6 0Z"/><path d="M7 21h10M12 3v18M3 7h2c2.5 0 4.5-1.5 7-4 2.5 2.5 4.5 4 7 4h2"/>',
	arrows: '<path d="M7 7h14l-4-4M17 17H3l4 4"/><path d="M21 7 17 3M3 17l4 4"/>',
	receipt: '<path d="M4 3h16v18l-4-2-4 2-4-2-4 2z"/><path d="M8 8h8M8 12h8M8 16h4"/>',
	settings: '<circle cx="12" cy="12" r="3"/><path d="m19.4 15 1.4 1.1-1.4 2.4-1.7-.7a8 8 0 0 1-1.5.9l-.3 1.8h-2.8l-.3-1.8a8 8 0 0 1-1.5-.9l-1.7.7-1.4-2.4L7.6 15a7 7 0 0 1 0-1.8l-1.4-1.1 1.4-2.4 1.7.7a8 8 0 0 1 1.5-.9l.3-1.8h2.8l.3 1.8a8 8 0 0 1 1.5.9l1.7-.7 1.4 2.4-1.4 1.1a7 7 0 0 1 0 1.8Z"/>',
	wallet: '<rect x="3" y="5" width="18" height="15" rx="2"/><path d="M3 9h18M16 15h2M7 5V3h10v2"/>',
	chart: '<path d="M4 19V5M4 19h17"/><path d="m7 15 4-4 3 2 6-7"/><path d="M17 6h3v3"/>',
	plus: '<path d="M12 5v14M5 12h14"/>',
	theme: '<path d="M20.9 13A9 9 0 0 1 11 3.1 9 9 0 1 0 20.9 13Z"/>',
	menu: '<path d="M4 6h16M4 12h16M4 18h16"/>',
	collapse: '<path d="M15 18l-6-6 6-6"/><path d="M4 4v16"/>',
	arrow: '<path d="M5 12h14M13 6l6 6-6 6"/>',
	trash: '<path d="M3 6h18M8 6V4h8v2m3 0-1 14H6L5 6m4 4v6m6-6v6"/>',
	edit: '<path d="m15 5 4 4M4 20l4-.8L19 8a2.1 2.1 0 0 0-3-3L5 16l-1 4Z"/>',
	close: '<path d="m18 6-12 12M6 6l12 12"/>'
};

const CATEGORIES = ["FOOD", "SHOPPING", "TRAVEL", "TRANSPORTATION", "ENTERTAINMENT",
	"EDUCATION", "HEALTH", "BILLS", "GROCERIES", "OTHER"];
const PAYMENTS = ["CASH", "UPI", "DEBIT CARD", "CREDIT CARD", "NET BANKING", "OTHER"];
const PAGES = {
	dashboard: "Dashboard", personal: "Personal Expenses", personalForm: "Personal Expense",
	groupExpenses: "Group Expenses", groups: "My Groups", group: "Group Details",
	groupExpense: "Add Group Expense", balances: "Balances", analytics: "Analytics",
	transactions: "Transaction History", settlements: "Settlements", settings: "Settings"
};
const state = { page: "dashboard", groupId: null, personalId: null, editingPersonal: null, groups: [] };
const $ = (selector, root = document) => root.querySelector(selector);
const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];
let toastTimer;

function icon(name) {
	return `<svg viewBox="0 0 24 24" aria-hidden="true">${ICONS[name] || ICONS.grid}</svg>`;
}

function escapeHtml(value) {
	return String(value ?? "").replace(/[&<>"']/g, character => ({
		"&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
	})[character]);
}

function money(value) {
	return new Intl.NumberFormat(undefined, { style: "currency", currency: "INR" }).format(Number(value || 0));
}

function formatDate(value) {
	if (!value) return "—";
	const source = String(value).slice(0, 10);
	return new Intl.DateTimeFormat(undefined, { dateStyle: "medium" }).format(new Date(`${source}T00:00:00`));
}

function today() {
	const now = new Date();
	return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}-${String(now.getDate()).padStart(2, "0")}`;
}

function showToast(message, error = false) {
	const element = $("#toast");
	element.textContent = message;
	element.classList.toggle("error", error);
	element.classList.add("visible");
	clearTimeout(toastTimer);
	toastTimer = setTimeout(() => element.classList.remove("visible"), 3200);
}

async function api(path, options = {}) {
	const headers = new Headers(options.headers || {});
	if (options.body && !headers.has("Content-Type")) headers.set("Content-Type", "application/json");
	const response = await fetch(path, { ...options, headers, credentials: "same-origin" });
	if (response.status === 204) return null;
	const contentType = response.headers.get("content-type") || "";
	const payload = contentType.includes("application/json") ? await response.json() : null;
	if (!response.ok) throw new Error(payload?.error || payload?.message || `Request failed (${response.status}).`);
	return payload;
}

function pageHeading(title, subtitle, actions = "") {
	return `<div class="page-heading"><div><h1>${title}</h1><p>${subtitle}</p></div><div class="heading-actions">${actions}</div></div>`;
}

function emptyState(title, message, action = "") {
	return `<div class="empty-state"><strong>${title}</strong>${message}${action ? `<div style="margin-top:15px">${action}</div>` : ""}</div>`;
}

function statCard(label, value, caption, symbol, tone = "") {
	return `<article class="stat-card"><div class="stat-top"><span>${label}</span><span class="stat-icon ${tone}">${icon(symbol)}</span></div><div class="stat-value">${money(value)}</div><div class="stat-caption">${caption}</div></article>`;
}

function transactionTable(rows, showCategory = true) {
	if (!rows.length) return emptyState("No transactions yet", "New expenses will appear here after you add them.");
	return `<div class="table-wrap"><table class="data-table"><thead><tr><th>Transaction</th><th>Type</th>${showCategory ? "<th>Category</th>" : ""}<th>Date</th><th>Paid by / method</th><th>Amount</th><th></th></tr></thead><tbody>${rows.map(row => `
		<tr><td><strong class="table-title">${escapeHtml(row.title)}</strong>${row.groupName ? `<span class="table-sub">${escapeHtml(row.groupName)}</span>` : ""}</td>
		<td><span class="settlement-status ${row.type === "PERSONAL" ? "completed" : ""}">${row.type === "PERSONAL" ? "Personal" : "Group"}</span></td>
		${showCategory ? `<td>${escapeHtml(row.category || "Group")}</td>` : ""}<td>${formatDate(row.date || row.expenseDate)}</td>
		<td>${escapeHtml(row.type === "PERSONAL" ? (row.paymentMethod || "—") : (row.paidBy || "—"))}</td>
		<td class="amount">${money(row.amount)}</td><td>${row.type === "PERSONAL" ? `<button class="icon-button table-action" title="Edit expense" data-action="edit-personal" data-id="${row.sourceId || row.id}">${icon("edit")}</button>` : ""}</td></tr>`).join("")}</tbody></table></div>`;
}

function barChart(items, valueField, labelField) {
	if (!items?.length) return emptyState("Not enough data yet", "Add expenses to see your spending trend.");
	const max = Math.max(...items.map(item => Number(item[valueField] || 0)), 1);
	return `<div class="bar-chart">${items.map(item => {
		const amount = Number(item[valueField] || 0);
		const height = Math.max(amount > 0 ? 5 : 0, amount / max * 100);
		return `<div class="bar-column" title="${escapeHtml(item[labelField])}: ${money(amount)}"><span class="bar-amount">${money(amount)}</span><div class="bar-track"><span class="bar-fill" style="height:${height}%"></span></div><span class="bar-label">${escapeHtml(item[labelField])}</span></div>`;
	}).join("")}</div>`;
}

function categoryChart(items) {
	if (!items?.length) return emptyState("No category data yet", "Your expense categories will appear here.");
	const colors = ["#6546d7", "#9478ed", "#b4a1f2", "#238567", "#4fae8d", "#e7a44d", "#db7282", "#6f91d9", "#47a8b7", "#a9a4b2"];
	const total = items.reduce((sum, item) => sum + Number(item.amount), 0);
	let current = 0;
	const segments = items.map((item, index) => {
		const start = current;
		current += total ? Number(item.amount) / total * 100 : 0;
		return `${colors[index % colors.length]} ${start}% ${current}%`;
	}).join(", ");
	return `<div class="category-chart-layout"><div class="donut-chart" style="background:conic-gradient(${segments})"><div class="donut-hole"><strong>${money(total)}</strong><small>total</small></div></div><div class="category-legend">${items.map((item, index) => `<div class="legend-row"><span><i style="background:${colors[index % colors.length]}"></i>${escapeHtml(item.category)}</span><strong>${money(item.amount)}</strong></div>`).join("")}</div></div>`;
}

async function renderPage() {
	$("#page-title").textContent = PAGES[state.page] || PAGES.dashboard;
	$$(".nav-link[data-page]").forEach(button => button.classList.toggle("active", button.dataset.page === state.page
		|| (state.page === "group" && button.dataset.page === "groups")
		|| (state.page === "groupExpense" && button.dataset.page === "groupExpenses")));
	$("#page-content").innerHTML = `<p class="skeleton">Loading your financial workspace…</p>`;
	try {
		switch (state.page) {
			case "dashboard": await renderDashboard(); break;
			case "personal": await renderPersonalExpenses(); break;
			case "personalForm": await renderPersonalForm(state.editingPersonal); break;
			case "groupExpenses": await renderGroupExpenses(); break;
			case "groups": await renderGroups(); break;
			case "group": await renderGroup(); break;
			case "groupExpense": await renderGroupExpenseForm(); break;
			case "balances": await renderBalances(); break;
			case "analytics": await renderAnalytics(); break;
			case "transactions": await renderTransactions(); break;
			case "settlements": await renderSettlements(); break;
			case "settings": renderSettings(); break;
			default: state.page = "dashboard"; await renderDashboard();
		}
	} catch (error) {
		$("#page-content").innerHTML = emptyState("Unable to load this page", escapeHtml(error.message),
			'<button class="button button-secondary" data-action="refresh">Try again</button>');
	}
}

async function renderDashboard() {
	const data = await api("/api/dashboard");
	state.groups = await api("/api/groups");
	const groupLinks = state.groups.slice(0, 4).map(group => `<div class="group-row"><span class="group-emblem">${escapeHtml(group.name.slice(0, 1).toUpperCase())}</span><span class="group-row-main"><strong>${escapeHtml(group.name)}</strong><small>${group.members.length} members</small></span><button class="inline-link" data-action="open-group" data-id="${group.id}">Open</button></div>`).join("");
	$("#page-content").innerHTML = `${pageHeading("Your money, at a glance", "A clear picture of personal spending and shared expenses.",
		'<button class="button button-secondary" data-action="new-group">' + icon("plus") + ' Create group</button><button class="button button-primary" data-action="add-personal">' + icon("plus") + ' Add expense</button>')}
		<section class="stats-grid">
			${statCard("Personal expenses", data.personalExpenses, "All-time personal spending", "wallet")}
			${statCard("Group expenses", data.groupExpenses, "Total across your groups", "users")}
			${statCard("Total money paid", data.totalMoneyPaid, "Personal and group payments", "arrows", "green")}
			${statCard("You owe", data.totalMoneyOwe, "Outstanding group balances", "scale", "red")}
			${statCard("Others owe you", data.totalMoneyOwed, "Group balances in your favor", "scale", "green")}
			${statCard("Monthly spending", data.monthlySpending, "Your personal expenses this month", "chart")}
		</section>
		<div class="content-grid"><section class="panel"><div class="panel-head"><h2>Recent transactions</h2><button class="inline-link" data-page="transactions">View all</button></div>${transactionTable(data.recentTransactions)}</section>
		<section class="panel"><div class="panel-head"><h2>Category breakdown</h2><button class="inline-link" data-page="analytics">Analytics</button></div><div class="panel-body">${categoryChart(data.categoryBreakdown)}</div></section></div>
		<div class="content-grid"><section class="panel"><div class="panel-head"><h2>Monthly spending</h2><span class="panel-note">Personal expenses · last 6 months</span></div><div class="panel-body">${barChart(data.monthlySpendingChart, "amount", "month")}</div></section>
		<section class="panel"><div class="panel-head"><h2>Your groups</h2><button class="inline-link" data-page="groups">View all</button></div><div class="panel-body"><div class="group-list">${groupLinks || emptyState("No groups yet", "Start sharing expenses by creating a group.", '<button class="button button-primary" data-action="new-group">Create group</button>')}</div></div></section></div>`;
}

async function renderPersonalExpenses(query = "") {
	const params = new URLSearchParams(query);
	const expenses = await api(`/api/personal-expenses${params.size ? `?${params}` : ""}`);
	$("#page-content").innerHTML = `${pageHeading("Personal expenses", "Track your everyday spending in one place.",
		'<button class="button button-primary" data-action="add-personal">' + icon("plus") + ' Add personal expense</button>')}
		<div id="personal-form-area"></div>
		<form id="personal-filters" class="toolbar"><input class="search-input" name="q" value="${escapeHtml(params.get("q") || "")}" placeholder="Search expenses" aria-label="Search personal expenses">
		<select class="filter-select" name="category"><option value="">All categories</option>${CATEGORIES.map(category => `<option value="${category}" ${params.get("category") === category ? "selected" : ""}>${category}</option>`).join("")}</select>
		<input class="filter-select" type="date" name="startDate" aria-label="Start date" value="${escapeHtml(params.get("startDate") || "")}">
		<input class="filter-select" type="date" name="endDate" aria-label="End date" value="${escapeHtml(params.get("endDate") || "")}">
		<select class="filter-select" name="sort"><option value="newest">Newest first</option><option value="oldest" ${params.get("sort") === "oldest" ? "selected" : ""}>Oldest first</option><option value="amount_desc" ${params.get("sort") === "amount_desc" ? "selected" : ""}>Amount: high to low</option><option value="amount_asc" ${params.get("sort") === "amount_asc" ? "selected" : ""}>Amount: low to high</option></select>
		<button class="button button-primary">Filter</button></form>
		<section class="panel">${expenses.length ? `<div class="table-wrap"><table class="data-table"><thead><tr><th>Expense</th><th>Category</th><th>Date</th><th>Payment method</th><th>Amount</th><th>Actions</th></tr></thead><tbody>${expenses.map(expense => `<tr><td><strong class="table-title">${escapeHtml(expense.title)}</strong>${expense.description ? `<span class="table-sub">${escapeHtml(expense.description)}</span>` : ""}</td><td>${escapeHtml(expense.category)}</td><td>${formatDate(expense.expenseDate)}</td><td>${escapeHtml(expense.paymentMethod)}</td><td class="amount">${money(expense.amount)}</td><td><button class="icon-button table-action" title="Edit" data-action="edit-personal" data-id="${expense.id}">${icon("edit")}</button><button class="icon-button table-action" title="Delete" data-action="delete-personal" data-id="${expense.id}">${icon("trash")}</button></td></tr>`).join("")}</tbody></table></div>` : emptyState("No personal expenses found", "Try changing the filters or add your first expense.")}</section>`;
}

async function renderPersonalForm(expense = null) {
	state.personalId = expense?.id || null;
	state.editingPersonal = expense;
	$("#page-content").innerHTML = `${pageHeading(expense ? "Edit personal expense" : "Add personal expense",
		"Keep everyday spending organized and easy to review.")}
		<section class="panel form-panel personal-form-panel"><div class="panel-head form-panel-head"><h2>${expense ? "Edit expense" : "New expense"}</h2><button class="icon-button" data-action="close-personal-form" aria-label="Close">${icon("close")}</button></div>
		<form id="personal-expense-form" class="form-grid">
			<label class="form-field">Expense title<input name="title" required maxlength="120" value="${escapeHtml(expense?.title || "")}" placeholder="e.g. Lunch"></label>
			<label class="form-field">Amount (₹)<input name="amount" type="number" min="0.01" step="0.01" required value="${expense?.amount ?? ""}" placeholder="0.00"></label>
			<label class="form-field">Category<select name="category" required>${CATEGORIES.map(category => `<option value="${category}" ${expense?.category === category ? "selected" : ""}>${category[0] + category.slice(1).toLowerCase()}</option>`).join("")}</select></label>
			<label class="form-field">Payment method<select name="paymentMethod" required>${PAYMENTS.map(method => `<option value="${method}" ${expense?.paymentMethod === method ? "selected" : ""}>${method[0] + method.slice(1).toLowerCase()}</option>`).join("")}</select></label>
			<label class="form-field">Expense date<input name="expenseDate" type="date" required value="${escapeHtml(expense?.expenseDate || today())}"></label>
			<label class="form-field">Description<input name="description" maxlength="1000" value="${escapeHtml(expense?.description || "")}" placeholder="Optional details"></label>
			<label class="form-field full-width">Notes<textarea name="notes" maxlength="1000" placeholder="Private notes (optional)">${escapeHtml(expense?.notes || "")}</textarea></label>
			<div class="form-actions full-width"><button class="button button-secondary" type="button" data-action="close-personal-form">Cancel</button><button class="button button-primary">${expense ? "Save changes" : "Add expense"}</button></div>
		</form></section>`;
	$("#page-content").focus({ preventScroll: true });
}

async function renderGroupExpenses() {
	const data = await api("/api/transactions?type=GROUP");
	$("#page-content").innerHTML = `${pageHeading("Group expenses", "Review shared expenses across every group.",
		'<button class="button button-primary" data-action="add-group-expense">' + icon("plus") + ' Add group expense</button>')}
		<section class="panel">${transactionTable(data.transactions)}</section>`;
}

async function renderGroups() {
	state.groups = await api("/api/groups");
	$("#page-content").innerHTML = `${pageHeading("My groups", "Groups keep shared plans and costs together.",
		'<button class="button button-primary" data-action="new-group">' + icon("plus") + ' Create group</button>')}
		<div id="create-group-area"></div><div class="group-card-grid">${state.groups.map(group => `<article class="group-card"><div class="group-card-head"><span class="group-emblem">${escapeHtml(group.name.slice(0, 1).toUpperCase())}</span><span class="member-pill">${group.members.length} members</span></div><h3>${escapeHtml(group.name)}</h3><p>${escapeHtml(group.description || "Shared expenses and group balances.")}</p><div class="group-meta"><span>Created ${formatDate(group.createdAt)}</span><span>${escapeHtml(group.createdBy.name)}</span></div><button class="button button-secondary" data-action="open-group" data-id="${group.id}">View group ${icon("arrow")}</button></article>`).join("") || emptyState("No groups yet", "Create a group to start splitting expenses.")}</div>`;
}

function renderCreateGroupForm() {
	$("#create-group-area").innerHTML = `<section class="panel form-panel"><div class="panel-head form-panel-head"><h2>Create a group</h2><button class="icon-button" data-action="cancel-group" aria-label="Cancel">${icon("close")}</button></div><form id="create-group-form" class="form-grid">
		<label class="form-field">Group name<input name="name" required maxlength="100" placeholder="e.g. Housemates"></label>
		<label class="form-field">Description<input name="description" maxlength="500" placeholder="Optional description"></label>
		<div class="form-actions full-width"><button class="button button-secondary" type="button" data-action="cancel-group">Cancel</button><button class="button button-primary">Create group</button></div>
	</form></section>`;
}

async function renderGroup() {
	const [group, expenses, balance] = await Promise.all([
		api(`/api/groups/${state.groupId}`),
		api(`/api/groups/${state.groupId}/expenses`),
		api(`/api/groups/${state.groupId}/balances`)
	]);
	const members = group.members.map(member => `<span class="member-pill">${escapeHtml(member.name)}${member.role === "OWNER" ? " · owner" : ""}</span>`).join("");
	const suggestions = balance.suggestions.map(item => `<div class="suggestion"><span class="suggestion-copy"><strong>${escapeHtml(item.payerName)}</strong> owes <strong>${escapeHtml(item.receiverName)}</strong></span><span class="amount">${money(item.amount)}</span></div>`).join("") || emptyState("All settled up", "This group has no outstanding balances.");
	$("#page-content").innerHTML = `${pageHeading(escapeHtml(group.name), escapeHtml(group.description || "Group expenses and balances"),
		'<button class="button button-secondary" data-action="edit-group">' + icon("edit") + ' Edit group</button><button class="button button-primary" data-action="add-group-expense">' + icon("plus") + ' Add group expense</button>')}
		<div id="group-edit-area"></div><div id="member-form-area"></div>
		<div class="content-grid"><section class="panel"><div class="panel-head"><h2>Members</h2><button class="inline-link" data-action="add-member">Add member</button></div><div class="panel-body"><div class="member-pills">${members}</div></div>
		<div class="panel-head"><h2>Group expenses</h2><span class="amount">${money(balance.totalExpenses)} total</span></div>${transactionTable(expenses.map(expense => ({ ...expense, category: "GROUP", type: "GROUP", date: expense.expenseDate, paidBy: expense.paidBy, sourceId: expense.id, id: `GROUP-${expense.id}` })), false)}</section>
		<section class="panel"><div class="panel-head"><h2>Who owes whom</h2><button class="inline-link" data-page="balances">All balances</button></div><div class="panel-body">${suggestions}</div><div class="panel-body"><button class="button button-danger" data-action="delete-group" data-id="${group.id}">Delete group</button></div></section></div>`;
}

async function renderGroupExpenseForm(groupId = state.groupId) {
	const groups = await api("/api/groups");
	state.groups = groups;
	if (!groupId && groups.length) groupId = groups[0].id;
	const group = groups.find(item => String(item.id) === String(groupId));
	if (!group) {
		$("#page-content").innerHTML = `${pageHeading("Add group expense", "Select a group to start sharing a cost.")}${emptyState("Create a group first", "Group expenses need a group and at least one member.", '<button class="button button-primary" data-action="new-group">Create group</button>')}`;
		return;
	}
	$("#page-content").innerHTML = `${pageHeading("Add group expense", `Split a shared cost in ${escapeHtml(group.name)}.`)}
		<section class="panel form-panel"><form id="group-expense-form" data-group-id="${group.id}"><div class="form-grid">
		<label class="form-field">Expense title<input name="title" required maxlength="120"></label>
		<label class="form-field">Amount (₹)<input name="amount" type="number" min="0.01" step="0.01" required></label>
		<label class="form-field">Paid by<select name="paidById" required>${group.members.map(member => `<option value="${member.id}">${escapeHtml(member.name)}</option>`).join("")}</select></label>
		<label class="form-field">Expense date<input name="expenseDate" type="date" required value="${today()}"></label>
		<label class="form-field">Split method<select name="splitMethod"><option value="EQUAL">Equal split</option><option value="CUSTOM">Custom amounts</option><option value="PERCENTAGE">Percentage split</option></select></label>
		<label class="form-field">Description<input name="description" maxlength="1000"></label>
		<div class="form-field full-width"><span>Participants and split shares</span><div id="participants" class="participant-list">${participantInputs(group.members, "EQUAL")}</div></div>
		<div class="form-actions full-width"><button class="button button-secondary" type="button" data-action="cancel-group-expense">Cancel</button><button class="button button-primary">Save shared expense</button></div>
		</div></form></section>`;
}

function participantInputs(members, method) {
	return members.map(member => `<label class="participant-option"><input type="checkbox" name="participantId" value="${member.id}" checked><span>${escapeHtml(member.name)}</span>
		${method === "CUSTOM" ? `<input type="number" name="share-${member.id}" min="0" step="0.01" placeholder="Amount">` : method === "PERCENTAGE" ? `<input type="number" name="share-${member.id}" min="0" max="100" step="0.01" placeholder="%">` : ""}</label>`).join("");
}

async function renderBalances() {
	const data = await api("/api/balances");
	const groups = data.groups.map(group => `<section class="panel" style="margin-top:15px"><div class="panel-head"><h2>${escapeHtml(group.groupName)}</h2><span class="amount">${money(group.totalExpenses)} spent</span></div><div class="panel-body"><div class="balance-list">
		${group.balances.map(member => `<div class="balance-row"><span class="avatar">${escapeHtml(member.name.slice(0, 1))}</span><span class="balance-detail"><strong>${escapeHtml(member.name)}</strong><small>${member.balance > 0 ? "should receive" : member.balance < 0 ? "owes" : "settled up"}</small></span><span class="balance-amount ${member.balance > 0 ? "positive" : member.balance < 0 ? "negative" : ""}">${money(Math.abs(member.balance))}</span></div>`).join("")}</div>
		${group.suggestions.length ? `<div class="suggestions-list">${group.suggestions.map(suggestion => `<div class="suggestion"><span class="suggestion-copy"><strong>${escapeHtml(suggestion.payerName)}</strong> owes <strong>${escapeHtml(suggestion.receiverName)}</strong></span><span class="amount">${money(suggestion.amount)}</span></div>`).join("")}</div>` : emptyState("All settled", "No outstanding balances in this group.")}</div></section>`).join("");
	$("#page-content").innerHTML = `${pageHeading("Balances", "See outstanding amounts and suggested payments.")}
		<section class="stats-grid">${statCard("You owe", data.totalYouOwe, "From your group balances", "wallet", "red")}${statCard("Others owe you", data.totalOwedToYou, "From your group balances", "arrows", "green")}${statCard("Net balance", data.netBalance, "Across all groups", "scale")}</section>
		${groups || `<section class="panel">${emptyState("No group balances yet", "Create a group and add a shared expense.")}</section>`}`;
}

async function renderAnalytics() {
	const data = await api("/api/analytics");
	$("#page-content").innerHTML = `${pageHeading("Personal analytics", "Understand your spending patterns over time.",
		'<button class="button button-secondary" data-page="personal">View expenses</button>')}
		<section class="stats-grid">${statCard("This month", data.totalThisMonth, "Personal expenses this month", "chart")}${statCard("This year", data.totalThisYear, "Personal expenses this year", "wallet")}${statCard("Daily average", data.averageDailySpending, "Month-to-date daily average", "scale")}</section>
		<div class="content-grid"><section class="panel"><div class="panel-head"><h2>Monthly comparison</h2><span class="panel-note">Last six months</span></div><div class="panel-body">${barChart(data.monthlyComparison, "amount", "month")}</div></section>
		<section class="panel"><div class="panel-head"><h2>Category breakdown</h2></div><div class="panel-body">${categoryChart(data.categoryBreakdown)}</div></section></div>
		<section class="panel" style="margin-top:16px"><div class="panel-head"><h2>Recent personal expenses</h2><span class="panel-note">Highest category this month: ${escapeHtml(data.highestSpendingCategory || "—")}</span></div>${data.recentExpenses.length ? `<div class="table-wrap"><table class="data-table"><thead><tr><th>Expense</th><th>Category</th><th>Date</th><th>Amount</th></tr></thead><tbody>${data.recentExpenses.map(expense => `<tr><td>${escapeHtml(expense.title)}</td><td>${escapeHtml(expense.category)}</td><td>${formatDate(expense.expenseDate)}</td><td class="amount">${money(expense.amount)}</td></tr>`).join("")}</tbody></table></div>` : emptyState("No personal expenses yet", "Add expenses to build your analytics.")}</section>`;
}

async function renderTransactions(query = "") {
	const params = new URLSearchParams(query);
	const data = await api(`/api/transactions${params.size ? `?${params}` : ""}`);
	$("#page-content").innerHTML = `${pageHeading("Transaction history", "Personal and shared activity in one searchable timeline.")}
		<form id="transaction-filters" class="toolbar"><input class="search-input" name="q" value="${escapeHtml(params.get("q") || "")}" placeholder="Search title or group">
		<select class="filter-select" name="type"><option value="">All transactions</option><option value="PERSONAL" ${params.get("type") === "PERSONAL" ? "selected" : ""}>Personal expenses</option><option value="GROUP" ${params.get("type") === "GROUP" ? "selected" : ""}>Group expenses</option></select>
		<select class="filter-select" name="category"><option value="">All categories</option>${CATEGORIES.map(category => `<option value="${category}" ${params.get("category") === category ? "selected" : ""}>${category}</option>`).join("")}<option value="GROUP" ${params.get("category") === "GROUP" ? "selected" : ""}>Group</option></select>
		<input class="filter-select" type="date" name="startDate" aria-label="Start date" value="${escapeHtml(params.get("startDate") || "")}">
		<input class="filter-select" type="date" name="endDate" aria-label="End date" value="${escapeHtml(params.get("endDate") || "")}">
		<select class="filter-select" name="sort"><option value="newest">Newest first</option><option value="oldest" ${params.get("sort") === "oldest" ? "selected" : ""}>Oldest first</option><option value="amount_desc" ${params.get("sort") === "amount_desc" ? "selected" : ""}>Amount: high to low</option><option value="amount_asc" ${params.get("sort") === "amount_asc" ? "selected" : ""}>Amount: low to high</option></select>
		<button class="button button-primary">Apply filters</button></form><section class="panel"><div class="panel-head"><h2>${data.totalCount} transactions</h2></div>${transactionTable(data.transactions)}</section>`;
}

async function renderSettlements() {
	const [settlements, balanceSummary, groups] = await Promise.all([
		api("/api/settlements"), api("/api/balances"), api("/api/groups")
	]);
	const history = settlements.map(item => `<div class="suggestion"><span class="suggestion-copy"><strong>${escapeHtml(item.payerName)}</strong> → <strong>${escapeHtml(item.receiverName)}</strong><br>${escapeHtml(item.groupName)} · ${formatDate(item.createdAt)}</span><span class="amount">${money(item.amount)}</span><span class="settlement-status ${item.status === "COMPLETED" ? "completed" : ""}">${escapeHtml(item.status)}</span>${item.status === "PENDING" ? `<button class="button button-secondary button-small" data-action="complete-settlement" data-id="${item.id}">Mark paid</button>` : ""}</div>`).join("");
	const suggestions = balanceSummary.groups.flatMap(group => group.suggestions.map(item => ({ ...item, groupId: group.groupId, groupName: group.groupName })));
	$("#page-content").innerHTML = `${pageHeading("Settlements", "Record payments and keep group balances up to date.")}
		<div class="content-grid"><section class="panel"><div class="panel-head"><h2>Record a payment</h2></div><div class="panel-body">
		<form id="settlement-form" class="stack-form"><label class="form-field">Group<select name="groupId" required>${groups.map(group => `<option value="${group.id}">${escapeHtml(group.name)}</option>`).join("")}</select></label>
		<label class="form-field">Payer<select name="payerId" required></select></label><label class="form-field">Receiver<select name="receiverId" required></select></label>
		<label class="form-field">Amount (₹)<input name="amount" type="number" min="0.01" step="0.01" required></label><button class="button button-primary">Record settlement</button></form>
		<div id="settlement-suggestions" class="suggestions-list">${suggestions.map(item => `<div class="suggestion"><span class="suggestion-copy">${escapeHtml(item.groupName)}: <strong>${escapeHtml(item.payerName)}</strong> → <strong>${escapeHtml(item.receiverName)}</strong></span><span class="amount">${money(item.amount)}</span><button class="inline-link" data-action="use-suggestion" data-group-id="${item.groupId}" data-payer-id="${item.payerId}" data-receiver-id="${item.receiverId}" data-amount="${item.amount}">Use</button></div>`).join("") || emptyState("No suggested payments", "Current group balances do not require a settlement.")}</div>
		</div></section><section class="panel"><div class="panel-head"><h2>Settlement history</h2></div><div class="panel-body">${history || emptyState("No settlements recorded", "Recorded payments appear here.")}</div></section></div>`;
	if (groups.length) await populateSettlementMembers(groups[0].id);
}

async function populateSettlementMembers(groupId) {
	const group = await api(`/api/groups/${groupId}`);
	const payer = $("#settlement-form select[name=payerId]");
	const receiver = $("#settlement-form select[name=receiverId]");
	const options = group.members.map(member => `<option value="${member.id}">${escapeHtml(member.name)}</option>`).join("");
	payer.innerHTML = options;
	receiver.innerHTML = options;
	if (group.members.length > 1) receiver.selectedIndex = 1;
}

function renderSettings() {
	const dark = localStorage.getItem("splitmate-theme") === "dark";
	$("#page-content").innerHTML = `${pageHeading("Settings", "Adjust your SplitMate workspace.")}
		<section class="panel form-panel"><div class="settings-row"><div><strong>Appearance</strong><small>Switch between a light and dark workspace.</small></div><label aria-label="Dark theme"><input id="theme-switch" class="switch" type="checkbox" ${dark ? "checked" : ""}></label></div>
		<div class="settings-row"><div><strong>Local single-user mode</strong><small>This installation opens directly without accounts or login.</small></div><span class="settlement-status completed">Enabled</span></div>
		<div class="settings-row"><div><strong>Data storage</strong><small>Expenses and groups are stored in the configured MySQL database.</small></div><span class="settlement-status">MySQL</span></div></section>`;
}

function setPage(page, value = null) {
	state.page = page;
	if (page === "group") state.groupId = value;
	if (page === "groupExpense") state.groupId = value;
	if (page === "personalForm") {
		state.personalId = value?.id || null;
		state.editingPersonal = value || null;
	}
	$("#sidebar").classList.remove("mobile-open");
	$("#sidebar-backdrop").classList.remove("visible");
	renderPage();
}

document.addEventListener("click", async event => {
	const pageButton = event.target.closest("[data-page]");
	if (pageButton) {
		event.preventDefault();
		setPage(pageButton.dataset.page);
		return;
	}
	const button = event.target.closest("[data-action]");
	if (!button) return;
	const { action, id } = button.dataset;
	try {
		if (action === "menu") {
			$("#sidebar").classList.toggle("mobile-open");
			$("#sidebar-backdrop").classList.toggle("visible");
		} else if (action === "collapse") {
			$("#app-shell").classList.toggle("sidebar-collapsed");
		} else if (action === "theme") {
			const dark = !document.body.classList.contains("dark");
			document.body.classList.toggle("dark", dark);
			localStorage.setItem("splitmate-theme", dark ? "dark" : "light");
		} else if (action === "refresh") {
			await renderPage();
		} else if (action === "add-personal") {
			state.personalId = null;
			state.editingPersonal = null;
			setPage("personalForm");
		} else if (action === "add-group-expense") {
			setPage("groupExpense", state.groupId);
		} else if (action === "new-group") {
			state.page = "groups";
			$("#page-title").textContent = PAGES.groups;
			await renderGroups();
			renderCreateGroupForm();
		} else if (action === "open-group") {
			setPage("group", Number(id));
		} else if (action === "edit-personal") {
			const expense = await api(`/api/personal-expenses/${id}`);
			setPage("personalForm", expense);
		} else if (action === "delete-personal") {
			if (confirm("Delete this personal expense?")) {
				await api(`/api/personal-expenses/${id}`, { method: "DELETE" });
				showToast("Personal expense deleted.");
				await renderPage();
			}
		} else if (action === "close-personal-form") {
			state.personalId = null;
			state.editingPersonal = null;
			setPage("personal");
		} else if (action === "cancel-group") {
			$("#create-group-area").innerHTML = "";
		} else if (action === "cancel-group-expense") {
			setPage(state.groupId ? "group" : "groupExpenses", state.groupId);
		} else if (action === "edit-group") {
			const group = await api(`/api/groups/${state.groupId}`);
			$("#group-edit-area").innerHTML = `<section class="panel form-panel"><form id="edit-group-form" class="form-grid"><label class="form-field">Group name<input name="name" required maxlength="100" value="${escapeHtml(group.name)}"></label><label class="form-field">Description<input name="description" maxlength="500" value="${escapeHtml(group.description || "")}"></label><div class="form-actions full-width"><button class="button button-primary">Save group</button></div></form></section>`;
		} else if (action === "add-member") {
			$("#member-form-area").innerHTML = `<section class="panel form-panel"><form id="member-form" class="toolbar"><input class="search-input" name="name" required maxlength="100" placeholder="Member name"><button class="button button-primary">Add member</button></form></section>`;
		} else if (action === "delete-group" && confirm("Delete this group and all its shared expenses?")) {
			await api(`/api/groups/${id}`, { method: "DELETE" });
			showToast("Group and shared expenses deleted.");
			setPage("groups");
		} else if (action === "complete-settlement") {
			await api(`/api/settlements/${id}/complete`, { method: "PATCH" });
			showToast("Settlement completed.");
			await renderPage();
		} else if (action === "use-suggestion") {
			$("#settlement-form select[name=groupId]").value = button.dataset.groupId;
			await populateSettlementMembers(button.dataset.groupId);
			$("#settlement-form select[name=payerId]").value = button.dataset.payerId;
			$("#settlement-form select[name=receiverId]").value = button.dataset.receiverId;
			$("#settlement-form input[name=amount]").value = button.dataset.amount;
		}
	} catch (error) {
		showToast(error.message, true);
	}
});

document.addEventListener("change", async event => {
	if (event.target.id === "theme-switch") {
		document.body.classList.toggle("dark", event.target.checked);
		localStorage.setItem("splitmate-theme", event.target.checked ? "dark" : "light");
	} else if (event.target.name === "splitMethod" && event.target.form?.id === "group-expense-form") {
		const group = await api(`/api/groups/${event.target.form.dataset.groupId}`);
		const selected = $$('input[name="participantId"]:checked').map(input => String(input.value));
		const members = group.members.filter(member => selected.includes(String(member.id)));
		$("#participants").innerHTML = participantInputs(members, event.target.value);
	} else if (event.target.name === "groupId" && event.target.form?.id === "settlement-form") {
		await populateSettlementMembers(event.target.value);
	}
});

document.addEventListener("submit", async event => {
	const form = event.target;
	if (!(form instanceof HTMLFormElement)) return;
	event.preventDefault();
	try {
		if (form.id === "personal-filters") {
			const values = Object.fromEntries(new FormData(form));
			const params = new URLSearchParams(Object.entries(values).filter(([, value]) => value));
			state.page = "personal";
			await renderPersonalExpenses(params.toString());
		} else if (form.id === "personal-expense-form") {
			const values = Object.fromEntries(new FormData(form));
			const method = state.personalId ? "PUT" : "POST";
			const path = state.personalId ? `/api/personal-expenses/${state.personalId}` : "/api/personal-expenses";
			await api(path, { method, body: JSON.stringify(values) });
			showToast(state.personalId ? "Expense updated." : "Personal expense added.");
			state.personalId = null;
			setPage("personal");
		} else if (form.id === "create-group-form") {
			const group = await api("/api/groups", { method: "POST", body: JSON.stringify(Object.fromEntries(new FormData(form))) });
			showToast("Group created.");
			setPage("group", group.id);
		} else if (form.id === "edit-group-form") {
			await api(`/api/groups/${state.groupId}`, { method: "PATCH", body: JSON.stringify(Object.fromEntries(new FormData(form))) });
			showToast("Group updated.");
			await renderGroup();
		} else if (form.id === "member-form") {
			await api(`/api/groups/${state.groupId}/members`, { method: "POST", body: JSON.stringify(Object.fromEntries(new FormData(form))) });
			showToast("Member added.");
			await renderGroup();
		} else if (form.id === "group-expense-form") {
			const values = Object.fromEntries(new FormData(form));
			const ids = $$('input[name="participantId"]:checked', form).map(input => Number(input.value));
			const splits = ids.map(userId => {
				const value = form.elements[`share-${userId}`]?.value;
				if (values.splitMethod === "CUSTOM") return { userId, amount: value };
				if (values.splitMethod === "PERCENTAGE") return { userId, percentage: value };
				return { userId };
			});
			const request = {
				title: values.title, amount: values.amount, paidById: Number(values.paidById),
				expenseDate: values.expenseDate, description: values.description,
				splitMethod: values.splitMethod, splits
			};
			await api(`/api/groups/${form.dataset.groupId}/expenses`, { method: "POST", body: JSON.stringify(request) });
			state.groupId = Number(form.dataset.groupId);
			showToast("Group expense added.");
			setPage("group", state.groupId);
		} else if (form.id === "transaction-filters") {
			const values = Object.fromEntries(new FormData(form));
			const params = new URLSearchParams(Object.entries(values).filter(([, value]) => value));
			state.page = "transactions";
			await renderTransactions(params.toString());
		} else if (form.id === "settlement-form") {
			const values = Object.fromEntries(new FormData(form));
			await api(`/api/groups/${values.groupId}/settlements`, {
				method: "POST",
				body: JSON.stringify({ payerId: Number(values.payerId), receiverId: Number(values.receiverId), amount: values.amount })
			});
			showToast("Settlement recorded as pending.");
			await renderSettlements();
		}
	} catch (error) {
		showToast(error.message, true);
	}
});

$$("[data-icon]").forEach(element => { element.innerHTML = icon(element.dataset.icon); });
if (localStorage.getItem("splitmate-theme") === "dark") document.body.classList.add("dark");
window.setTimeout(() => {
	$("#splash-screen").classList.add("splash-hidden");
	$("#app-shell").classList.remove("hidden");
	setTimeout(() => $("#splash-screen").remove(), 500);
	renderPage();
}, 3000);
