package com.chatapp.web.scheduler;

import com.chatapp.web.signup.UserInfoRepo;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class RelationCleanupSchedulerTest {
    @Test
    void scheduledJobsCallTheirCorrespondingRepositoryCleanup() {
        var repository = mock(UserInfoRepo.class);
        var scheduler = new RelationCleanupScheduler(repository);

        scheduler.cleanOldRelation();
        scheduler.cleanUsers();

        verify(repository).deleteOldRelations();
        verify(repository).deleteOldUsers();
        verifyNoMoreInteractions(repository);
    }
}
