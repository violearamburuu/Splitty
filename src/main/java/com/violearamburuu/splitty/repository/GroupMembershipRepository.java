package com.violearamburuu.splitty.repository;

import com.violearamburuu.splitty.model.*;

import java.util.*;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupMembershipRepository extends JpaRepository<GroupMembership, Long> {
    @EntityGraph(attributePaths = "user")
    List<GroupMembership> findByGroup(Group group);
    List<GroupMembership> findByUser(User user);
    Optional<GroupMembership> findByUserAndGroup(User user, Group group);
    boolean existsByUserEmailAndGroupId(String email, long groupId);
    boolean existsByUserEmailAndGroupIdAndRole(String email, long groupId, GroupRole role);
    void deleteAllByGroup(Group group);
}
