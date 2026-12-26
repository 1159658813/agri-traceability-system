package com.agritrace.backend.service;

import com.agritrace.backend.dao.PublicTraceMapper;
import com.agritrace.backend.dao.TracePhotoMapper;
import com.agritrace.backend.vo.attachment.BatchPhoto;
import com.agritrace.backend.vo.attachment.PublicPhoto;
import com.agritrace.backend.vo.trace.PublicTraceBatchRow;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class TracePhotoService {
    private static final int BATCH_LIMIT = 20;
    private static final Set<String> TYPES = Set.of("BATCH", "FARM", "HARVEST", "QUALITY");
    private static final Pattern TRACE_CODE = Pattern.compile("[A-Za-z0-9_-]{4,80}");
    private final TracePhotoMapper mapper;
    private final PublicTraceMapper publicTraceMapper;
    private final TracePhotoStorage storage;

    public TracePhotoService(TracePhotoMapper mapper, PublicTraceMapper publicTraceMapper,
                             TracePhotoStorage storage) {
        this.mapper = mapper;
        this.publicTraceMapper = publicTraceMapper;
        this.storage = storage;
    }

    @Transactional(readOnly = true)
    public List<BatchPhoto> listFarmer(Long farmerId, Long batchId) {
        ownedBatch(farmerId, batchId, false);
        return mapper.list(batchId);
    }

    @Transactional(readOnly = true)
    public Path farmerPhoto(Long farmerId, Long batchId, Long photoId) {
        ownedBatch(farmerId, batchId, false);
        return storage.find(mapper.findKey(batchId, photoId));
    }

    @Transactional
    public void upload(Long farmerId, Long batchId, String type, Long recordId,
                       boolean publicVisible, MultipartFile file) {
        ownedBatch(farmerId, batchId, true);
        validateRelation(batchId, type, recordId);
        if (mapper.count(batchId) >= BATCH_LIMIT) {
            throw new TracePhotoProblem(409, "每个批次最多上传20张照片");
        }
        String key = storage.store(file);
        try {
            // 数据库回滚时清理新增文件，避免留下无所属记录的照片。
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) storage.remove(key);
                }
            });
        } catch (RuntimeException ex) {
            storage.remove(key);
            throw ex;
        }
        if (mapper.insert(batchId, type, recordId, key, publicVisible, farmerId) != 1) {
            throw new TracePhotoProblem(409, "照片记录保存失败");
        }
    }

    @Transactional
    public void delete(Long farmerId, Long batchId, Long photoId) {
        ownedBatch(farmerId, batchId, true);
        String key = mapper.findKey(batchId, photoId);
        if (key == null || mapper.delete(batchId, photoId) != 1) {
            throw new TracePhotoProblem(404, "照片不存在或无权修改");
        }
        // 先提交删除元数据，再删除文件；回滚时保留原文件。
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                storage.remove(key);
            }
        });
    }

    @Transactional(readOnly = true)
    public List<BatchPhoto> listAdmin(Long batchId) {
        if (mapper.batchExists(batchId) == 0) throw missingBatch();
        return mapper.list(batchId);
    }

    @Transactional(readOnly = true)
    public Path adminPhoto(Long batchId, Long photoId) {
        return storage.find(mapper.findKey(batchId, photoId));
    }

    @Transactional(readOnly = true)
    public List<PublicPhoto> listPublic(String traceCode) {
        return mapper.listPublic(publishedBatch(traceCode));
    }

    @Transactional(readOnly = true)
    public Path publicPhoto(String traceCode, Long photoId) {
        return storage.find(mapper.findPublicKey(publishedBatch(traceCode), photoId));
    }

    private void ownedBatch(Long farmerId, Long batchId, boolean writable) {
        if (batchId == null || batchId < 1) throw missingBatch();
        String status = writable ? mapper.lockOwnedStatus(farmerId, batchId) : mapper.ownedStatus(farmerId, batchId);
        if (status == null) throw missingBatch();
        if (writable && !"DRAFT".equals(status) && !"REJECTED".equals(status)) {
            throw new TracePhotoProblem(409, "只有草稿或已驳回批次可以增删照片");
        }
    }

    private void validateRelation(Long batchId, String type, Long recordId) {
        if (type == null || !TYPES.contains(type)) {
            throw new TracePhotoProblem(400, "请选择照片类别");
        }
        if ("BATCH".equals(type)) {
            if (recordId != null) throw new TracePhotoProblem(400, "产品照片不关联单条过程记录");
            return;
        }
        if (recordId == null || recordId < 1) {
            throw new TracePhotoProblem(400, "请先登记并选择对应的过程记录");
        }
        int found = switch (type) {
            case "FARM" -> mapper.farmExists(batchId, recordId);
            case "HARVEST" -> mapper.harvestExists(batchId, recordId);
            case "QUALITY" -> mapper.qualityExists(batchId, recordId);
            default -> 0;
        };
        if (found != 1) throw new TracePhotoProblem(404, "关联记录不存在或不属于该批次");
    }

    private Long publishedBatch(String traceCode) {
        if (traceCode == null || !TRACE_CODE.matcher(traceCode).matches()) {
            throw new TracePhotoProblem(400, "溯源码格式不正确");
        }
        // 使用与公众溯源查询完全相同的发布状态、主体及基地/产品有效性条件。
        PublicTraceBatchRow batch = publicTraceMapper.findPublished(traceCode);
        if (batch == null) throw missingBatch();
        return batch.id();
    }

    private TracePhotoProblem missingBatch() {
        return new TracePhotoProblem(404, "批次不存在或无权查看");
    }
}
