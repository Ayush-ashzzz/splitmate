package com.splitmate.splitmate.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class TransactionDtos {
	private TransactionDtos() { }

	public record Transaction(String id, Long sourceId, String title, BigDecimal amount, String category,
			LocalDate date, String type, String paymentMethod, String paidBy, Long groupId,
			String groupName, String splitMethod) { }

	public record Page(List<Transaction> transactions, long totalCount) { }
}
