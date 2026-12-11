package com.splitmate.splitmate;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SplitmateApplicationTests {
	@Autowired
	private MockMvc mockMvc;

	@Test
	void dashboardIsAvailableWithoutAuthentication() throws Exception {
		mockMvc.perform(get("/api/dashboard"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("\"personalExpenses\"")));
		mockMvc.perform(get("/index.html"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("SplitMate")));
		mockMvc.perform(get("/api/auth/me")).andExpect(status().isNotFound());
	}

	@Test
	void personalExpensesCanBeCreatedFilteredUpdatedAndDeleted() throws Exception {
		LocalDate today = LocalDate.now();
		YearMonth currentMonth = YearMonth.from(today);
		MvcResult created = mockMvc.perform(post("/api/personal-expenses")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\":\"Market\",\"amount\":42.50,\"category\":\"GROCERIES\","
						+ "\"paymentMethod\":\"UPI\",\"expenseDate\":\"" + today + "\","
						+ "\"description\":\"Weekly shopping\",\"notes\":\"Fresh produce\"}"))
				.andExpect(status().isCreated())
				.andExpect(content().string(containsString("\"amount\":42.50")))
				.andReturn();
		Long expenseId = responseId(created);

		mockMvc.perform(get("/api/personal-expenses?category=GROCERIES&startDate="
				+ currentMonth.atDay(1) + "&endDate=" + currentMonth.atEndOfMonth()))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("\"title\":\"Market\"")));
		mockMvc.perform(get("/api/analytics"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("\"totalThisMonth\":42.50")))
				.andExpect(content().string(containsString("\"highestSpendingCategory\":\"GROCERIES\"")));
		mockMvc.perform(get("/api/transactions?type=PERSONAL&category=GROCERIES"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("\"type\":\"PERSONAL\"")));

		mockMvc.perform(put("/api/personal-expenses/" + expenseId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\":\"Market update\",\"amount\":50.00,\"category\":\"FOOD\","
						+ "\"paymentMethod\":\"CASH\",\"expenseDate\":\"" + today + "\"}"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("\"title\":\"Market update\"")));
		mockMvc.perform(delete("/api/personal-expenses/" + expenseId))
				.andExpect(status().isNoContent());
	}

	@Test
	void groupExpensesAndSettlementsWorkWithoutLogin() throws Exception {
		LocalDate today = LocalDate.now();
		MvcResult createdGroup = mockMvc.perform(post("/api/groups").contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Weekend\",\"description\":\"Trip expenses\"}"))
				.andExpect(status().isCreated()).andReturn();
		Long groupId = responseId(createdGroup);
		Long ownerId = nestedResponseId(createdGroup, "createdBy");

		MvcResult member = mockMvc.perform(post("/api/groups/" + groupId + "/members")
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Alex\"}"))
				.andExpect(status().isOk()).andExpect(content().string(containsString("Alex"))).andReturn();
		Matcher memberMatcher = Pattern.compile("\"id\"\\s*:\\s*(\\d+),\"name\":\"Alex\"")
				.matcher(member.getResponse().getContentAsString());
		if (!memberMatcher.find()) throw new AssertionError("Group response did not contain the new member.");
		Long memberId = Long.valueOf(memberMatcher.group(1));

		mockMvc.perform(post("/api/groups/" + groupId + "/expenses")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\":\"Dinner\",\"amount\":100.00,\"paidById\":" + ownerId
						+ ",\"expenseDate\":\"" + today + "\",\"splitMethod\":\"EQUAL\",\"splits\":[{\"userId\":"
						+ ownerId + "},{\"userId\":" + memberId + "}]}"))
				.andExpect(status().isCreated())
				.andExpect(content().string(containsString("\"amount\":50.00")));

		mockMvc.perform(get("/api/groups/" + groupId + "/balances"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("\"balance\":-50.00")));

		MvcResult settlement = mockMvc.perform(post("/api/groups/" + groupId + "/settlements")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"payerId\":" + memberId + ",\"receiverId\":" + ownerId + ",\"amount\":50.00}"))
				.andExpect(status().isCreated()).andReturn();
		Long settlementId = responseId(settlement);
		mockMvc.perform(patch("/api/settlements/" + settlementId + "/complete"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("\"status\":\"COMPLETED\"")));
		mockMvc.perform(get("/api/transactions?type=GROUP"))
				.andExpect(status().isOk()).andExpect(content().string(containsString("\"type\":\"GROUP\"")));
	}

	@Test
	void invalidExpenseAmountsAreRejected() throws Exception {
		mockMvc.perform(post("/api/personal-expenses").contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\":\"Invalid\",\"amount\":0,\"category\":\"FOOD\","
						+ "\"paymentMethod\":\"CASH\",\"expenseDate\":\"" + LocalDate.now() + "\"}"))
				.andExpect(status().isBadRequest());
	}

	private Long responseId(MvcResult result) throws Exception {
		return firstId(result.getResponse().getContentAsString());
	}

	private Long nestedResponseId(MvcResult result, String objectKey) throws Exception {
		String body = result.getResponse().getContentAsString();
		int start = body.indexOf("\"" + objectKey + "\":{");
		if (start < 0 && objectKey.equals("id")) return firstId(body);
		if (start < 0) throw new AssertionError("Response did not contain " + objectKey + ".");
		return firstId(body.substring(start));
	}

	private Long firstId(String body) {
		Matcher matcher = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(body);
		if (!matcher.find()) throw new AssertionError("Response did not contain an id.");
		return Long.valueOf(matcher.group(1));
	}
}
