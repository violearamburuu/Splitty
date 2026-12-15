package com.violearamburuu.splitty.services;

import com.violearamburuu.splitty.exception.BadRequestException;
import com.violearamburuu.splitty.exception.ForbiddenException;
import com.violearamburuu.splitty.exception.NotFoundException;
import com.violearamburuu.splitty.model.*;
import com.violearamburuu.splitty.repository.*;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
@Service
public class ExpenseService {
    private final ExpenseRepository expenseRepository;
    private final ExpenseShareRepository expenseShareRepository;
    private final GroupMembershipRepository groupMembershipRepository;
    private final GroupRepository groupRepository;

    public ExpenseService(ExpenseRepository expenseRepository, ExpenseShareRepository expenseShareRepository, GroupMembershipRepository groupMembershipRepository, GroupRepository groupRepository){
        this.expenseRepository = expenseRepository;
        this.groupMembershipRepository = groupMembershipRepository;
        this.groupRepository = groupRepository;
        this.expenseShareRepository = expenseShareRepository;
    }

    @Transactional
    public Expense createExpense(User user, Group group, BigDecimal amount, LocalDate date, String description, Map<User, BigDecimal> shares){
        groupRepository.findById(group.getId()).orElseThrow(() -> new NotFoundException("This group doesn't exist"));
        groupMembershipRepository.findByUserAndGroup(user, group).orElseThrow(() -> new ForbiddenException("This user does not belong to this group."));
        if (shares.isEmpty()) throw new BadRequestException("An expense needs at least one share.");
        if(amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("This is not a valid amount.");
        }

        BigDecimal sum = BigDecimal.ZERO;
        for (Map.Entry<User, BigDecimal> entry : shares.entrySet()) {
            if (entry.getValue().signum() <= 0) throw new BadRequestException("Shares must be greater than zero.");
            if (groupMembershipRepository.findByUserAndGroup(entry.getKey(), group).isEmpty()) throw new BadRequestException("Every debtor must belong to this group.");
            sum = sum.add(entry.getValue());
        }
        if (sum.compareTo(amount) != 0) throw new BadRequestException("The shares do not line up to the total.");

        Expense newExpense = new Expense(amount, user, group, description, date);
        expenseRepository.save(newExpense);

        for (Map.Entry<User, BigDecimal> entry : shares.entrySet()) {
            User debtor = entry.getKey();
            BigDecimal currentAmount = entry.getValue();
            ExpenseShare newShare = new ExpenseShare(debtor, newExpense, currentAmount);
            expenseShareRepository.save(newShare);
        }
        return newExpense;
    }

    public Expense getExpense(long expenseId, long groupId){
       Expense expense = expenseRepository.findByIdAndGroupId(expenseId, groupId).orElseThrow(() -> new NotFoundException("This expense does not exist."));
       return expense;
    }

    public List<Expense> getExpensesByGroup(Group group){
        return expenseRepository.findAllByGroup(group);
    }

    @Transactional
    public void delete(Expense expense, User user, Group group){
        boolean isPayer = expense.getPaidBy().getId() == user.getId();
        boolean isOwner = groupMembershipRepository.existsByUserEmailAndGroupIdAndRole(user.getEmail(), group.getId(), GroupRole.OWNER);
        if (!isPayer && !isOwner) throw new ForbiddenException("Only the payer or the group owner can delete this expense.");

        expenseShareRepository.deleteAllByExpense(expense);
        expenseRepository.delete(expense);
    }

    public List<ExpenseShare> getSharesByExpense(Expense expense){
        return expenseShareRepository.findAllByExpense(expense);
    }
}
