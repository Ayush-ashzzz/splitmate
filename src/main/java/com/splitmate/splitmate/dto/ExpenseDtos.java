package com.splitmate.splitmate.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class ExpenseDtos {
	private ExpenseDtos() { }

	public record SplitInput(@NotNull Long userId,
			@DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal amount,
			@DecimalMin("0.00") @Digits(integer = 5, fraction = 2) BigDecimal percentage) { }

	public record CreateExpenseRequest(
			@NotBlank @Size(max = 120) String title,
			@NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
			@NotNull Long paidById,
			@NotNull LocalDate expenseDate,
			@Size(max = 1000) String description,
			@NotBlank @Pattern(regexp = "(?i)EQUAL|CUSTOM|PERCENTAGE") String splitMethod,
			@NotNull @Size(min = 1) List<@Valid SplitInput> splits) { }

	public record SplitResponse(Long userId, String name, BigDecimal amount) { }
	public record ExpenseResponse(Long id, String title, BigDecimal amount, Long groupId, String groupName,
			Long paidById, String paidBy, Long createdById, LocalDate expenseDate, String description,
			String splitMethod, Instant createdAt, List<SplitResponse> splits) { }
	public record TransactionResponse(Long id, String title, BigDecimal amount, String paidBy,
			String groupName, Long groupId, LocalDate expenseDate, String splitMethod) { }
}
