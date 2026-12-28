package com.agritrace.backend.service;

import com.agritrace.backend.dao.CompletenessReviewMapper;
import com.agritrace.backend.vo.admin.QualityReviewRecord;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PublicationEvidenceTest {
    @TempDir Path directory;
    private final CompletenessReviewMapper mapper = mock(CompletenessReviewMapper.class);
    private final String filename = "12345678-1234-1234-1234-123456789abc.jpg";
    private final String key = "TRACE_PHOTOS/" + filename;
    private CompletenessReviewService service;

    @BeforeEach
    void setup() {
        service = new CompletenessReviewService(mapper, new ObjectMapper(), new TracePhotoStorage(directory.toString()));
        when(mapper.factsForAdmin(2L)).thenReturn(BatchCompletenessServiceTest.fullFacts());
        when(mapper.enabledRules()).thenReturn(BatchCompletenessServiceTest.rules());
        when(mapper.qualityRecords(2L)).thenReturn(List.of(record(3L, "检测机构", "R-123", "PASS")));
        when(mapper.qualityPhotoKeys(2L, 3L)).thenReturn(List.of(key));
    }

    @Test
    void existingReadableManagedPhotoAndCompletePassRecordAreReady() throws Exception {
        writePhoto();
        var report = service.forAdmin(2L);
        assertTrue(report.publicationReady());
        assertEquals(1, report.qualityEvidence().get(0).readablePhotos());
    }

    @Test
    void databaseAttachmentWithoutFileIsNotEvidence() {
        var report = service.forAdmin(2L);
        assertTrue(report.dataReady());
        assertFalse(report.publicationReady());
        assertEquals(0, report.qualityEvidence().get(0).readablePhotos());
    }

    @Test
    void corruptPhotoIsNotEvidence() throws Exception {
        Files.writeString(directory.resolve(filename), "not a photo");
        assertFalse(service.forAdmin(2L).publicationReady());
    }

    @Test
    void missingReportNumberBlocksReleaseDespitePhoto() throws Exception {
        writePhoto();
        when(mapper.qualityRecords(2L)).thenReturn(List.of(record(3L, "检测机构", " ", "PASS")));
        assertFalse(service.forAdmin(2L).publicationReady());
    }

    @Test
    void everyQualityRecordNeedsItsOwnEvidence() throws Exception {
        writePhoto();
        when(mapper.qualityRecords(2L)).thenReturn(List.of(record(3L, "机构", "R1", "PASS"), record(4L, "机构", "R2", "PASS")));
        var report = service.forAdmin(2L);
        assertFalse(report.publicationReady());
        assertEquals(0, report.qualityEvidence().get(1).readablePhotos());
        verify(mapper).qualityPhotoKeys(2L, 4L);
    }

    @Test
    void nonPassBlocksEvenWhenEvidenceExists() throws Exception {
        writePhoto();
        when(mapper.qualityRecords(2L)).thenReturn(List.of(record(3L, "机构", "R1", "FAIL")));
        assertFalse(service.forAdmin(2L).publicationReady());
    }

    private QualityReviewRecord record(Long id, String org, String reportNo, String conclusion) {
        return new QualityReviewRecord(id, LocalDateTime.now(), "检测项目", org, reportNo, conclusion, null);
    }

    private void writePhoto() throws Exception {
        var image = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        ImageIO.write(image, "jpg", directory.resolve(filename).toFile());
        image.flush();
    }
}
