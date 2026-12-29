package com.vidi.domain.analysis.repository

import com.vidi.domain.analysis.entity.ProductMention
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface ProductMentionRepository : JpaRepository<ProductMention, Long> {
    /**
     * 이 제품을 언급했지만 어느 의심 군집에도 들지 않은 댓글 수와, 그중 업로드 후 earlySeconds 안에 달린 댓글 수.
     *
     * 댓글이 많을 수 있어 읽어 오지 않고 DB에서 세려고 comment 테이블을 ID로 함께 조회한다.
     */
    @Query(
        """
        select new com.vidi.domain.analysis.repository.OrdinaryCommentCount(
            count(c),
            count(case when timestampdiff(second, v.publishedAt, c.publishedAt) <= :earlySeconds then 1 end)
        )
        from Comment c join c.video v
        where exists (
                select 1 from ProductMention m
                where m.commentId = c.commentId and m.productId = :productId and m.isPrimary = true
            )
          and not exists (select 1 from ClusterMember cm where cm.commentId = c.commentId)
        """,
    )
    fun countOrdinaryComments(
        productId: Long,
        earlySeconds: Long,
    ): OrdinaryCommentCount
}
