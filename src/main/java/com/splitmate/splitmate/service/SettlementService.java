package com.splitmate.splitmate.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.splitmate.splitmate.dto.BalanceDtos.SettlementRequest;
import com.splitmate.splitmate.dto.BalanceDtos.SettlementResponse;
import com.splitmate.splitmate.entity.ExpenseGroup;
import com.splitmate.splitmate.entity.GroupMember;
import com.splitmate.splitmate.entity.Settlement;
import com.splitmate.splitmate.entity.User;
import com.splitmate.splitmate.exception.ApiException;
import com.splitmate.splitmate.repository.ExpenseGroupRepository;
import com.splitmate.splitmate.repository.GroupMemberRepository;
import com.splitmate.splitmate.repository.SettlementRepository;
import com.splitmate.splitmate.repository.UserRepository;

@Service
public class SettlementService {
	private final SettlementRepository settlements;
	private final ExpenseGroupRepository groups;
	private final GroupMemberRepository members;
	private final UserRepository users;
	private final BalanceService balances;

	public SettlementService(SettlementRepository settlements, ExpenseGroupRepository groups,
			GroupMemberRepository members, UserRepository users, BalanceService balances) {
		this.settlements = settlements;
		this.groups = groups;
		this.members = members;
		this.users = users;
		this.balances = balances;
	}

	@Transactional(readOnly = true)
	public List<SettlementResponse> list(User actor) {
		return settlements.findAllByOrderByCreatedAtDesc().stream()
				.map(this::toResponse).toList();
	}

	@Transactional
	public SettlementResponse create(Long groupId, SettlementRequest request, User actor) {
		if (request.receiverId() == null || request.amount() == null || request.amount().signum() <= 0
				|| request.amount().scale() > 2) {
			throw ApiException.badRequest("A valid receiver and positive amount with at most two decimal places are required.");
		}
		ExpenseGroup group = groups.findById(groupId)
				.orElseThrow(() -> ApiException.notFound("Group not found."));
		Long payerId = request.payerId() == null ? actor.getId() : request.payerId();
		if (payerId.equals(request.receiverId())) {
			throw ApiException.badRequest("You cannot settle a balance with yourself.");
		}
		if (!members.existsByGroupIdAndUserId(groupId, request.receiverId())
				|| !members.existsByGroupIdAndUserId(groupId, payerId)) {
			throw ApiException.badRequest("The payer and receiver must be members of this group.");
		}
		User payer = users.findById(payerId)
				.orElseThrow(() -> ApiException.badRequest("The selected payer does not exist."));
		User receiver = users.findById(request.receiverId())
				.orElseThrow(() -> ApiException.badRequest("The selected receiver does not exist."));
		BigDecimal available = balances.amountOwedBetween(groupId, payer.getId(), receiver.getId(), true);
		if (request.amount().compareTo(available) > 0) {
			throw ApiException.badRequest("Settlement amount exceeds the outstanding amount between these members.");
		}
		return toResponse(settlements.save(new Settlement(group, payer, receiver, actor, request.amount())));
	}

	@Transactional
	public SettlementResponse complete(Long settlementId, User actor) {
		Settlement settlement = settlements.findById(settlementId)
				.orElseThrow(() -> ApiException.notFound("Settlement not found."));
		if (!"PENDING".equals(settlement.getStatus())) {
			throw ApiException.badRequest("This settlement has already been completed.");
		}
		BigDecimal outstanding = balances.amountOwedBetween(settlement.getGroup().getId(),
				settlement.getPayer().getId(), settlement.getReceiver().getId(), false);
		if (settlement.getAmount().compareTo(outstanding) > 0) {
			throw ApiException.badRequest("The outstanding balance changed; this settlement cannot be completed.");
		}
		settlement.complete();
		return toResponse(settlement);
	}

	private SettlementResponse toResponse(Settlement settlement) {
		return new SettlementResponse(settlement.getId(), settlement.getGroup().getId(),
				settlement.getGroup().getName(), settlement.getPayer().getId(), settlement.getPayer().getName(),
				settlement.getReceiver().getId(), settlement.getReceiver().getName(), settlement.getAmount(),
				settlement.getStatus(), settlement.getCreatedAt(), settlement.getCompletedAt());
	}
}
