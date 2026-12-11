package com.splitmate.splitmate.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.splitmate.splitmate.dto.ExpenseDtos.SplitInput;
import com.splitmate.splitmate.exception.ApiException;

class MoneySplitCalculatorTests {
	private final MoneySplitCalculator calculator = new MoneySplitCalculator();

	@Test
	void equalSplitDistributesRemainderCentsExactly() {
		Map<Long, BigDecimal> result = calculator.calculate(new BigDecimal("10.00"), "EQUAL",
				List.of(new SplitInput(3L, null, null), new SplitInput(1L, null, null),
						new SplitInput(2L, null, null)));

		assertEquals(new BigDecimal("3.34"), result.get(1L));
		assertEquals(new BigDecimal("3.33"), result.get(2L));
		assertEquals(new BigDecimal("3.33"), result.get(3L));
		assertEquals(new BigDecimal("10.00"), result.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add));
	}

	@Test
	void percentageSplitUsesLargestRemainderWithoutLosingCents() {
		Map<Long, BigDecimal> result = calculator.calculate(new BigDecimal("10.01"), "PERCENTAGE",
				List.of(new SplitInput(1L, null, new BigDecimal("33.33")),
						new SplitInput(2L, null, new BigDecimal("33.33")),
						new SplitInput(3L, null, new BigDecimal("33.34"))));

		assertEquals(new BigDecimal("10.01"), result.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add));
	}

	@Test
	void customSplitRejectsTotalsThatDoNotMatchExpense() {
		assertThrows(ApiException.class, () -> calculator.calculate(new BigDecimal("10.00"), "CUSTOM",
				List.of(new SplitInput(1L, new BigDecimal("4.00"), null),
						new SplitInput(2L, new BigDecimal("5.99"), null))));
	}
}
