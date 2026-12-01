package ru.skillbox.socialnetwork.post.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.skillbox.socialnetwork.post.entity.Post;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, UUID>, JpaSpecificationExecutor<Post> {

    @Query("""
    SELECT p.authorId
    FROM Post p
    WHERE p.id = :postId
      AND p.isDeleted = false
    """)
    Optional<UUID> getAuthorIdByPostId(@Param("postId") UUID postId);

    @Query("""
    SELECT DISTINCT tag
    FROM Post p
    JOIN p.tags tag
    WHERE p.isDeleted = false
      AND LOWER(tag) LIKE LOWER(CONCAT('%', :name, '%'))
    ORDER BY tag
    """)
    List<String> searchTagNames(@Param("name") String name, Pageable pageable);

    List<Post> findAllByAuthorId(UUID authorId);
}
