package com.workorder.agent.lc4j.mapper;

import com.baomidou.mybatisplus.core.mapper.*;
import com.workorder.agent.lc4j.entity.*;
import org.apache.ibatis.annotations.*;
import org.apache.ibatis.annotations.Mapper;

import java.util.*;

@Mapper
public interface WorkOrderMapper extends BaseMapper<WorkOrder> {

    @Select("SELECT work_type, COUNT(*) as cnt FROM work_order " +
            "WHERE create_time >= #{start} AND create_time <= #{end} " +
            "GROUP BY work_type")
    List<Map<String, Object>> countByType(@Param("start") String start, @Param("end") String end);

    @Select("SELECT module, COUNT(*) as cnt FROM work_order " +
            "WHERE create_time >= #{start} AND create_time <= #{end} " +
            "GROUP BY module ORDER BY cnt DESC")
    List<Map<String, Object>> countByModule(@Param("start") String start, @Param("end") String end);

    @Select("SELECT priority, COUNT(*) as cnt FROM work_order " +
            "WHERE create_time >= #{start} AND create_time <= #{end} " +
            "GROUP BY priority")
    List<Map<String, Object>> countByPriority(@Param("start") String start, @Param("end") String end);

    @Select("SELECT * FROM work_order WHERE status IN (0, 1) " +
            "AND create_time <= #{deadline} " +
            "ORDER BY priority ASC, create_time ASC")
    List<WorkOrder> findTimeoutOrders(@Param("deadline") String deadline);

    @Select("SELECT COUNT(*) FROM work_order WHERE create_time >= #{start}")
    Long countSince(@Param("start") String start);
}
