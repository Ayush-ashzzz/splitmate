package com.splitmate.splitmate.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.splitmate.splitmate.dto.BalanceDtos.BalanceSummary;
import com.splitmate.splitmate.dto.BalanceDtos.GroupBalanceResponse;
import com.splitmate.splitmate.dto.PersonalExpenseDtos.DashboardResponse;
import com.splitmate.splitmate.entity.User;
import com.splitmate.splitmate.service.BalanceService;
import com.splitmate.splitmate.service.DashboardService;
import com.splitmate.splitmate.service.LocalUserService;

@RestController
@RequestMapping("/api")
public class BalanceController {
	private final BalanceService balanceService;
	private final DashboardService dashboardService;
	private final LocalUserService localUser;

	public BalanceController(BalanceService balanceService, DashboardService dashboardService,
			LocalUserService localUser) {
		this.balanceService = balanceService;
		this.dashboardService = dashboardService;
		this.localUser = localUser;
	}

	@GetMapping("/dashboard")
	public DashboardResponse dashboard() {
		return dashboardService.dashboard(localUser.current());
	}

	@GetMapping("/balances")
	public BalanceSummary summary() {
		return balanceService.summary(localUser.current());
	}

	@GetMapping("/groups/{groupId}/balances")
	public GroupBalanceResponse groupBalances(@PathVariable Long groupId) {
		return balanceService.groupBalances(groupId, localUser.current());
	}
}
