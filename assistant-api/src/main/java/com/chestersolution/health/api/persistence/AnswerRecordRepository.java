package com.chestersolution.health.api.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnswerRecordRepository extends JpaRepository<AnswerRecord, Long> {

    List<AnswerRecord> findTop20ByOrderByCreatedAtDesc();

    List<AnswerRecord> findByStatusOrderByCreatedAtDesc(ReviewStatus status);
}
