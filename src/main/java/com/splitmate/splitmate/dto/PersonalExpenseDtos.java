package com.splitmate.splitmate.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class PersonalExpenseDtos {
	private PersonalExpenseDtos() { }

	public record ExpenseRequest(
			@NotBlank @Size(max = 120) String title,
			@NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
			@NotBlank @Pattern(regexp = "(?i)FOOD|SHOPPING|TRAVEL|TRANSPORTATION|ENTERTAINMENT|EDUCATION|HEALTH|BILLS|GROCERIES|OTHER") String category,
			@NotBlank @Pattern(regexp = "(?i)CASH|UPI|DEBIT CARD|CREDIT CARD|NET BANKING|OTHER") String paymentMethod,
			@NotNull LocalDate expenseDate,
			@Size(max = 1000) String description,
			@Size(max = 1000) String notes) { }

	public record ExpenseResponse(Long id, String title, BigDecimal amount, String category,
			String paymentMethod, LocalDate expenseDate, String description, String notes,
			Instant createdAt, Instant updatedAt) { }

	public record CategoryTotal(String category, BigDecimal amount, long count) { }
	public record MonthTotal(String month, BigDecimal amount) { }
	public record AnalyticsResponse(BigDecimal totalThisMonth, BigDecimal totalThisYear,
			BigDecimal averageDailySpending, String highestSpendingCategory,
			List<ExpenseResponse> recentExpenses, List<CategoryTotal> categoryBreakdown,
			List<MonthTotal> monthlyComparison) { }
	public record DashboardResponse(BigDecimal personalExpenses, BigDecimal groupExpenses,
			BigDecimal totalMoneyPaid, BigDecimal totalMoneyOwe, BigDecimal totalMoneyOwed,
			BigDecimal monthlySpending, List<TransactionDtos.Transaction> recentTransactions,
			List<CategoryTotal> categoryBreakdown, List<MonthTotal> monthlySpendingChart) { }
}
