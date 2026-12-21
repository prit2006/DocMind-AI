package com.substring.docmind.repository.visualizer;

import com.substring.docmind.entity.visualizer.FunctionCall;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FunctionCallRepository extends JpaRepository<FunctionCall, Long> {

    @Query("""
            SELECT fc FROM FunctionCall fc
            JOIN FETCH fc.caller
            LEFT JOIN FETCH fc.callee
            WHERE fc.project.id = :projectId
            """)
    List<FunctionCall> findByProjectIdWithFunctions(@Param("projectId") Long projectId);

    @Query("""
            SELECT fc FROM FunctionCall fc
            JOIN FETCH fc.caller
            LEFT JOIN FETCH fc.callee
            WHERE fc.project.id = :projectId
              AND (fc.caller.id = :functionId OR fc.callee.id = :functionId)
            """)
    List<FunctionCall> findByProjectIdAndFunctionId(@Param("projectId") Long projectId, @Param("functionId") Long functionId);

    @Modifying
    @Query("DELETE FROM FunctionCall fc WHERE fc.project.id = :projectId")
    void deleteByProjectId(@Param("projectId") Long projectId);
}
