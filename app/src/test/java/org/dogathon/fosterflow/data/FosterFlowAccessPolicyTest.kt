package org.dogathon.fosterflow.data

import org.dogathon.fosterflow.domain.Account
import org.dogathon.fosterflow.domain.UserRole
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FosterFlowAccessPolicyTest {
    private val coordinator = Account(
        id = "coordinator",
        name = "Coordinator",
        email = "coordinator@example.test",
        role = UserRole.COORDINATOR,
    )
    private val foster = Account(
        id = "foster-1",
        name = "Foster",
        email = "foster@example.test",
        role = UserRole.FOSTER,
    )

    @Test
    fun coordinatorCanManageAnyHomeAndConversation() {
        assertTrue(FosterFlowAccessPolicy.canManageHome(coordinator, "another-owner"))
        assertTrue(FosterFlowAccessPolicy.canAccessConversation(coordinator, null))
    }

    @Test
    fun fosterCanManageOnlyOwnHomeAndConversation() {
        assertTrue(FosterFlowAccessPolicy.canManageHome(foster, foster.id))
        assertTrue(FosterFlowAccessPolicy.canAccessConversation(foster, foster.id))
        assertFalse(FosterFlowAccessPolicy.canManageHome(foster, "another-owner"))
        assertFalse(FosterFlowAccessPolicy.canAccessConversation(foster, null))
    }

    @Test
    fun medicalRecordsRequireCoordinatorOrActiveFosterPlacement() {
        assertTrue(FosterFlowAccessPolicy.canReadMedicalRecords(coordinator, false))
        assertTrue(FosterFlowAccessPolicy.canReadMedicalRecords(foster, true))
        assertFalse(FosterFlowAccessPolicy.canReadMedicalRecords(foster, false))
    }
}
