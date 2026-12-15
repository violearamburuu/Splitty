package com.violearamburuu.splitty;

import com.violearamburuu.splitty.exception.BadRequestException;
import com.violearamburuu.splitty.exception.ForbiddenException;
import com.violearamburuu.splitty.exception.NotFoundException;
import com.violearamburuu.splitty.model.*;
import com.violearamburuu.splitty.repository.ExpenseRepository;
import com.violearamburuu.splitty.repository.ExpenseShareRepository;
import com.violearamburuu.splitty.repository.GroupMembershipRepository;
import com.violearamburuu.splitty.repository.GroupRepository;
import com.violearamburuu.splitty.services.ExpenseService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock private ExpenseRepository expenseRepository;
    @Mock private ExpenseShareRepository expenseShareRepository;
    @Mock private GroupMembershipRepository groupMembershipRepository;
    @Mock private GroupRepository groupRepository;

    @InjectMocks private ExpenseService expenseService;

    private static User userWithId(long id, String name) {
        User user = new User(name, name.toLowerCase() + "@test.com", "hash");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private void givenMember(User user, Group group, GroupRole role) {
        when(groupMembershipRepository.findByUserAndGroup(user, group))
                .thenReturn(Optional.of(new GroupMembership(user, group, role)));
    }

    private void assertCreateFails(User payer, Group group, String amount, Map<User, BigDecimal> shares) {
        when(groupRepository.findById(group.getId())).thenReturn(Optional.of(group));

        assertThrows(BadRequestException.class, () ->
                expenseService.createExpense(payer, group, new BigDecimal(amount),
                        LocalDate.now(), "Dinner", shares));

        verify(expenseRepository, never()).save(any());
        verify(expenseShareRepository, never()).save(any());
    }

    @Test
    void createExpense_validInput_savesExpenseAndShares() {
        User ana = new User("Ana", "ana@test.com", "hash");
        User beto = new User("Beto", "beto@test.com", "hash");
        Group group = new Group("Trip", "Summer trip");

        // payer is a member
        when(groupMembershipRepository.findByUserAndGroup(ana, group))
                .thenReturn(Optional.of(new GroupMembership(ana, group, GroupRole.OWNER)));
        givenMember(beto, group, GroupRole.MEMBER);      // debtor is a member too
        when(expenseRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Map<User, BigDecimal> shares = Map.of(
                ana, new BigDecimal("30"),
                beto, new BigDecimal("30")
        );
        when(groupRepository.findById(group.getId())).thenReturn(Optional.of(group));
        expenseService.createExpense(ana, group, new BigDecimal("60"),
                LocalDate.now(), "Dinner", shares);

        verify(expenseRepository).save(any());           // expense saved
        verify(expenseShareRepository, times(2)).save(any()); // two shares saved
    }

    @Test
    void createExpense_sharesDontSumToTotal_throwsAndSavesNothing() {
        User ana = new User("Ana", "ana@test.com", "hash");
        User beto = new User("Beto", "beto@test.com", "hash");
        Group group = new Group("Trip", "Summer trip");

        when(groupMembershipRepository.findByUserAndGroup(ana, group))
                .thenReturn(Optional.of(new GroupMembership(ana, group, GroupRole.OWNER)));

        givenMember(beto, group, GroupRole.MEMBER);

        // shares sum to 50, but total is 60 → invalid
        Map<User, BigDecimal> shares = Map.of(
                ana, new BigDecimal("30"),
                beto, new BigDecimal("20")
        );

        when(groupRepository.findById(group.getId())).thenReturn(Optional.of(group));
        assertThrows(BadRequestException.class, () ->
                expenseService.createExpense(ana, group, new BigDecimal("60"),
                        LocalDate.now(), "Dinner", shares));

        verify(expenseRepository, never()).save(any());  // nothing saved
    }

    @Test
    void createExpense_zeroAmount_throws() {
        User ana = new User("Ana", "ana@test.com", "hash");
        Group group = new Group("Trip", "Summer trip");

        when(groupMembershipRepository.findByUserAndGroup(ana, group))
                .thenReturn(Optional.of(new GroupMembership(ana, group, GroupRole.OWNER)));

        Map<User, BigDecimal> shares = Map.of(ana, BigDecimal.ZERO);

        when(groupRepository.findById(group.getId())).thenReturn(Optional.of(group));
        assertThrows(BadRequestException.class, () ->
                expenseService.createExpense(ana, group, BigDecimal.ZERO,
                        LocalDate.now(), "Dinner", shares));

        verify(expenseRepository, never()).save(any());
    }

    @Test
    void createExpense_payerNotMember_throws() {
        User ana = new User("Ana", "ana@test.com", "hash");
        Group group = new Group("Trip", "Summer trip");

        // payer has NO membership
        when(groupMembershipRepository.findByUserAndGroup(ana, group))
                .thenReturn(Optional.empty());

        Map<User, BigDecimal> shares = Map.of(ana, new BigDecimal("60"));

        when(groupRepository.findById(group.getId())).thenReturn(Optional.of(group));
        assertThrows(ForbiddenException.class, () ->
                expenseService.createExpense(ana, group, new BigDecimal("60"),
                        LocalDate.now(), "Dinner", shares));

        verify(expenseRepository, never()).save(any());
    }

    @Test
    void createExpense_noShares_throws() {
        User ana = userWithId(1, "Ana");
        Group group = new Group("Trip", "Summer trip");
        givenMember(ana, group, GroupRole.OWNER);

        assertCreateFails(ana, group, "60", Map.of());
    }

    @Test
    void createExpense_negativeShare_throwsEvenIfSumMatches() {
        User ana = userWithId(1, "Ana");
        User beto = userWithId(2, "Beto");
        Group group = new Group("Trip", "Summer trip");
        givenMember(ana, group, GroupRole.OWNER);

        assertCreateFails(ana, group, "60", Map.of(
                ana, new BigDecimal("100"),
                beto, new BigDecimal("-40")));
    }

    @Test
    void createExpense_debtorNotMember_throws() {
        User ana = userWithId(1, "Ana");
        User beto = userWithId(2, "Beto");
        Group group = new Group("Trip", "Summer trip");
        givenMember(ana, group, GroupRole.OWNER);
        when(groupMembershipRepository.findByUserAndGroup(beto, group)).thenReturn(Optional.empty());

        assertCreateFails(ana, group, "60", Map.of(beto, new BigDecimal("60")));
    }

    // --- getExpense ---

    @Test
    void getExpense_inGroup_returnsIt() {
        Expense expense = new Expense();
        when(expenseRepository.findByIdAndGroupId(5L, 1L)).thenReturn(Optional.of(expense));

        assertSame(expense, expenseService.getExpense(5L, 1L));
    }

    @Test
    void getExpense_missingOrInAnotherGroup_throws() {
        when(expenseRepository.findByIdAndGroupId(5L, 2L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> expenseService.getExpense(5L, 2L));
    }

    // --- delete ---

    @Test
    void delete_payer_deletesSharesBeforeExpense() {
        User beto = userWithId(2, "Beto");
        Group group = new Group("Trip", "Summer trip");
        Expense expense = new Expense(new BigDecimal("60"), beto, group, "Dinner", LocalDate.now());

        expenseService.delete(expense, beto, group);

        InOrder order = inOrder(expenseShareRepository, expenseRepository);
        order.verify(expenseShareRepository).deleteAllByExpense(expense);
        order.verify(expenseRepository).delete(expense);
    }

    @Test
    void delete_groupOwnerWhoIsNotPayer_succeeds() {
        User ana = userWithId(1, "Ana");
        User beto = userWithId(2, "Beto");
        Group group = new Group("Trip", "Summer trip");
        Expense expense = new Expense(new BigDecimal("60"), beto, group, "Dinner", LocalDate.now());
        when(groupMembershipRepository.existsByUserEmailAndGroupIdAndRole(ana.getEmail(), group.getId(), GroupRole.OWNER))
                .thenReturn(true);

        expenseService.delete(expense, ana, group);

        verify(expenseRepository).delete(expense);
    }

    @Test
    void delete_neitherPayerNorOwner_throwsAndDeletesNothing() {
        User beto = userWithId(2, "Beto");
        User caro = userWithId(3, "Caro");
        Group group = new Group("Trip", "Summer trip");
        Expense expense = new Expense(new BigDecimal("60"), beto, group, "Dinner", LocalDate.now());

        assertThrows(ForbiddenException.class, () -> expenseService.delete(expense, caro, group));

        verifyNoInteractions(expenseRepository, expenseShareRepository);
    }
}
