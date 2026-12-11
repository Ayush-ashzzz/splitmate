package com.splitmate.splitmate.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.splitmate.splitmate.dto.PersonalExpenseDtos.AnalyticsResponse;
import com.splitmate.splitmate.dto.PersonalExpenseDtos.CategoryTotal;
import com.splitmate.splitmate.dto.PersonalExpenseDtos.ExpenseRequest;
import com.splitmate.splitmate.dto.PersonalExpenseDtos.ExpenseResponse;
import com.splitmate.splitmate.dto.PersonalExpenseDtos.MonthTotal;
import com.splitmate.splitmate.entity.PersonalExpense;
import com.splitmate.splitmate.exception.ApiException;
import com.splitmate.splitmate.repository.PersonalExpenseRepository;

@Service
public class PersonalExpenseService {
	private static final BigDecimal ZERO = new BigDecimal("0.00");
	private final PersonalExpenseRepository expenses;

	public PersonalExpenseService(PersonalExpenseRepository expenses) {
		this.expenses = expenses;
	}

	@Transactional
	public ExpenseResponse create(ExpenseRequest request) {
		return response(expenses.save(new PersonalExpense(request.title().trim(), request.amount(),
				normalize(request.category()), normalize(request.paymentMethod()), request.expenseDate(),
				normalize(request.description()), normalize(request.notes()))));
	}

	@Transactional(readOnly = true)
	public List<ExpenseResponse> list(String search, String category, LocalDate startDate, LocalDate endDate,
			String sort) {
		validateRange(startDate, endDate);
		List<PersonalExpense> results = new ArrayList<>(expenses.findAllByOrderByExpenseDateDescCreatedAtDesc());
		if (search != null && !search.isBlank()) {
			String query = search.trim().toLowerCase();
			results.removeIf(expense -> !expense.getTitle().toLowerCase().contains(query)
					&& (expense.getDescription() == null || !expense.getDescription().toLowerCase().contains(query))
					&& (expense.getNotes() == null || !expense.getNotes().toLowerCase().contains(query)));
		}
		if (category != null && !category.isBlank()) {
			results.removeIf(expense -> !expense.getCategory().equalsIgnoreCase(category.trim()));
		}
		if (startDate != null) results.removeIf(expense -> expense.getExpenseDate().isBefore(startDate));
		if (endDate != null) results.removeIf(expense -> expense.getExpenseDate().isAfter(endDate));
		switch (sort == null ? "newest" : sort.toLowerCase()) {
			case "oldest" -> results.sort(Comparator.comparing(PersonalExpense::getExpenseDate)
					.thenComparing(PersonalExpense::getCreatedAt));
			case "amount_asc" -> results.sort(Comparator.comparing(PersonalExpense::getAmount));
			case "amount_desc" -> results.sort(Comparator.comparing(PersonalExpense::getAmount).reversed());
			default -> results.sort(Comparator.comparing(PersonalExpense::getExpenseDate).reversed()
					.thenComparing(PersonalExpense::getCreatedAt, Comparator.reverseOrder()));
		}
		return results.stream().map(this::response).toList();
	}

	@Transactional(readOnly = true)
	public ExpenseResponse get(Long id) {
		return expenses.findById(id).map(this::response)
				.orElseThrow(() -> ApiException.notFound("Personal expense not found."));
	}

	@Transactional
	public ExpenseResponse update(Long id, ExpenseRequest request) {
		PersonalExpense expense = expenses.findById(id)
				.orElseThrow(() -> ApiException.notFound("Personal expense not found."));
		expense.update(request.title().trim(), request.amount(), normalize(request.category()),
				normalize(request.paymentMethod()), request.expenseDate(), normalize(request.description()),
				normalize(request.notes()));
		return response(expense);
	}

	@Transactional
	public void delete(Long id) {
		PersonalExpense expense = expenses.findById(id)
				.orElseThrow(() -> ApiException.notFound("Personal expense not found."));
		expenses.delete(expense);
	}

	@Transactional(readOnly = true)
	public AnalyticsResponse analytics(LocalDate today) {
		YearMonth currentMonth = YearMonth.from(today);
		LocalDate monthStart = currentMonth.atDay(1);
		LocalDate yearStart = today.withDayOfYear(1);
		List<PersonalExpense> all = expenses.findAllByOrderByExpenseDateDescCreatedAtDesc();
		List<PersonalExpense> month = all.stream().filter(expense -> !expense.getExpenseDate().isBefore(monthStart)
				&& !expense.getExpenseDate().isAfter(today)).toList();
		BigDecimal monthTotal = sum(month);
		BigDecimal yearTotal = sum(all.stream().filter(expense -> !expense.getExpenseDate().isBefore(yearStart)
				&& !expense.getExpenseDate().isAfter(today)).toList());
		Map<String, CategoryAccumulator> categoryTotals = new LinkedHashMap<>();
		for (PersonalExpense expense : month) {
			CategoryAccumulator accumulator = categoryTotals.computeIfAbsent(expense.getCategory(),
					ignored -> new CategoryAccumulator());
			accumulator.total = accumulator.total.add(expense.getAmount());
			accumulator.count++;
		}
		List<CategoryTotal> categoryBreakdown = categoryTotals.entrySet().stream()
				.map(entry -> new CategoryTotal(entry.getKey(), money(entry.getValue().total), entry.getValue().count))
				.sorted(Comparator.comparing(CategoryTotal::amount).reversed()).toList();
		String highestCategory = categoryBreakdown.isEmpty() ? null : categoryBreakdown.get(0).category();
		List<MonthTotal> monthly = new ArrayList<>();
		for (int offset = 5; offset >= 0; offset--) {
			YearMonth monthKey = currentMonth.minusMonths(offset);
			BigDecimal total = sum(all.stream().filter(expense -> YearMonth.from(expense.getExpenseDate())
					.equals(monthKey)).toList());
			monthly.add(new MonthTotal(monthKey.toString(), total));
		}
		BigDecimal average = today.getDayOfMonth() == 0 ? ZERO
				: monthTotal.divide(BigDecimal.valueOf(today.getDayOfMonth()), 2, RoundingMode.HALF_UP);
		return new AnalyticsResponse(monthTotal, yearTotal, average, highestCategory,
				all.stream().limit(5).map(this::response).toList(), categoryBreakdown, monthly);
	}

	public BigDecimal totalAll() {
		return money(sum(expenses.findAllByOrderByExpenseDateDescCreatedAtDesc()));
	}

	private void validateRange(LocalDate startDate, LocalDate endDate) {
		if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
			throw ApiException.badRequest("Start date must be on or before end date.");
		}
	}

	private BigDecimal sum(List<PersonalExpense> values) {
		return money(values.stream().map(PersonalExpense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
	}

	private BigDecimal money(BigDecimal value) {
		return value.setScale(2, RoundingMode.HALF_UP);
	}

	private ExpenseResponse response(PersonalExpense expense) {
		return new ExpenseResponse(expense.getId(), expense.getTitle(), expense.getAmount(), expense.getCategory(),
				expense.getPaymentMethod(), expense.getExpenseDate(), expense.getDescription(), expense.getNotes(),
				expense.getCreatedAt(), expense.getUpdatedAt());
	}

	private String normalize(String value) {
		return value == null || value.isBlank() ? null : value.trim().toUpperCase();
	}

	private static class CategoryAccumulator {
		private BigDecimal total = BigDecimal.ZERO;
		private long count;
	}
}
