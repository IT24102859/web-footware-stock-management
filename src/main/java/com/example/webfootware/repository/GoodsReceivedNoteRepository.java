package com.example.webfootware.repository;
import com.example.webfootware.entity.*;import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
public interface GoodsReceivedNoteRepository extends JpaRepository<GoodsReceivedNote,Long>{Optional<GoodsReceivedNote> findTopByGrnNumberStartingWithOrderByGrnNumberDesc(String prefix);boolean existsBySubmissionToken(String token);List<GoodsReceivedNote> findTop20ByOrderByReceivedDateDesc();}
