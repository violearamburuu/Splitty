package com.violearamburuu.splitty.config;

import com.violearamburuu.splitty.model.GroupRole;
import com.violearamburuu.splitty.repository.GroupMembershipRepository;
import org.springframework.stereotype.Component;

@Component("groupSecurity")
public class GroupSecurity {
    private final GroupMembershipRepository memberships;

    public GroupSecurity (GroupMembershipRepository _memberships){
        this.memberships = _memberships;
    }

    public boolean isMember(long groupId, String email){
        return memberships.existsByUserEmailAndGroupId(email, groupId);
    }

    public boolean isOwner(long groupId, String email){
        return memberships.existsByUserEmailAndGroupIdandRole(email, groupId, GroupRole.OWNER);
    }
}
