package com.example.demo.features.notes.infrastructure;

import com.example.demo.features.notes.entity.NoteEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataNoteJpaRepository extends JpaRepository<NoteEntity, Long> {

    Page<NoteEntity> findAllByOrderByUpdatedAtDescIdDesc(Pageable pageable);

    @Query("""
        SELECT n FROM NoteEntity n
        WHERE LOWER(n.title) LIKE LOWER(CONCAT('%', :escapedQuery, '%')) ESCAPE '\\'
           OR LOWER(n.content) LIKE LOWER(CONCAT('%', :escapedQuery, '%')) ESCAPE '\\'
        ORDER BY n.updatedAt DESC, n.id DESC
        """)
    Page<NoteEntity> searchEscaped(@Param("escapedQuery") String escapedQuery, Pageable pageable);
}
