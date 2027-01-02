package com.vidi.domain.youtube.service

import com.vidi.domain.youtube.entity.Comment
import com.vidi.domain.youtube.repository.CommentRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class CommentQueryService(
    private val commentRepository: CommentRepository,
) {
    /** 댓글을 영상과 함께 읽는다. */
    fun getCommentsWithVideo(commentIds: Collection<String>): List<Comment> =
        if (commentIds.isEmpty()) emptyList() else commentRepository.findAllByCommentIdIn(commentIds)
}
