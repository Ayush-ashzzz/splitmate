package com.splitmate.splitmate.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.splitmate.splitmate.dto.ExpenseDtos.SplitInput;
import com.splitmate.splitmate.exception.ApiException;

@Component
public class MoneySplitCalculator {
	public Map<Long, BigDecimal> calculate(BigDecimal total, String method, List<SplitInput> inputs) {
		if (inputs == null || inputs.isEmpty()) {
			throw ApiException.badRequest("At least one participant is required.");
		}
		List<SplitInput> ordered = inputs.stream()
				.sorted(Comparator.comparing(SplitInput::userId, Comparator.nullsFirst(Long::compareTo))).toList();
		if (ordered.stream().anyMatch(input -> input.userId() == null)
				|| ordered.stream().map(SplitInput::userId).distinct().count() != ordered.size()) {
			throw ApiException.badRequest("Participants must be unique valid group members.");
		}
		if (total == null || total.signum() <= 0 || total.scale() > 2) {
			throw ApiException.badRequest("Expense amount must be positive and have at most two decimal places.");
		}

		return switch (method.toUpperCase()) {
			case "EQUAL" -> equal(total, ordered);
			case "CUSTOM" -> custom(total, ordered);
			case "PERCENTAGE" -> percentage(total, ordered);
			default -> throw ApiException.badRequest("Split method must be EQUAL, CUSTOM, or PERCENTAGE.");
		};
	}

	private Map<Long, BigDecimal> equal(BigDecimal total, List<SplitInput> inputs) {
		long totalCents = total.movePointRight(2).longValueExact();
		long base = totalCents / inputs.size();
		long remainder = totalCents % inputs.size();
		Map<Long, BigDecimal> result = new LinkedHashMap<>();
		for (int index = 0; index < inputs.size(); index++) {
			long cents = base + (index < remainder ? 1 : 0);
			result.put(inputs.get(index).userId(), BigDecimal.valueOf(cents, 2));
		}
		return result;
	}

	private Map<Long, BigDecimal> custom(BigDecimal total, List<SplitInput> inputs) {
		Map<Long, BigDecimal> result = new LinkedHashMap<>();
		BigDecimal sum = BigDecimal.ZERO;
		for (SplitInput input : inputs) {
			BigDecimal amount = input.amount();
			if (amount == null || amount.signum() < 0 || amount.scale() > 2) {
				throw ApiException.badRequest("Custom split amounts must be non-negative with at most two decimal places.");
			}
			result.put(input.userId(), amount.setScale(2, RoundingMode.UNNECESSARY));
			sum = sum.add(amount);
		}
		if (sum.compareTo(total) != 0) {
			throw ApiException.badRequest("Custom split amounts must add up to the expense total.");
		}
		return result;
	}

	private Map<Long, BigDecimal> percentage(BigDecimal total, List<SplitInput> inputs) {
		BigDecimal percentageSum = inputs.stream().map(SplitInput::percentage)
				.filter(value -> value != null).reduce(BigDecimal.ZERO, BigDecimal::add);
		if (inputs.stream().anyMatch(input -> input.percentage() == null || input.percentage().signum() < 0
				|| input.percentage().scale() > 2) || percentageSum.compareTo(new BigDecimal("100")) != 0) {
			throw ApiException.badRequest("Percentages must be non-negative and add up to 100.");
		}

		long totalCents = total.movePointRight(2).longValueExact();
		List<ShareRemainder> shares = new ArrayList<>();
		long allocated = 0;
		for (SplitInput input : inputs) {
			BigDecimal exactCents = total.multiply(input.percentage());
			long floorCents = exactCents.setScale(0, RoundingMode.FLOOR).longValueExact();
			shares.add(new ShareRemainder(input.userId(), floorCents,
					exactCents.subtract(BigDecimal.valueOf(floorCents))));
			allocated += floorCents;
		}
		long centsLeft = totalCents - allocated;
		shares.sort(Comparator.comparing(ShareRemainder::fraction).reversed()
				.thenComparing(ShareRemainder::userId));
		Map<Long, Long> centsByUser = new LinkedHashMap<>();
		for (int index = 0; index < shares.size(); index++) {
			ShareRemainder share = shares.get(index);
			centsByUser.put(share.userId(), share.cents() + (index < centsLeft ? 1 : 0));
		}
		Map<Long, BigDecimal> result = new LinkedHashMap<>();
		inputs.forEach(input -> result.put(input.userId(), BigDecimal.valueOf(centsByUser.get(input.userId()), 2)));
		return result;
	}

	private record ShareRemainder(Long userId, long cents, BigDecimal fraction) { }
}
