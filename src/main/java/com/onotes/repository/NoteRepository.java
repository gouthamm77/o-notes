package com.onotes.repository;

import com.onotes.model.Note;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NoteRepository extends JpaRepository<Note, Long> {

    Optional<Note> findByIdAndUserId(Long id, Long userId);

    List<Note> findAllByUserIdOrderByDoneAscUpdatedAtDesc(Long userId);

    List<Note> findAllByUserIdAndDoneOrderByUpdatedAtDesc(Long userId, boolean done);

    @Query("""
            SELECT n FROM Note n
            WHERE n.user.id = :userId
              AND (LOWER(n.title) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(n.content) LIKE LOWER(CONCAT('%', :query, '%')))
            ORDER BY n.done ASC, n.updatedAt DESC
            """)
    List<Note> searchByUserId(@Param("userId") Long userId, @Param("query") String query);

    @Query("""
            SELECT n FROM Note n
            WHERE n.user.id = :userId
              AND n.done = :done
              AND (LOWER(n.title) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(n.content) LIKE LOWER(CONCAT('%', :query, '%')))
            ORDER BY n.updatedAt DESC
            """)
    List<Note> searchByUserIdAndDone(
            @Param("userId") Long userId,
            @Param("done") boolean done,
            @Param("query") String query
    );

    long countByUserId(Long userId);

    long countByUserIdAndDone(Long userId, boolean done);
}
