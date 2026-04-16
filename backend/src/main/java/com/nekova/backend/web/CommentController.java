package com.nekova.backend.web;

import com.nekova.backend.dto.CommentCreateDTO;
import com.nekova.backend.dto.CommentVO;
import com.nekova.backend.entity.Comment;
import com.nekova.backend.entity.Post;
import com.nekova.backend.entity.User;
import com.nekova.backend.repository.CommentRepository;
import com.nekova.backend.repository.PostRepository;
import com.nekova.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;

    // 获取某篇帖子的所有评论
    @GetMapping("/post/{postId}")
    public ResponseEntity<List<CommentVO>> getCommentsByPostId(@PathVariable Long postId) {
        List<Comment> comments = commentRepository.findByPostIdOrderByCreatedAtDesc(postId);
        List<CommentVO> vos = comments.stream().map(c -> CommentVO.builder()
                .id(c.getId())
                .authorId(c.getAuthor().getId())
                .authorName(c.getAuthor().getNickname())
                .avatarUrl(c.getAuthor().getAvatarUrl())
                .authorIpLocation(c.getAuthor().getIpLocation())
                .content(c.getContent())
                .createdAt(c.getCreatedAt())
                .build()).collect(Collectors.toList());
        return ResponseEntity.ok(vos);
    }

    // 发表评论
    @PostMapping
    @Transactional
    public ResponseEntity<String> createComment(@RequestBody CommentCreateDTO dto) {
        User author = userRepository.findById(dto.getAuthorId()).orElseThrow(() -> new RuntimeException("用户不存在"));
        Post post = postRepository.findById(dto.getPostId()).orElseThrow(() -> new RuntimeException("帖子不存在"));

        Comment comment = Comment.builder()
                .content(dto.getContent())
                .author(author)
                .post(post)
                .build();
        commentRepository.save(comment);

        // 帖子的评论数 +1
        post.setCommentCount(post.getCommentCount() + 1);
        postRepository.save(post);

        return ResponseEntity.ok("评论成功");
    }

    @DeleteMapping("/{commentId}")
    @Transactional
    public ResponseEntity<String> deleteComment(
            @PathVariable Long commentId,
            @RequestParam Long userId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new RuntimeException("评论不存在"));

        if (userId == null || !comment.getAuthor().getId().equals(userId)) {
            throw new RuntimeException("仅评论作者可删除评论");
        }

        Post post = comment.getPost();
        commentRepository.delete(comment);

        long latestCount = commentRepository.countByPostId(post.getId());
        post.setCommentCount((int) Math.max(0, latestCount));
        postRepository.save(post);

        return ResponseEntity.ok("评论已删除");
    }
}