package com.workorder.agent.lc4j.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.*;
import com.workorder.agent.lc4j.entity.*;

public interface KnowledgeService {

    WorkKnowledge save(WorkKnowledge knowledge);
    Page<WorkKnowledge> list(Integer page, Integer pageSize, String keyword, String module);
    void delete(Long id);
    WorkKnowledge getById(Long id);
    void refreshIndex();
}
