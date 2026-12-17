package com.violearamburuu.splitty.controller;

import com.violearamburuu.splitty.DTO.ExpenseDetailResponse;
import com.violearamburuu.splitty.DTO.ExpenseShareResponse;
import com.violearamburuu.splitty.model.Expense;
import com.violearamburuu.splitty.model.Group;
import com.violearamburuu.splitty.model.User;
import com.violearamburuu.splitty.DTO.CreateExpenseRequest;
import com.violearamburuu.splitty.DTO.ExpenseResponse;
import com.violearamburuu.splitty.services.ExpenseService;
import com.violearamburuu.splitty.services.GroupService;
import com.violearamburuu.splitty.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@PreAuthorize("@groupSecurity.isMember(#groupId, authentication.name)")
@RestController
@RequestMapping("/groups/{groupId}/expenses")
public class ExpenseController {
    private final ExpenseService expenseService;
    private final UserService userService;
    private final GroupService groupService;

    public ExpenseController(ExpenseService expenseService, UserService userService, GroupService groupService) {
        this.expenseService = expenseService;
        this.userService = userService;
        this.groupService = groupService;
    }

    @GetMapping
    public List<ExpenseResponse> getAll(@PathVariable long groupId){
        Group group = groupService.findGroupById(groupId);
        return expenseService.getExpensesByGroup(group).stream().map(e -> new ExpenseResponse(e.getId(), e.getAmount(), e.getPaidBy().getId(), e.getGroup().getId(), e.getDescription(), e.getDate())).toList();
    }

    @GetMapping("/{expenseId}")
    public ExpenseDetailResponse getById(@PathVariable long expenseId, @PathVariable long groupId){
        Expense expense = expenseService.getExpense(expenseId, groupId);
        return expenseSharesHelper(expense);
    }


    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public ExpenseDetailResponse createExpense(@PathVariable long groupId, @Valid @RequestBody CreateExpenseRequest request, Principal principal) {
        User paidBy = userService.findUserByEmail(principal.getName());
        Group group = groupService.findGroupById(groupId);

        Map<User, BigDecimal> shares = new HashMap<>();
        for (Map.Entry<Long, BigDecimal> entry : request.shares().entrySet()) {
            shares.put(userService.findUserById(entry.getKey()), entry.getValue());
        }

        Expense expense = expenseService.createExpense(paidBy, group, request.amount(), request.date(), request.description(), shares);

        return expenseSharesHelper(expense);
    }

    @DeleteMapping("/{expenseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long expenseId, @PathVariable long groupId, Principal principal){
        User user = userService.findUserByEmail(principal.getName());
        Group group = groupService.findGroupById(groupId);
        Expense expense = expenseService.getExpense(expenseId, groupId);
        expenseService.delete(expense, user, group);

    }

    private ExpenseDetailResponse expenseSharesHelper(Expense expense){
        List<ExpenseShareResponse> shares = expenseService.getSharesByExpense(expense).stream().map(s -> new ExpenseShareResponse(s.getDebtor().getId(), s.getDebtor().getName(), s.getOwedAmount())).toList();
        ExpenseDetailResponse detailedResponse = new ExpenseDetailResponse(expense.getId(), expense.getAmount(), expense.getPaidBy().getId(), expense.getGroup().getId(), expense.getDescription(), expense.getDate(), shares);
        return detailedResponse;
    }
}
