package com.splitmate.splitmate.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.splitmate.splitmate.dto.PersonalExpenseDtos.AnalyticsResponse;
import com.splitmate.splitmate.dto.PersonalExpenseDtos.CategoryTotal;
import com.splitmate.splitmate.dto.PersonalExpenseDtos.DashboardResponse;
import com.splitmate.splitmate.dto.PersonalExpenseDtos.MonthTotal;
import com.splitmate.splitmate.dto.TransactionDtos.Transaction;
import com.splitmate.splitmate.entity.User;
import com.splitmate.splitmate.repository.ExpenseRepository;

@Service
public class DashboardService {
	private final PersonalExpenseService personalExpenses;
	private final BalanceService balances;
	private final ExpenseRepository groupExpenses;
	private final TransactionService transactions;

	public DashboardService(PersonalExpenseService personalExpenses, BalanceService balances,
			ExpenseRepository groupExpenses, TransactionService transactions) {
		this.personalExpenses = personalExpenses;
		this.balances = balances;
		this.groupExpenses = groupExpenses;
		this.transactions = transactions;
	}

	@Transactional(readOnly = true)
	public DashboardResponse dashboard(User localUser) {
		AnalyticsResponse analytics = personalExpenses.analytics(java.time.LocalDate.now());
		var balance = balances.summary(localUser);
		BigDecimal groupTotal = balance.groups().stream().map(group -> group.totalExpenses())
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal groupPaid = groupExpenses.findAllByOrderByExpenseDateDescCreatedAtDesc().stream()
				.filter(expense -> expense.getPaidBy().getId().equals(localUser.getId()))
				.map(expense -> expense.getAmount()).reduce(BigDecimal.ZERO, BigDecimal::add);
		List<Transaction> recent = transactions.list("ALL", null, null, null, null, "newest")
				.transactions().stream().limit(6).toList();
		return new DashboardResponse(personalExpenses.totalAll(), groupTotal,
				personalExpenses.totalAll().add(groupPaid), balance.totalYouOwe(), balance.totalOwedToYou(),
				analytics.totalThisMonth(), recent, analytics.categoryBreakdown(), analytics.monthlyComparison());
	}
}
