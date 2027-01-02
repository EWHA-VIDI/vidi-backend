package com.vidi.domain.youtube.repository

import com.vidi.domain.youtube.entity.Comment
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository

interface CommentRepository : JpaRepository<Comment, String> {
    @EntityGraph(attributePaths = ["video"])
    fun findAllByCommentIdIn(commentIds: Collection<String>): List<Comment>
}
