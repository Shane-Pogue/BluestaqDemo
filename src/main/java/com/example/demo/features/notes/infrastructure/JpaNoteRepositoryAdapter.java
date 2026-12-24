package com.example.demo.features.notes.infrastructure;

import com.example.demo.features.notes.domain.Note;
import com.example.demo.features.notes.entity.NoteEntity;
import com.example.demo.features.notes.service.NoteRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaNoteRepositoryAdapter implements NoteRepository {

    private final SpringDataNoteJpaRepository jpaRepository;

    public JpaNoteRepositoryAdapter(SpringDataNoteJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Page<Note> findAllOrdered(Pageable pageable) {
        return jpaRepository.findAllByOrderByUpdatedAtDescIdDesc(pageable)
                .map(NoteEntity::toDomain);
    }

    @Override
    public Page<Note> searchByText(String escapedQuery, Pageable pageable) {
        return jpaRepository.searchEscaped(escapedQuery, pageable)
                .map(NoteEntity::toDomain);
    }

    @Override
    public Optional<Note> findById(Long noteId) {
        return jpaRepository.findById(noteId).map(NoteEntity::toDomain);
    }

    @Override
    public Note save(Note note) {
        NoteEntity saved = jpaRepository.saveAndFlush(NoteEntity.fromDomain(note));
        return saved.toDomain();
    }

    @Override
    public void delete(Note note) {
        jpaRepository.delete(NoteEntity.fromDomain(note));
    }
}
