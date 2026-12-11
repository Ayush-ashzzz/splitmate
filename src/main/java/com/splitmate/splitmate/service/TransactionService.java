package com.splitmate.splitmate.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.splitmate.splitmate.dto.TransactionDtos.Page;
import com.splitmate.splitmate.dto.TransactionDtos.Transaction;
import com.splitmate.splitmate.entity.Expense;
import com.splitmate.splitmate.entity.PersonalExpense;
import com.splitmate.splitmate.exception.ApiException;
import com.splitmate.splitmate.repository.ExpenseRepository;
import com.splitmate.splitmate.repository.PersonalExpenseRepository;

@Service
public class TransactionService {
	private final PersonalExpenseRepository personalExpenses;
	private final ExpenseRepository groupExpenses;

	public TransactionService(PersonalExpenseRepository personalExpenses, ExpenseRepository groupExpenses) {
		this.personalExpenses = personalExpenses;
		this.groupExpenses = groupExpenses;
	}

	@Transactional(readOnly = true)
	public Page list(String type, String category, String search, LocalDate startDate, LocalDate endDate,
			String sort) {
		if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
			throw ApiException.badRequest("Start date must be on or before end date.");
		}
		String selectedType = type == null || type.isBlank() ? "ALL" : type.trim().toUpperCase();
		if (!List.of("ALL", "PERSONAL", "GROUP").contains(selectedType)) {
			throw ApiException.badRequest("Transaction type must be ALL, PERSONAL, or GROUP.");
		}
		List<Transaction> transactions = new ArrayList<>();
		if (selectedType.equals("ALL") || selectedType.equals("PERSONAL")) {
			personalExpenses.findAllByOrderByExpenseDateDescCreatedAtDesc().stream()
					.map(this::personalTransaction).forEach(transactions::add);
		}
		if (selectedType.equals("ALL") || selectedType.equals("GROUP")) {
			groupExpenses.findAllByOrderByExpenseDateDescCreatedAtDesc().stream()
					.map(this::groupTransaction).forEach(transactions::add);
		}
		if (category != null && !category.isBlank()) {
			transactions.removeIf(transaction -> !transaction.category().equalsIgnoreCase(category.trim()));
		}
		if (search != null && !search.isBlank()) {
			String query = search.trim().toLowerCase();
			transactions.removeIf(transaction -> !transaction.title().toLowerCase().contains(query)
					&& (transaction.groupName() == null || !transaction.groupName().toLowerCase().contains(query)));
		}
		if (startDate != null) transactions.removeIf(transaction -> transaction.date().isBefore(startDate));
		if (endDate != null) transactions.removeIf(transaction -> transaction.date().isAfter(endDate));
		switch (sort == null ? "newest" : sort.toLowerCase()) {
			case "oldest" -> transactions.sort(Comparator.comparing(Transaction::date)
					.thenComparing(Transaction::id));
			case "amount_asc" -> transactions.sort(Comparator.comparing(Transaction::amount));
			case "amount_desc" -> transactions.sort(Comparator.comparing(Transaction::amount).reversed());
			default -> transactions.sort(Comparator.comparing(Transaction::date).reversed()
					.thenComparing(Transaction::id, Comparator.reverseOrder()));
		}
		return new Page(transactions, transactions.size());
	}

	private Transaction personalTransaction(PersonalExpense expense) {
		return new Transaction("PERSONAL-" + expense.getId(), expense.getId(), expense.getTitle(),
				expense.getAmount(), expense.getCategory(), expense.getExpenseDate(), "PERSONAL",
				expense.getPaymentMethod(), "You", null, null, null);
	}

	private Transaction groupTransaction(Expense expense) {
		return new Transaction("GROUP-" + expense.getId(), expense.getId(), expense.getTitle(),
				expense.getAmount(), "GROUP", expense.getExpenseDate(), "GROUP", null,
				expense.getPaidBy().getName(), expense.getGroup().getId(), expense.getGroup().getName(),
				expense.getSplitMethod());
	}
}
