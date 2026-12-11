package com.splitmate.splitmate.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class BalanceDtos {
	private BalanceDtos() { }

	public record MemberBalance(Long userId, String name, BigDecimal balance, BigDecimal owes, BigDecimal owed) { }
	public record TransferSuggestion(Long payerId, String payerName, Long receiverId, String receiverName,
			BigDecimal amount) { }
	public record GroupBalanceResponse(Long groupId, String groupName, BigDecimal totalExpenses,
			List<MemberBalance> balances, List<TransferSuggestion> suggestions) { }
	public record BalanceSummary(BigDecimal totalYouOwe, BigDecimal totalOwedToYou, BigDecimal netBalance,
			List<GroupBalanceResponse> groups) { }
	public record SettlementRequest(Long payerId, Long receiverId, BigDecimal amount) { }
	public record SettlementResponse(Long id, Long groupId, String groupName, Long payerId, String payerName,
			Long receiverId, String receiverName, BigDecimal amount, String status, Instant createdAt,
			Instant completedAt) { }
	public record DashboardResponse(BigDecimal totalYouOwe, BigDecimal totalOwedToYou, BigDecimal netBalance,
			List<GroupDtos.GroupResponse> groups, List<ExpenseDtos.TransactionResponse> recentExpenses,
			List<SettlementResponse> recentSettlements) { }
}
