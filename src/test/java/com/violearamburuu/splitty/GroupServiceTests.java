package com.violearamburuu.splitty;

import com.violearamburuu.splitty.exception.ConflictException;
import com.violearamburuu.splitty.exception.ForbiddenException;
import com.violearamburuu.splitty.exception.NotFoundException;
import com.violearamburuu.splitty.model.*;
import com.violearamburuu.splitty.repository.*;
import com.violearamburuu.splitty.services.BalanceService;
import com.violearamburuu.splitty.services.GroupService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

    @Mock private GroupRepository groupRepository;
    @Mock private GroupMembershipRepository groupMembershipRepository;
    @Mock private BalanceService balanceService;
    @Mock private ExpenseRepository expenseRepository;
    @Mock private ExpenseShareRepository expenseShareRepository;
    @Mock private SettlementRepository settlementRepository;

    @InjectMocks private GroupService groupService;

    private static User userWithId(long id, String name) {
        User user = new User(name, name.toLowerCase() + "@test.com", "hash");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private GroupMembership givenMembership(User user, Group group, GroupRole role) {
        GroupMembership membership = new GroupMembership(user, group, role);
        when(groupMembershipRepository.findByUserAndGroup(user, group)).thenReturn(Optional.of(membership));
        return membership;
    }

    @Test
    void createGroup_makesCreatorOwner() {
        User ana = new User("Ana", "ana@test.com", "hash");
        when(groupRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Group group = groupService.createGroup("Trip", "Summer trip", ana);

        assertEquals("Trip", group.getName());
        assertEquals("Summer trip", group.getDescription());
        verify(groupRepository).save(group);                  // group saved

        ArgumentCaptor<GroupMembership> saved = ArgumentCaptor.forClass(GroupMembership.class);
        verify(groupMembershipRepository).save(saved.capture()); // owner membership saved
        assertEquals(ana, saved.getValue().getUser());
        assertEquals(GroupRole.OWNER, saved.getValue().getRole());
    }

    @Test
    void addMember_ownerAddsNewMember_succeeds() {
        User ana = new User("Ana", "ana@test.com", "hash");   // owner
        User beto = new User("Beto", "beto@test.com", "hash"); // new member
        Group group = new Group("Trip", "Summer trip");

        when(groupMembershipRepository.findByUserAndGroup(ana, group))
                .thenReturn(Optional.of(new GroupMembership(ana, group, GroupRole.OWNER)));
        when(groupMembershipRepository.findByUserAndGroup(beto, group))
                .thenReturn(Optional.empty());                    // not already a member

        groupService.addMemberToGroup(ana, beto, group);

        verify(groupMembershipRepository).save(any());        // new membership saved
    }

    @Test
    void addMember_callerNotOwner_throwsAndSavesNothing() {
        User ana = new User("Ana", "ana@test.com", "hash");   // only a MEMBER
        User beto = new User("Beto", "beto@test.com", "hash");
        Group group = new Group("Trip", "Summer trip");

        when(groupMembershipRepository.findByUserAndGroup(ana, group))
                .thenReturn(Optional.of(new GroupMembership(ana, group, GroupRole.MEMBER)));

        assertThrows(ForbiddenException.class, () ->
                groupService.addMemberToGroup(ana, beto, group));

        verify(groupMembershipRepository, never()).save(any());
    }

    @Test
    void addMember_callerNotInGroup_throws() {
        User ana = new User("Ana", "ana@test.com", "hash");
        User beto = new User("Beto", "beto@test.com", "hash");
        Group group = new Group("Trip", "Summer trip");

        when(groupMembershipRepository.findByUserAndGroup(ana, group))
                .thenReturn(Optional.empty());                    // caller isn't a member at all

        assertThrows(ForbiddenException.class, () ->
                groupService.addMemberToGroup(ana, beto, group));

        verify(groupMembershipRepository, never()).save(any());
    }

    @Test
    void addMember_alreadyMember_throwsAndSavesNothing() {
        User ana = new User("Ana", "ana@test.com", "hash");   // owner
        User beto = new User("Beto", "beto@test.com", "hash"); // already in group
        Group group = new Group("Trip", "Summer trip");

        when(groupMembershipRepository.findByUserAndGroup(ana, group))
                .thenReturn(Optional.of(new GroupMembership(ana, group, GroupRole.OWNER)));
        when(groupMembershipRepository.findByUserAndGroup(beto, group))
                .thenReturn(Optional.of(new GroupMembership(beto, group, GroupRole.MEMBER)));

        assertThrows(ConflictException.class, () ->
                groupService.addMemberToGroup(ana, beto, group));

        verify(groupMembershipRepository, never()).save(any());
    }

    @Test
    void addMember_savedConcurrently_throwsConflict() {
        User ana = new User("Ana", "ana@test.com", "hash");
        User beto = new User("Beto", "beto@test.com", "hash");
        Group group = new Group("Trip", "Summer trip");

        when(groupMembershipRepository.findByUserAndGroup(ana, group)).thenReturn(Optional.of(new GroupMembership(ana, group, GroupRole.OWNER)));
        when(groupMembershipRepository.findByUserAndGroup(beto, group)).thenReturn(Optional.empty());
        when(groupMembershipRepository.save(any())).thenThrow(new DataIntegrityViolationException("duplicate key"));

        ConflictException exception = assertThrows(ConflictException.class, () ->
                groupService.addMemberToGroup(ana, beto, group));

        assertEquals("This user already belongs to this group.", exception.getMessage());
    }

    // --- updateGroup ---

    @Test
    void updateGroup_nullField_keepsCurrentValue() {
        Group group = new Group("Trip", "Summer trip");
        when(groupRepository.findById(1L)).thenReturn(Optional.of(group));
        when(groupRepository.save(group)).thenReturn(group);

        Group updated = groupService.updateGroup(1L, "Beach", null);

        assertEquals("Beach", updated.getName());
        assertEquals("Summer trip", updated.getDescription());
    }

    // --- removeMemberFromGroup ---

    @Test
    void removeMember_ownerRemovesSettledMember_succeeds() {
        User ana = userWithId(1, "Ana");
        User beto = userWithId(2, "Beto");
        Group group = new Group("Trip", "Summer trip");
        givenMembership(ana, group, GroupRole.OWNER);
        GroupMembership betoMembership = givenMembership(beto, group, GroupRole.MEMBER);
        when(balanceService.calculateBalances(group)).thenReturn(Map.of(beto, BigDecimal.ZERO));

        groupService.removeMemberFromGroup(ana, beto, group);

        verify(groupMembershipRepository).delete(betoMembership);
    }

    @Test
    void removeMember_memberLeaves_succeeds() {
        User beto = userWithId(2, "Beto");
        Group group = new Group("Trip", "Summer trip");
        GroupMembership betoMembership = givenMembership(beto, group, GroupRole.MEMBER);
        when(balanceService.calculateBalances(group)).thenReturn(Map.of(beto, BigDecimal.ZERO));

        groupService.removeMemberFromGroup(beto, beto, group);

        verify(groupMembershipRepository).delete(betoMembership);
    }

    @Test
    void removeMember_memberRemovesAnotherMember_throws() {
        User beto = userWithId(2, "Beto");
        User caro = userWithId(3, "Caro");
        Group group = new Group("Trip", "Summer trip");
        givenMembership(beto, group, GroupRole.MEMBER);
        givenMembership(caro, group, GroupRole.MEMBER);

        assertThrows(ForbiddenException.class, () ->
                groupService.removeMemberFromGroup(beto, caro, group));

        verify(groupMembershipRepository, never()).delete(any());
    }

    @Test
    void removeMember_ownerLeaves_throws() {
        User ana = userWithId(1, "Ana");
        Group group = new Group("Trip", "Summer trip");
        givenMembership(ana, group, GroupRole.OWNER);

        assertThrows(ConflictException.class, () ->
                groupService.removeMemberFromGroup(ana, ana, group));

        verify(groupMembershipRepository, never()).delete(any());
    }

    @Test
    void removeMember_unsettledBalance_throws() {
        User ana = userWithId(1, "Ana");
        User beto = userWithId(2, "Beto");
        Group group = new Group("Trip", "Summer trip");
        givenMembership(ana, group, GroupRole.OWNER);
        givenMembership(beto, group, GroupRole.MEMBER);
        when(balanceService.calculateBalances(group)).thenReturn(Map.of(beto, new BigDecimal("-30")));

        assertThrows(ConflictException.class, () ->
                groupService.removeMemberFromGroup(ana, beto, group));

        verify(groupMembershipRepository, never()).delete(any());
    }

    // --- deleteGroup ---

    @Test
    void deleteGroup_settled_deletesChildrenBeforeGroup() {
        User ana = userWithId(1, "Ana");
        Group group = new Group("Trip", "Summer trip");
        givenMembership(ana, group, GroupRole.OWNER);
        when(balanceService.isSettled(group)).thenReturn(true);

        groupService.deleteGroup(group, ana);

        InOrder order = inOrder(expenseShareRepository, expenseRepository, settlementRepository,
                groupMembershipRepository, groupRepository);
        order.verify(expenseShareRepository).deleteAllByExpenseGroup(group);
        order.verify(expenseRepository).deleteAllByGroup(group);
        order.verify(settlementRepository).deleteAllByGroup(group);
        order.verify(groupMembershipRepository).deleteAllByGroup(group);
        order.verify(groupRepository).delete(group);
    }

    @Test
    void deleteGroup_unsettled_throwsAndDeletesNothing() {
        User ana = userWithId(1, "Ana");
        Group group = new Group("Trip", "Summer trip");
        givenMembership(ana, group, GroupRole.OWNER);
        when(balanceService.isSettled(group)).thenReturn(false);

        assertThrows(ConflictException.class, () -> groupService.deleteGroup(group, ana));

        verifyNoInteractions(expenseShareRepository, expenseRepository, settlementRepository, groupRepository);
        verify(groupMembershipRepository, never()).deleteAllByGroup(any());
    }

    @Test
    void deleteGroup_callerNotOwner_throwsAndDeletesNothing() {
        User beto = userWithId(2, "Beto");
        Group group = new Group("Trip", "Summer trip");
        givenMembership(beto, group, GroupRole.MEMBER);

        assertThrows(ForbiddenException.class, () -> groupService.deleteGroup(group, beto));

        verifyNoInteractions(expenseShareRepository, expenseRepository, settlementRepository, groupRepository);
        verify(groupMembershipRepository, never()).deleteAllByGroup(any());
    }

    // --- transferOwnership ---

    @Test
    void transferOwnership_swapsRoles() {
        User ana = userWithId(1, "Ana");
        User beto = userWithId(2, "Beto");
        Group group = new Group("Trip", "Summer trip");
        GroupMembership anaMembership = givenMembership(ana, group, GroupRole.OWNER);
        GroupMembership betoMembership = givenMembership(beto, group, GroupRole.MEMBER);

        groupService.transferOwnership(group, ana, beto);

        assertEquals(GroupRole.MEMBER, anaMembership.getRole());
        assertEquals(GroupRole.OWNER, betoMembership.getRole());
    }

    @Test
    void transferOwnership_callerNotOwner_throwsAndKeepsRoles() {
        User beto = userWithId(2, "Beto");
        User caro = userWithId(3, "Caro");
        Group group = new Group("Trip", "Summer trip");
        GroupMembership betoMembership = givenMembership(beto, group, GroupRole.MEMBER);
        GroupMembership caroMembership = givenMembership(caro, group, GroupRole.MEMBER);

        assertThrows(ForbiddenException.class, () -> groupService.transferOwnership(group, beto, caro));

        assertEquals(GroupRole.MEMBER, betoMembership.getRole());
        assertEquals(GroupRole.MEMBER, caroMembership.getRole());
    }

    @Test
    void transferOwnership_newOwnerNotInGroup_throwsAndKeepsOwner() {
        User ana = userWithId(1, "Ana");
        User beto = userWithId(2, "Beto");
        Group group = new Group("Trip", "Summer trip");
        GroupMembership anaMembership = givenMembership(ana, group, GroupRole.OWNER);
        when(groupMembershipRepository.findByUserAndGroup(beto, group)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> groupService.transferOwnership(group, ana, beto));

        assertEquals(GroupRole.OWNER, anaMembership.getRole());
    }
}
