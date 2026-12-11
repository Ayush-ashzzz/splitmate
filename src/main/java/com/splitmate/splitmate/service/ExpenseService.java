package com.splitmate.splitmate.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.splitmate.splitmate.dto.ExpenseDtos.CreateExpenseRequest;
import com.splitmate.splitmate.dto.ExpenseDtos.ExpenseResponse;
import com.splitmate.splitmate.dto.ExpenseDtos.SplitResponse;
import com.splitmate.splitmate.dto.ExpenseDtos.TransactionResponse;
import com.splitmate.splitmate.entity.Expense;
import com.splitmate.splitmate.entity.ExpenseGroup;
import com.splitmate.splitmate.entity.ExpenseSplit;
import com.splitmate.splitmate.entity.GroupMember;
import com.splitmate.splitmate.entity.User;
import com.splitmate.splitmate.exception.ApiException;
import com.splitmate.splitmate.repository.ExpenseGroupRepository;
import com.splitmate.splitmate.repository.ExpenseRepository;
import com.splitmate.splitmate.repository.ExpenseSplitRepository;
import com.splitmate.splitmate.repository.GroupMemberRepository;
import com.splitmate.splitmate.repository.UserRepository;

@Service
public class ExpenseService {
	private final ExpenseRepository expenses;
	private final ExpenseSplitRepository splits;
	private final ExpenseGroupRepository groups;
	private final GroupMemberRepository members;
	private final UserRepository users;
	private final MoneySplitCalculator calculator;

	public ExpenseService(ExpenseRepository expenses, ExpenseSplitRepository splits, ExpenseGroupRepository groups,
			GroupMemberRepository members, UserRepository users, MoneySplitCalculator calculator) {
		this.expenses = expenses;
		this.splits = splits;
		this.groups = groups;
		this.members = members;
		this.users = users;
		this.calculator = calculator;
	}

	@Transactional
	public ExpenseResponse create(Long groupId, CreateExpenseRequest request, User actor) {
		ExpenseGroup group = groups.findById(groupId).orElseThrow(() -> ApiException.notFound("Group not found."));
		List<GroupMember> groupMembers = members.findByGroupIdOrderByJoinedAtAsc(groupId);
		Set<Long> memberIds = groupMembers.stream().map(member -> member.getUser().getId()).collect(Collectors.toSet());
		if (!memberIds.contains(request.paidById()) || request.splits().stream()
				.anyMatch(split -> !memberIds.contains(split.userId()))) {
			throw ApiException.badRequest("The payer and all participants must belong to this group.");
		}
		User paidBy = users.findById(request.paidById())
				.orElseThrow(() -> ApiException.badRequest("The selected payer does not exist."));
		Map<Long, BigDecimal> calculated = calculator.calculate(request.amount(), request.splitMethod(),
				request.splits());
		Expense expense = expenses.save(new Expense(request.title().trim(), request.amount(), group, paidBy, actor,
				request.expenseDate(), normalize(request.description()), request.splitMethod().toUpperCase()));
		calculated.forEach((userId, amount) -> splits.save(new ExpenseSplit(expense,
				users.getReferenceById(userId), amount)));
		return toResponse(expense);
	}

	@Transactional(readOnly = true)
	public List<ExpenseResponse> listByGroup(Long groupId, User actor) {
		if (!groups.existsById(groupId)) throw ApiException.notFound("Group not found.");
		return expenses.findByGroupIdOrderByExpenseDateDescCreatedAtDesc(groupId).stream()
				.map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public ExpenseResponse get(Long expenseId, User actor) {
		Expense expense = expenses.findById(expenseId)
				.orElseThrow(() -> ApiException.notFound("Expense not found."));
		return toResponse(expense);
	}

	@Transactional
	public void delete(Long expenseId, User actor) {
		Expense expense = expenses.findById(expenseId)
				.orElseThrow(() -> ApiException.notFound("Expense not found."));
		expenses.delete(expense);
	}

	@Transactional(readOnly = true)
	public List<TransactionResponse> history(User actor, String search, Long groupId, String splitMethod, String sort) {
		List<Expense> results = expenses.findAllByOrderByExpenseDateDescCreatedAtDesc()
				.stream().filter(expense -> groupId == null || expense.getGroup().getId().equals(groupId))
				.filter(expense -> splitMethod == null || splitMethod.isBlank()
						|| expense.getSplitMethod().equalsIgnoreCase(splitMethod))
				.filter(expense -> search == null || search.isBlank()
						|| expense.getTitle().toLowerCase().contains(search.trim().toLowerCase())
						|| expense.getGroup().getName().toLowerCase().contains(search.trim().toLowerCase()))
				.collect(Collectors.toList());
		if ("oldest".equalsIgnoreCase(sort)) {
			results.sort(java.util.Comparator.comparing(Expense::getExpenseDate)
					.thenComparing(Expense::getCreatedAt));
		} else if ("amount_asc".equalsIgnoreCase(sort)) {
			results.sort(java.util.Comparator.comparing(Expense::getAmount));
		} else if ("amount_desc".equalsIgnoreCase(sort)) {
			results.sort(java.util.Comparator.comparing(Expense::getAmount).reversed());
		}
		return results.stream().map(expense -> new TransactionResponse(expense.getId(), expense.getTitle(),
				expense.getAmount(), expense.getPaidBy().getName(), expense.getGroup().getName(),
				expense.getGroup().getId(), expense.getExpenseDate(), expense.getSplitMethod())).toList();
	}

	private ExpenseResponse toResponse(Expense expense) {
		List<SplitResponse> splitResponses = splits.findByExpenseIdOrderByUserIdAsc(expense.getId()).stream()
				.map(split -> new SplitResponse(split.getUser().getId(), split.getUser().getName(), split.getAmount()))
				.toList();
		return new ExpenseResponse(expense.getId(), expense.getTitle(), expense.getAmount(),
				expense.getGroup().getId(), expense.getGroup().getName(), expense.getPaidBy().getId(),
				expense.getPaidBy().getName(), expense.getCreatedBy().getId(), expense.getExpenseDate(),
				expense.getDescription(), expense.getSplitMethod(), expense.getCreatedAt(), splitResponses);
	}

	private String normalize(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
