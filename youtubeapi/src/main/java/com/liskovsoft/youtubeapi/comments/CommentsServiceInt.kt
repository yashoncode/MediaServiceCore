package com.liskovsoft.youtubeapi.comments

import com.liskovsoft.mediaserviceinterfaces.data.CommentGroup
import com.liskovsoft.mediaserviceinterfaces.data.CommentItem
import com.liskovsoft.youtubeapi.comments.gen.getDislikeParams
import com.liskovsoft.youtubeapi.comments.gen.getLikeParams
import com.liskovsoft.youtubeapi.comments.gen.getActiveCommentItem
import com.liskovsoft.youtubeapi.comments.gen.getUnDislikeParams
import com.liskovsoft.youtubeapi.comments.gen.getUnLikeParams
import com.liskovsoft.youtubeapi.comments.gen.isDisliked
import com.liskovsoft.youtubeapi.comments.impl.CommentGroupImpl
import com.liskovsoft.googlecommon.common.helpers.RetrofitHelper
import com.liskovsoft.youtubeapi.next.v2.AccountFirst
import com.liskovsoft.youtubeapi.service.YouTubeSignInService

internal object CommentsServiceInt {
    private val mApi = RetrofitHelper.create(CommentsApi::class.java)

    fun getComments(key: String): CommentGroup? {
        val commentsResult = if (YouTubeSignInService.instance().isSigned)
            AccountFirst.get({ getCommentsResult(key) }, { getCommentsResult(key, false) }).value
        else
            getCommentsResult(key)
        return commentsResult?.let { CommentGroupImpl(it) }
    }

    fun toggleLike(key: String) {
        val commentsResult = getCommentsResult(key)
        val activeCommentItem = commentsResult?.getActiveCommentItem()
        val likeParam = activeCommentItem?.let { if (it.isLiked == true) it.getUnLikeParams() else it.getLikeParams() }
        likeParam?.let { getActionResult(it) }
    }

    fun toggleDislike(key: String) {
        val commentsResult = getCommentsResult(key)
        val activeCommentItem = commentsResult?.getActiveCommentItem()
        val dislikeParam = activeCommentItem?.let { if (it.isDisliked()) it.getUnDislikeParams() else it.getDislikeParams() }
        dislikeParam?.let { getActionResult(it) }
    }

    // NEWTUBE(write-comments): each returns YouTube's answer or throws with its reason.

    fun createComment(videoId: String, commentText: String): CommentItem = CommentWriteAnswers.createdComment(
        RetrofitHelper.getWithErrors(mApi.createComment(CommentsApiParams.getCreateCommentQuery(videoId, commentText))))

    fun createReply(videoId: String, parentCommentId: String, commentText: String): CommentItem =
        CommentWriteAnswers.createdComment(RetrofitHelper.getWithErrors(mApi.createCommentReply(
            CommentsApiParams.getCreateReplyQuery(videoId, parentCommentId, commentText))))

    /** MEETUBE(issue #483): YouTube answers an edit like a new comment: the comment, as it reads now. */
    fun updateComment(videoId: String, commentId: String, commentText: String): CommentItem =
        CommentWriteAnswers.createdComment(RetrofitHelper.getWithErrors(mApi.updateComment(
            CommentsApiParams.getUpdateCommentQuery(videoId, commentId, commentText))))

    fun deleteComment(videoId: String, commentId: String) = CommentWriteAnswers.checkDeleted(
        RetrofitHelper.getWithErrors(mApi.commentActionWithAnswer(CommentsApiParams.getDeleteCommentQuery(videoId, commentId))),
        commentId)

    private fun getCommentsResult(commentsKey: String, auth: Boolean = true) =
        RetrofitHelper.get(mApi.getComments(CommentsApiParams.getCommentsQuery(commentsKey)), auth)

    private fun getActionResult(actionKey: String) = RetrofitHelper.get(mApi.commentAction(CommentsApiParams.getActionQuery(actionKey)))
}