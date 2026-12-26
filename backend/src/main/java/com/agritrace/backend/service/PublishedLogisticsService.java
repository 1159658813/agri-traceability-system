package com.agritrace.backend.service;

import com.agritrace.backend.dao.FarmerProductionRecordMapper;
import com.agritrace.backend.dao.PublishedLogisticsMapper;
import com.agritrace.backend.dto.farmer.PublishedLogisticsForm;
import com.agritrace.backend.vo.farmer.BatchRecordInfo;
import com.agritrace.backend.vo.farmer.PublishedLogisticsRow;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublishedLogisticsService {
    private static final Set<String> EVENT_TYPES = Set.of("包装", "出库", "运输", "到达", "签收", "其他");
    private static final Pattern CITY = Pattern.compile("[\\p{IsHan}]{1,22}(?:市|州|盟|地区)");
    private static final Pattern REQUEST_KEY = Pattern.compile("[a-f0-9]{32}");

    private final FarmerProductionRecordMapper batchMapper;
    private final PublishedLogisticsMapper mapper;

    public PublishedLogisticsService(FarmerProductionRecordMapper batchMapper, PublishedLogisticsMapper mapper) {
        this.batchMapper = batchMapper;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<PublishedLogisticsRow> list(Long farmerId, Long batchId) {
        checkIds(farmerId, batchId);
        requirePublished(batchMapper.findBatch(farmerId, batchId));
        return mapper.list(farmerId, batchId);
    }

    @Transactional
    public void append(Long farmerId, Long batchId, PublishedLogisticsForm form) {
        checkIds(farmerId, batchId);
        // 与批次审核使用同一批次行锁；同一批次的重复提交在锁内判断。
        BatchRecordInfo batch = batchMapper.lockBatch(farmerId, batchId);
        requirePublished(batch);
        PublishedLogisticsForm clean = validate(form, batch);
        PublishedLogisticsRow previous = mapper.findByRequestKey(farmerId, batchId, clean.requestKey());
        if (previous != null) {
            if (sameEvent(previous, clean, farmerId)) return;
            throw new FarmerRecordProblem(409, "此录入请求已使用，请刷新记录后重新新增");
        }
        if (mapper.append(farmerId, batchId, clean) != 1) {
            throw new FarmerRecordProblem(409, "物流记录未保存，请刷新后重试");
        }
    }

    private void checkIds(Long farmerId, Long batchId) {
        if (farmerId == null || farmerId < 1) throw new FarmerRecordProblem(403, "当前账号没有操作权限");
        if (batchId == null || batchId < 1) throw new FarmerRecordProblem(400, "批次编号不正确");
    }

    private void requirePublished(BatchRecordInfo batch) {
        if (batch == null) throw new FarmerRecordProblem(404, "批次不存在或无权访问");
        if (!"PUBLISHED".equals(batch.getStatus())) {
            throw new FarmerRecordProblem(409, "只有已发布批次可追加发布后物流");
        }
    }

    private PublishedLogisticsForm validate(PublishedLogisticsForm form, BatchRecordInfo batch) {
        if (form == null || form.eventType() == null || !EVENT_TYPES.contains(form.eventType())) {
            throw new FarmerRecordProblem(400, "请选择物流事件类型");
        }
        LocalDateTime time = form.eventAt();
        if (time == null || time.isAfter(LocalDateTime.now())
                || (batch.getPlantingDate() != null && time.toLocalDate().isBefore(batch.getPlantingDate()))) {
            throw new FarmerRecordProblem(400, "事件时间不能为空、晚于当前时间或早于种植日期");
        }
        String city = optional(form.publicCity(), 24, "公开城市");
        if (city == null || !CITY.matcher(city).matches()) {
            throw new FarmerRecordProblem(400, "请输入城市、自治州、盟或地区名称，如济南市；不要填写详细地址");
        }
        if (form.requestKey() == null || !REQUEST_KEY.matcher(form.requestKey()).matches()) {
            throw new FarmerRecordProblem(400, "录入请求编号不正确，请重新打开录入表单");
        }
        return new PublishedLogisticsForm(form.eventType(), time.withNano(0), city,
                optional(form.detailPlace(), 150, "内部地点"),
                optional(form.logisticsNo(), 100, "物流单号"),
                optional(form.remark(), 500, "内部备注"), form.requestKey());
    }

    private String optional(String value, int max, String field) {
        if (value == null || value.isBlank()) return null;
        String text = value.trim();
        if (text.length() > max) throw new FarmerRecordProblem(400, field + "最多" + max + "个字符");
        return text;
    }

    private boolean sameEvent(PublishedLogisticsRow row, PublishedLogisticsForm form, Long farmerId) {
        return Objects.equals(row.getCreatedBy(), farmerId)
                && Objects.equals(row.getEventType(), form.eventType())
                && Objects.equals(row.getEventAt(), form.eventAt())
                && Objects.equals(row.getPublicCity(), form.publicCity())
                && Objects.equals(row.getDetailPlace(), form.detailPlace())
                && Objects.equals(row.getLogisticsNo(), form.logisticsNo())
                && Objects.equals(row.getRemark(), form.remark());
    }
}
