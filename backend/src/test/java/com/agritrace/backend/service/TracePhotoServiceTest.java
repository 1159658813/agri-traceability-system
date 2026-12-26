package com.agritrace.backend.service;

import com.agritrace.backend.dao.PublicTraceMapper;
import com.agritrace.backend.dao.TracePhotoMapper;
import com.agritrace.backend.vo.attachment.PublicPhoto;
import com.agritrace.backend.vo.trace.PublicTraceBatchRow;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TracePhotoServiceTest {
    private static final Long FARMER = 11L;
    private static final Long BATCH = 27L;
    private static final String CODE = "DEMO-TRACE-011";
    private static final String KEY = "TRACE_PHOTOS/00000000-0000-0000-0000-000000000001.jpg";
    private final TracePhotoMapper mapper = mock(TracePhotoMapper.class);
    private final PublicTraceMapper publicMapper = mock(PublicTraceMapper.class);
    private final TracePhotoStorage storage = mock(TracePhotoStorage.class);
    private final TracePhotoService service = new TracePhotoService(mapper, publicMapper, storage);
    private final MockMultipartFile file = new MockMultipartFile("file", "photo.jpg", "image/jpeg", new byte[]{1});

    @AfterEach
    void clearSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void otherFarmerCannotListReadUploadOrDelete() {
        assertStatus(404, () -> service.listFarmer(12L, BATCH));
        assertStatus(404, () -> service.farmerPhoto(12L, BATCH, 1L));
        assertStatus(404, () -> service.upload(12L, BATCH, "BATCH", null, false, file));
        assertStatus(404, () -> service.delete(12L, BATCH, 1L));
        verify(mapper, never()).list(anyLong());
        verify(mapper, never()).findKey(anyLong(), anyLong());
        verifyNoInteractions(storage);
    }

    @Test
    void submittedAndPublishedBatchesCannotChangePhotos() {
        for (String status : List.of("SUBMITTED", "PUBLISHED")) {
            when(mapper.lockOwnedStatus(FARMER, BATCH)).thenReturn(status);
            assertStatus(409, () -> service.upload(FARMER, BATCH, "BATCH", null, false, file));
            assertStatus(409, () -> service.delete(FARMER, BATCH, 1L));
        }
        verifyNoInteractions(storage);
    }

    @Test
    void validatesCategoryRelationAndLimitBeforeFileWrite() {
        when(mapper.lockOwnedStatus(FARMER, BATCH)).thenReturn("DRAFT");
        assertStatus(400, () -> service.upload(FARMER, BATCH, "UNKNOWN", null, false, file));
        assertStatus(400, () -> service.upload(FARMER, BATCH, "BATCH", 5L, false, file));
        assertStatus(400, () -> service.upload(FARMER, BATCH, "QUALITY", null, false, file));
        assertStatus(404, () -> service.upload(FARMER, BATCH, "FARM", 99L, true, file));
        assertStatus(404, () -> service.upload(FARMER, BATCH, "HARVEST", 99L, true, file));
        assertStatus(404, () -> service.upload(FARMER, BATCH, "QUALITY", 99L, true, file));
        when(mapper.count(BATCH)).thenReturn(20);
        assertStatus(409, () -> service.upload(FARMER, BATCH, "BATCH", null, false, file));
        verifyNoInteractions(storage);
    }

    @Test
    void rejectedBatchCanUploadAssociatedPhotoAndRollbackCleansNewFile() {
        TransactionSynchronizationManager.initSynchronization();
        when(mapper.lockOwnedStatus(FARMER, BATCH)).thenReturn("REJECTED");
        when(mapper.farmExists(BATCH, 5L)).thenReturn(1);
        when(storage.store(file)).thenReturn(KEY);
        when(mapper.insert(BATCH, "FARM", 5L, KEY, false, FARMER)).thenReturn(1);
        service.upload(FARMER, BATCH, "FARM", 5L, false, file);
        verify(mapper).insert(BATCH, "FARM", 5L, KEY, false, FARMER);
        verify(storage, never()).remove(KEY);
        complete(TransactionSynchronization.STATUS_ROLLED_BACK);
        verify(storage).remove(KEY);
    }

    @Test
    void successfulUploadKeepsFileAfterCommit() {
        TransactionSynchronizationManager.initSynchronization();
        when(mapper.lockOwnedStatus(FARMER, BATCH)).thenReturn("DRAFT");
        when(storage.store(file)).thenReturn(KEY);
        when(mapper.insert(BATCH, "BATCH", null, KEY, true, FARMER)).thenReturn(1);
        service.upload(FARMER, BATCH, "BATCH", null, true, file);
        complete(TransactionSynchronization.STATUS_COMMITTED);
        verify(storage, never()).remove(KEY);
    }

    @Test
    void databaseInsertFailureAlsoSchedulesRollbackCleanup() {
        TransactionSynchronizationManager.initSynchronization();
        when(mapper.lockOwnedStatus(FARMER, BATCH)).thenReturn("DRAFT");
        when(storage.store(file)).thenReturn(KEY);
        assertStatus(409, () -> service.upload(FARMER, BATCH, "BATCH", null, false, file));
        complete(TransactionSynchronization.STATUS_ROLLED_BACK);
        verify(storage).remove(KEY);
    }

    @Test
    void deletionRemovesPhysicalFileOnlyAfterCommit() {
        when(mapper.lockOwnedStatus(FARMER, BATCH)).thenReturn("DRAFT");
        when(mapper.findKey(BATCH, 3L)).thenReturn(KEY);
        when(mapper.delete(BATCH, 3L)).thenReturn(1);
        TransactionSynchronizationManager.initSynchronization();
        service.delete(FARMER, BATCH, 3L);
        verify(storage, never()).remove(KEY);
        complete(TransactionSynchronization.STATUS_ROLLED_BACK);
        verify(storage, never()).remove(KEY);
        TransactionSynchronizationManager.clearSynchronization();
        TransactionSynchronizationManager.initSynchronization();
        service.delete(FARMER, BATCH, 3L);
        complete(TransactionSynchronization.STATUS_COMMITTED);
        verify(storage).remove(KEY);
    }

    @Test
    void publicAccessRequiresSamePublishedBatchGateForListAndImage() {
        assertStatus(400, () -> service.listPublic("bad/code"));
        assertStatus(404, () -> service.listPublic(CODE));
        assertStatus(404, () -> service.publicPhoto(CODE, 1L));
        verifyNoInteractions(mapper, storage);

        when(publicMapper.findPublished(CODE)).thenReturn(new PublicTraceBatchRow(
                BATCH, "BT-27", CODE, "草莓", null, null, null, null, null, null,
                null, null, null, null, true));
        when(mapper.listPublic(BATCH)).thenReturn(List.of(new PublicPhoto(1L, "BATCH")));
        assertEquals(1, service.listPublic(CODE).size());
        when(storage.find(null)).thenThrow(new TracePhotoProblem(404, "照片不存在"));
        assertStatus(404, () -> service.publicPhoto(CODE, 2L));
        Path path = Path.of("photo.jpg");
        when(mapper.findPublicKey(BATCH, 1L)).thenReturn(KEY);
        when(storage.find(KEY)).thenReturn(path);
        assertEquals(path, service.publicPhoto(CODE, 1L));
        verify(mapper, never()).findKey(anyLong(), anyLong());
    }

    private void complete(int status) {
        for (TransactionSynchronization synchronization : TransactionSynchronizationManager.getSynchronizations()) {
            if (status == TransactionSynchronization.STATUS_COMMITTED) synchronization.afterCommit();
            synchronization.afterCompletion(status);
        }
    }

    private void assertStatus(int status, Runnable action) {
        assertEquals(status, assertThrows(TracePhotoProblem.class, action::run).getStatus());
    }
}
