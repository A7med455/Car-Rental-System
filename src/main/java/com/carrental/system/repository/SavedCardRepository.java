package com.carrental.system.repository;

import com.carrental.system.model.SavedCard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SavedCardRepository extends JpaRepository<SavedCard, Long> {
}