package com.agritrace.backend.service;

import com.agritrace.backend.dao.CompletenessReviewMapper;
import com.agritrace.backend.vo.admin.CompletenessRuleConfig;
import com.agritrace.backend.vo.farmer.CompletenessFacts;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BatchCompletenessServiceTest {
    private final CompletenessReviewMapper mapper = mock(CompletenessReviewMapper.class);
    private final CompletenessReviewService shared = new CompletenessReviewService(mapper, new ObjectMapper(), null);
    private final BatchCompletenessService service = new BatchCompletenessService(shared);

    @Test
    void emptyBatchGetsZeroPointsAndSixMissingItems() {
        when(mapper.factsForFarmer(1L, 2L)).thenReturn(new CompletenessFacts());
        when(mapper.enabledRules()).thenReturn(rules());
        var report = service.forFarmer(1L, 2L);
        assertEquals(new BigDecimal("0.00"), report.score());
        assertEquals(6, report.missingItems().size());
        assertFalse(report.publicationReady());
    }

    @Test
    void farmerAndAdminUseSameConfiguredDecimalWeights() {
        var facts = fullFacts();
        facts.setFarmCount(0);
        when(mapper.factsForFarmer(1L, 2L)).thenReturn(facts);
        when(mapper.factsForAdmin(2L)).thenReturn(facts);
        when(mapper.enabledRules()).thenReturn(rules());
        var farmer = service.forFarmer(1L, 2L);
        var admin = shared.forAdmin(2L);
        assertEquals(new BigDecimal("79.50"), farmer.score());
        assertEquals(admin, farmer);
    }

    @Test
    void fullScoreStillRequiresEvidence() {
        when(mapper.factsForFarmer(1L, 2L)).thenReturn(fullFacts());
        when(mapper.enabledRules()).thenReturn(rules());
        var report = service.forFarmer(1L, 2L);
        assertEquals(new BigDecimal("100.00"), report.score());
        assertTrue(report.dataReady());
        assertFalse(report.publicationReady());
    }

    @Test
    void otherFarmersBatchIsRejectedBeforeEvidenceOrRulesQuery() {
        var error = assertThrows(FarmerRecordProblem.class, () -> service.forFarmer(99L, 2L));
        assertEquals(404, error.getCode());
        verify(mapper).factsForFarmer(99L, 2L);
        verifyNoMoreInteractions(mapper);
    }

    @Test
    void invalidBatchIdIsRejectedBeforeQueryingDatabase() {
        var error = assertThrows(FarmerRecordProblem.class, () -> service.forFarmer(1L, -1L));
        assertEquals(400, error.getCode());
        verifyNoInteractions(mapper);
    }

    static CompletenessFacts fullFacts() {
        var facts = new CompletenessFacts();
        facts.setBatchStatus("SUBMITTED");
        facts.setBaseCount(1); facts.setProductCount(1); facts.setFarmCount(1);
        facts.setHarvestCount(1); facts.setQualityCount(1); facts.setCirculationCount(1);
        facts.setPassedQualityCount(1);
        return facts;
    }

    static List<CompletenessRuleConfig> rules() {
        String[] keys = {"BASE_INFO", "PRODUCT_INFO", "FARM_RECORD", "HARVEST_RECORD", "QUALITY_RECORD", "CIRCULATION_RECORD"};
        String[] weights = {"14.50", "10", "20.50", "20", "20", "15"};
        var result = new ArrayList<CompletenessRuleConfig>();
        for (int i = 0; i < keys.length; i++) {
            var rule = new CompletenessRuleConfig();
            rule.setRuleKey(keys[i]); rule.setRuleName(keys[i]);
            rule.setWeight(new BigDecimal(weights[i])); rule.setRequired(true);
            result.add(rule);
        }
        return result;
    }
}
