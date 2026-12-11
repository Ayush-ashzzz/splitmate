package com.splitmate.splitmate.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.splitmate.splitmate.dto.BalanceDtos.BalanceSummary;
import com.splitmate.splitmate.dto.BalanceDtos.GroupBalanceResponse;
import com.splitmate.splitmate.dto.BalanceDtos.MemberBalance;
import com.splitmate.splitmate.dto.BalanceDtos.TransferSuggestion;
import com.splitmate.splitmate.entity.Expense;
import com.splitmate.splitmate.entity.ExpenseGroup;
import com.splitmate.splitmate.entity.ExpenseSplit;
import com.splitmate.splitmate.entity.GroupMember;
import com.splitmate.splitmate.entity.Settlement;
import com.splitmate.splitmate.entity.User;
import com.splitmate.splitmate.exception.ApiException;
import com.splitmate.splitmate.repository.ExpenseGroupRepository;
import com.splitmate.splitmate.repository.ExpenseRepository;
import com.splitmate.splitmate.repository.ExpenseSplitRepository;
import com.splitmate.splitmate.repository.GroupMemberRepository;
import com.splitmate.splitmate.repository.SettlementRepository;

@Service
public class BalanceService {
	private static final BigDecimal ZERO = new BigDecimal("0.00");

	private final ExpenseGroupRepository groups;
	private final GroupMemberRepository members;
	private final ExpenseRepository expenses;
	private final ExpenseSplitRepository splits;
	private final SettlementRepository settlements;

	public BalanceService(ExpenseGroupRepository groups, GroupMemberRepository members, ExpenseRepository expenses,
			ExpenseSplitRepository splits, SettlementRepository settlements) {
		this.groups = groups;
		this.members = members;
		this.expenses = expenses;
		this.splits = splits;
		this.settlements = settlements;
	}

	@Transactional(readOnly = true)
	public GroupBalanceResponse groupBalances(Long groupId, User actor) {
		ExpenseGroup group = groups.findById(groupId)
				.orElseThrow(() -> ApiException.notFound("Group not found."));
		return calculate(group);
	}

	@Transactional(readOnly = true)
	public BalanceSummary summary(User actor) {
		List<GroupBalanceResponse> groupBalances = groups.findAllByOrderByCreatedAtDesc()
				.stream().map(this::calculate).toList();
		BigDecimal owes = ZERO;
		BigDecimal owed = ZERO;
		for (GroupBalanceResponse group : groupBalances) {
			for (MemberBalance balance : group.balances()) {
				if (balance.userId().equals(actor.getId())) {
					owes = owes.add(balance.owes());
					owed = owed.add(balance.owed());
				}
			}
		}
		return new BalanceSummary(money(owes), money(owed), money(owed.subtract(owes)), groupBalances);
	}

	@Transactional(readOnly = true)
	public BigDecimal amountOwedBetween(Long groupId, Long payerId, Long receiverId, boolean reservePending) {
		ExpenseGroup group = groups.findById(groupId).orElseThrow(() -> ApiException.notFound("Group not found."));
		Map<Long, BigDecimal> balanceByUser = new LinkedHashMap<>();
		calculate(group).balances().forEach(balance -> balanceByUser.put(balance.userId(), balance.balance()));
		BigDecimal payerBalance = balanceByUser.getOrDefault(payerId, ZERO);
		BigDecimal receiverBalance = balanceByUser.getOrDefault(receiverId, ZERO);
		BigDecimal owed = payerBalance.signum() < 0 && receiverBalance.signum() > 0
				? payerBalance.negate().min(receiverBalance) : ZERO;
		for (Settlement settlement : settlements.findByGroupIdOrderByCreatedAtDesc(groupId)) {
			if (reservePending && settlement.getStatus().equals("PENDING")
					&& settlement.getPayer().getId().equals(payerId)
					&& settlement.getReceiver().getId().equals(receiverId)) {
				owed = owed.subtract(settlement.getAmount());
			}
		}
		return money(owed.max(ZERO));
	}

