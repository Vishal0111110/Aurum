package com.example.domain.repository;

import com.example.domain.entity.PositionSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for PositionSnapshot entity
 * Provides queries for historical position performance tracking
 */
@Repository
public interface PositionSnapshotRepository extends JpaRepository<PositionSnapshot, Long> {

    /**
     * Find snapshots for a position within a time range
     */
    @Query("SELECT ps FROM PositionSnapshot ps WHERE ps.position.id = :positionId " +
           "AND ps.timestamp >= :startTime AND ps.timestamp <= :endTime " +
           "ORDER BY ps.timestamp ASC")
    List<PositionSnapshot> findByPositionIdAndTimeRange(
        @Param("positionId") Long positionId,
        @Param("startTime") LocalDateTime startTime,
        @Param("endTime") LocalDateTime endTime
    );

    /**
     * Find the most recent N snapshots for a position
     */
    @Query("SELECT ps FROM PositionSnapshot ps WHERE ps.position.id = :positionId " +
           "ORDER BY ps.timestamp DESC")
    List<PositionSnapshot> findRecentByPositionId(@Param("positionId") Long positionId);

    /**
     * Find the latest snapshot for a position
     */
    @Query("SELECT ps FROM PositionSnapshot ps WHERE ps.position.id = :positionId " +
           "ORDER BY ps.timestamp DESC LIMIT 1")
    Optional<PositionSnapshot> findLatestByPositionId(@Param("positionId") Long positionId);

    /**
     * Find snapshots for a position after a specific time (from purchase date)
     */
    @Query("SELECT ps FROM PositionSnapshot ps WHERE ps.position.id = :positionId " +
           "AND ps.timestamp >= :startTime " +
           "ORDER BY ps.timestamp ASC")
    List<PositionSnapshot> findByPositionIdAfter(
        @Param("positionId") Long positionId,
        @Param("startTime") LocalDateTime startTime
    );

    /**
     * Find all snapshots since position creation
     */
    @Query("SELECT ps FROM PositionSnapshot ps " +
           "WHERE ps.position.id = :positionId " +
           "AND ps.timestamp >= (SELECT p.createdAt FROM Position p WHERE p.id = :positionId) " +
           "ORDER BY ps.timestamp ASC")
    List<PositionSnapshot> findAllSincePositionCreation(@Param("positionId") Long positionId);

    /**
     * Delete old snapshots older than a specific date
     */
    @Query("DELETE FROM PositionSnapshot ps WHERE ps.timestamp < :cutoffDate")
    void deleteOlderThan(@Param("cutoffDate") LocalDateTime cutoffDate);

    /**
     * Count snapshots for a position
     */
    @Query("SELECT COUNT(ps) FROM PositionSnapshot ps WHERE ps.position.id = :positionId")
    long countByPositionId(@Param("positionId") Long positionId);

       /**
        * Delete all snapshots for a position
        */
       @Modifying
       @Query("DELETE FROM PositionSnapshot ps WHERE ps.position.id = :positionId")
       void deleteByPositionId(@Param("positionId") Long positionId);
}
