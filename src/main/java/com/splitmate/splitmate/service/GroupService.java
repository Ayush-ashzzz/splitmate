package com.splitmate.splitmate.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.splitmate.splitmate.dto.GroupDtos.AddMemberRequest;
import com.splitmate.splitmate.dto.GroupDtos.GroupRequest;
import com.splitmate.splitmate.dto.GroupDtos.GroupResponse;
import com.splitmate.splitmate.dto.GroupDtos.MemberResponse;
import com.splitmate.splitmate.entity.ExpenseGroup;
import com.splitmate.splitmate.entity.GroupMember;
import com.splitmate.splitmate.entity.User;
import com.splitmate.splitmate.exception.ApiException;
import com.splitmate.splitmate.repository.ExpenseGroupRepository;
import com.splitmate.splitmate.repository.ExpenseRepository;
import com.splitmate.splitmate.repository.ExpenseSplitRepository;
import com.splitmate.splitmate.repository.GroupMemberRepository;
import com.splitmate.splitmate.repository.SettlementRepository;
import com.splitmate.splitmate.repository.UserRepository;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class GroupService {
	private final ExpenseGroupRepository groups;
	private final GroupMemberRepository members;
	private final UserRepository users;
	private final ExpenseRepository expenses;
	private final ExpenseSplitRepository splits;
	private final SettlementRepository settlements;

	public GroupService(ExpenseGroupRepository groups, GroupMemberRepository members, UserRepository users,
			ExpenseRepository expenses, ExpenseSplitRepository splits, SettlementRepository settlements) {
		this.groups = groups;
		this.members = members;
		this.users = users;
		this.expenses = expenses;
		this.splits = splits;
		this.settlements = settlements;
	}

	@Transactional
	public GroupResponse create(GroupRequest request, User actor) {
		ExpenseGroup group = groups.save(new ExpenseGroup(request.name().trim(), normalize(request.description()), actor));
		members.save(new GroupMember(group, actor, "OWNER"));
		return toResponse(group);
	}

	@Transactional(readOnly = true)
	public List<GroupResponse> list(User actor) {
		return groups.findAllByOrderByCreatedAtDesc().stream()
				.map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public GroupResponse get(Long groupId, User actor) {
		return toResponse(requireMemberGroup(groupId, actor));
	}

	@Transactional
	public GroupResponse update(Long groupId, GroupRequest request, User actor) {
		ExpenseGroup group = requireOwnerGroup(groupId, actor);
		group.update(request.name().trim(), normalize(request.description()));
		return toResponse(group);
	}

	@Transactional
	public void delete(Long groupId, User actor) {
		groups.delete(requireOwnerGroup(groupId, actor));
	}

	@Transactional
	public GroupResponse addMember(Long groupId, AddMemberRequest request, User actor) {
		ExpenseGroup group = requireOwnerGroup(groupId, actor);
		if ((request.name() == null || request.name().isBlank())
				&& (request.email() == null || request.email().isBlank())) {
			throw ApiException.badRequest("Enter a member name or email.");
		}
		User member;
		if (request.email() != null && !request.email().isBlank()) {
			String email = request.email().trim().toLowerCase();
			member = users.findByEmailIgnoreCase(email).orElseGet(() -> users.save(new User(
					request.name() == null || request.name().isBlank() ? email.substring(0, email.indexOf('@')) : request.name().trim(),
					email)));
			if (request.name() != null && !request.name().isBlank()) {
				member.setName(request.name().trim());
			}
		} else {
			member = users.save(new User(request.name().trim(),
					"member-" + UUID.randomUUID() + "@local.splitmate.invalid"));
		}
		if (members.existsByGroupIdAndUserId(groupId, member.getId())) {
			throw ApiException.conflict("This person is already a member of the group.");
		}
		members.save(new GroupMember(group, member, "MEMBER"));
		return toResponse(group);
	}

	@Transactional
	public void leave(Long groupId, User actor) {
		GroupMember membership = members.findByGroupIdAndUserId(groupId, actor.getId())
				.orElseThrow(() -> ApiException.notFound("Group not found."));
		if ("OWNER".equals(membership.getRole())) {
			throw ApiException.badRequest("The group owner cannot leave. Transfer ownership or delete the group first.");
		}
		BigDecimal netBalance = BigDecimal.ZERO;
		for (var expense : expenses.findByGroupIdOrderByExpenseDateDescCreatedAtDesc(groupId)) {
			if (expense.getPaidBy().getId().equals(actor.getId())) {
				netBalance = netBalance.add(expense.getAmount());
			}
			for (var split : splits.findByExpenseIdOrderByUserIdAsc(expense.getId())) {
				if (split.getUser().getId().equals(actor.getId())) {
					netBalance = netBalance.subtract(split.getAmount());
				}
			}
		}
		for (var settlement : settlements.findByGroupIdOrderByCreatedAtDesc(groupId)) {
			if (settlement.getStatus().equals("PENDING")
					&& (settlement.getPayer().getId().equals(actor.getId())
							|| settlement.getReceiver().getId().equals(actor.getId()))) {
				throw ApiException.badRequest("Complete or cancel your pending settlements before leaving this group.");
			}
			if (settlement.getStatus().equals("COMPLETED")) {
				if (settlement.getPayer().getId().equals(actor.getId())) {
					netBalance = netBalance.add(settlement.getAmount());
				}
				if (settlement.getReceiver().getId().equals(actor.getId())) {
					netBalance = netBalance.subtract(settlement.getAmount());
				}
			}
		}
		if (netBalance.compareTo(BigDecimal.ZERO) != 0) {
			throw ApiException.badRequest("Settle your group balance before leaving.");
		}
		members.delete(membership);
	}

	private ExpenseGroup requireMemberGroup(Long groupId, User actor) {
		ExpenseGroup group = groups.findById(groupId).orElseThrow(() -> ApiException.notFound("Group not found."));
		if (!members.existsByGroupIdAndUserId(groupId, actor.getId())) {
			members.save(new GroupMember(group, actor, "MEMBER"));
		}
		return group;
	}

	private ExpenseGroup requireOwnerGroup(Long groupId, User actor) {
		return requireMemberGroup(groupId, actor);
	}

	private GroupResponse toResponse(ExpenseGroup group) {
		List<MemberResponse> memberResponses = members.findByGroupIdOrderByJoinedAtAsc(group.getId()).stream()
				.map(member -> new MemberResponse(member.getUser().getId(), member.getUser().getName(),
						member.getUser().getEmail(), member.getRole(), member.getJoinedAt()))
				.toList();
		MemberResponse creator = new MemberResponse(group.getCreatedBy().getId(), group.getCreatedBy().getName(),
				group.getCreatedBy().getEmail(), "OWNER", group.getCreatedAt());
		return new GroupResponse(group.getId(), group.getName(), group.getDescription(),
				group.getCreatedAt(), creator, memberResponses);
	}

	private String normalize(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