	private GroupBalanceResponse calculate(ExpenseGroup group) {
		List<GroupMember> groupMembers = members.findByGroupIdOrderByJoinedAtAsc(group.getId());
		Map<Long, User> usersById = new LinkedHashMap<>();
		Map<Long, BigDecimal> netByUser = new LinkedHashMap<>();
		groupMembers.forEach(member -> {
			usersById.put(member.getUser().getId(), member.getUser());
			netByUser.put(member.getUser().getId(), ZERO);
		});
		List<Expense> groupExpenses = expenses.findByGroupIdOrderByExpenseDateDescCreatedAtDesc(group.getId());
		BigDecimal totalExpenses = ZERO;
		for (Expense expense : groupExpenses) {
			totalExpenses = totalExpenses.add(expense.getAmount());
			netByUser.computeIfPresent(expense.getPaidBy().getId(),
					(id, current) -> current.add(expense.getAmount()));
			for (ExpenseSplit split : splits.findByExpenseIdOrderByUserIdAsc(expense.getId())) {
				netByUser.computeIfPresent(split.getUser().getId(),
						(id, current) -> current.subtract(split.getAmount()));
			}
		}
		for (Settlement settlement : settlements.findByGroupIdOrderByCreatedAtDesc(group.getId())) {
			if (settlement.getStatus().equals("COMPLETED")) {
				netByUser.computeIfPresent(settlement.getPayer().getId(),
						(id, current) -> current.add(settlement.getAmount()));
				netByUser.computeIfPresent(settlement.getReceiver().getId(),
						(id, current) -> current.subtract(settlement.getAmount()));
			}
		}
		List<MemberBalance> balances = groupMembers.stream().map(member -> {
			BigDecimal balance = money(netByUser.get(member.getUser().getId()));
			return new MemberBalance(member.getUser().getId(), member.getUser().getName(), balance,
					money(balance.signum() < 0 ? balance.negate() : ZERO),
					money(balance.signum() > 0 ? balance : ZERO));
		}).toList();
		return new GroupBalanceResponse(group.getId(), group.getName(), money(totalExpenses), balances,
				simplify(netByUser, usersById));
	}

	private List<TransferSuggestion> simplify(Map<Long, BigDecimal> netByUser, Map<Long, User> usersById) {
		List<Position> debtors = new ArrayList<>();
		List<Position> creditors = new ArrayList<>();
		netByUser.forEach((userId, balance) -> {
			if (balance.signum() < 0) debtors.add(new Position(userId, balance.negate()));
			if (balance.signum() > 0) creditors.add(new Position(userId, balance));
		});
		debtors.sort(Comparator.comparing(Position::userId));
		creditors.sort(Comparator.comparing(Position::userId));
		List<TransferSuggestion> suggestions = new ArrayList<>();
		int debtorIndex = 0;
		int creditorIndex = 0;
		while (debtorIndex < debtors.size() && creditorIndex < creditors.size()) {
			Position debtor = debtors.get(debtorIndex);
			Position creditor = creditors.get(creditorIndex);
			BigDecimal amount = money(debtor.amount().min(creditor.amount()));
			if (amount.signum() > 0) {
				suggestions.add(new TransferSuggestion(debtor.userId(), usersById.get(debtor.userId()).getName(),
						creditor.userId(), usersById.get(creditor.userId()).getName(), amount));
			}
			debtors.set(debtorIndex, new Position(debtor.userId(), debtor.amount().subtract(amount)));
			creditors.set(creditorIndex, new Position(creditor.userId(), creditor.amount().subtract(amount)));
			if (debtors.get(debtorIndex).amount().signum() == 0) debtorIndex++;
			if (creditors.get(creditorIndex).amount().signum() == 0) creditorIndex++;
		}
		return suggestions;
	}

	private BigDecimal money(BigDecimal amount) {
		return amount.setScale(2, RoundingMode.HALF_UP);
	}

	private record Position(Long userId, BigDecimal amount) { }
}
