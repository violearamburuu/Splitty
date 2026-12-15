package com.violearamburuu.splitty.services;

import com.violearamburuu.splitty.exception.NotFoundException;
import com.violearamburuu.splitty.model.*;
import com.violearamburuu.splitty.repository.ExpenseRepository;
import com.violearamburuu.splitty.repository.ExpenseShareRepository;
import com.violearamburuu.splitty.repository.GroupMembershipRepository;
import com.violearamburuu.splitty.repository.SettlementRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

@Service
public class BalanceService {

    private final ExpenseRepository expenseRepository;
    private final ExpenseShareRepository expenseShareRepository;
    private final SettlementRepository settlementRepository;
    private final GroupMembershipRepository groupMembershipRepository;

    public BalanceService(ExpenseRepository expenseRepository, ExpenseShareRepository expenseShareRepository, SettlementRepository settlementRepository, GroupMembershipRepository groupMembershipRepository){
        this.expenseRepository = expenseRepository;
        this.expenseShareRepository = expenseShareRepository;
        this.settlementRepository = settlementRepository;
        this.groupMembershipRepository = groupMembershipRepository;
    }

    public Map<User, BigDecimal> calculateBalances(Group group){
        Map<User, BigDecimal> balances = new HashMap<User, BigDecimal>();
        for (GroupMembership membership : groupMembershipRepository.findByGroup(group)){
            balances.put(membership.getUser(), BigDecimal.ZERO);
        }

        // merge instead of put: former members can still appear in old expenses and settlements
        for(Expense expense : expenseRepository.findAllByGroup(group)){
            balances.merge(expense.getPaidBy(), expense.getAmount(), BigDecimal::add);
            for(ExpenseShare share : expenseShareRepository.findAllByExpense(expense)){
                balances.merge(share.getDebtor(), share.getOwedAmount().negate(), BigDecimal::add);
            }
        }

        for(Settlement settlement : settlementRepository.findAllByGroup(group)){
            balances.merge(settlement.getFromUser(), settlement.getAmount(), BigDecimal::add);
            balances.merge(settlement.getToUser(), settlement.getAmount().negate(), BigDecimal::add);
        }

        return balances;
    }

    public boolean isSettled(Group group){
        return calculateBalances(group).values().stream().allMatch(balance -> balance.signum() == 0);
    }

    public List<Transfer> simplifyDebts(Group group){
        Map<User, BigDecimal> debtors = new HashMap<User, BigDecimal>();
        Map<User, BigDecimal> creditors = new HashMap<User, BigDecimal>();
        Map<User, BigDecimal> balances = calculateBalances(group);
        List<Transfer> transfers = new ArrayList<Transfer>();

        for(Map.Entry<User, BigDecimal> balance : balances.entrySet()){
            if (balance.getValue().compareTo(BigDecimal.ZERO) < 0){
                debtors.put(balance.getKey(), balance.getValue());
            } else if (balance.getValue().compareTo(BigDecimal.ZERO) > 0){
                creditors.put(balance.getKey(), balance.getValue());
            }
        }

        while(!debtors.isEmpty() && !creditors.isEmpty()){
            Map.Entry<User, BigDecimal> biggestDebtor = getBiggerDebtorOrCreditor(debtors);
            Map.Entry<User, BigDecimal> biggestCreditor = getBiggerDebtorOrCreditor(creditors);
            BigDecimal debt = biggestDebtor.getValue().abs();
            BigDecimal credit = biggestCreditor.getValue();
            BigDecimal amount = debt.compareTo(credit) <= 0 ? debt : credit;
            creditors.put(biggestCreditor.getKey(), creditors.get(biggestCreditor.getKey()).subtract(amount));
            debtors.put(biggestDebtor.getKey(), debtors.get(biggestDebtor.getKey()).add(amount));
            if(debtors.get(biggestDebtor.getKey()).compareTo(BigDecimal.ZERO) == 0){
                debtors.remove(biggestDebtor.getKey());
            }
            if(creditors.get(biggestCreditor.getKey()).compareTo(BigDecimal.ZERO) == 0){
                creditors.remove(biggestCreditor.getKey());
            }
            Transfer transfer = new Transfer(biggestDebtor.getKey(), biggestCreditor.getKey(), amount);
            transfers.add(transfer);
        }

        return transfers;
    }

    public Map.Entry<User, BigDecimal> getBiggerDebtorOrCreditor(Map<User, BigDecimal> debtorsOrCreditors){
        BigDecimal maxMagnitude = BigDecimal.ZERO;
        User user = null;
        for(Map.Entry<User, BigDecimal> balance : debtorsOrCreditors.entrySet()){
            if(balance.getValue().abs().compareTo(maxMagnitude) > 0){
                maxMagnitude = balance.getValue().abs();
                user = balance.getKey();
            }
        }
        if(user == null) throw new RuntimeException("No users found.");
        return Map.entry(user, debtorsOrCreditors.get(user));
    }

}
