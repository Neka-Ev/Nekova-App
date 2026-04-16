package com.nekova.backend.web;

import com.nekova.backend.dto.ActionDTO;
import com.nekova.backend.dto.PostCreateDTO;
import com.nekova.backend.dto.PostDetailVO;
import com.nekova.backend.dto.PostVO;
import com.nekova.backend.service.PostService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 帖子相关接口控制器
 */
@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    /**
     * 获取帖子列表
     * 支持：推荐算法(CF)、关注人动态、关键词搜索、多维排序
     * 
     * @param tab    频道标识：recommend(推荐), follow(关注)
     * @param sort   排序方式：latest(最新), likes(点赞最多), bookmarks(收藏/热度最多)
     * @param q      搜索关键词
     * @param userId 当前登录用户ID（用于个性化推荐和关注过滤）
     */
    @GetMapping
    public ResponseEntity<List<PostVO>> getPosts(
            @RequestParam(defaultValue = "recommend") String tab,
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long userId) {

        // 调用 Service 层处理过滤和协同过滤推荐逻辑
        List<PostVO> posts = postService.getFilteredPosts(tab, sort, q, userId);
        return ResponseEntity.ok(posts);
    }

    /**
     * 获取帖子详情
     * 
     * @param id     帖子ID
     * @param userId 当前用户ID（用于判断该用户是否已对该帖点赞、收藏）
     */
    @GetMapping("/{id}")
    public ResponseEntity<PostDetailVO> getPostDetail(
            @PathVariable Long id,
            @RequestParam(required = false) Long userId) {
        return ResponseEntity.ok(postService.getPostDetail(id, userId));
    }

    /**
     * 发布新帖子
     */
    @PostMapping
    public ResponseEntity<String> createPost(@RequestBody PostCreateDTO dto) {
        postService.createPost(dto);
        return ResponseEntity.ok("发帖成功");
    }

    /**
     * 点赞 / 取消点赞
     * 
     * @param id  帖子ID
     * @param dto 包含 userId 的数据传输对象
     */
    @PostMapping("/{id}/like")
    public ResponseEntity<Boolean> toggleLike(@PathVariable Long id, @RequestBody ActionDTO dto) {
        // currentState: true 代表点赞成功，false 代表取消点赞
        boolean currentState = postService.toggleLike(id, dto.getUserId());
        return ResponseEntity.ok(currentState);
    }

    /**
     * 收藏 / 取消收藏
     * 
     * @param id  帖子ID
     * @param dto 包含 userId 的数据传输对象
     */
    @PostMapping("/{id}/collect")
    public ResponseEntity<Boolean> toggleCollect(@PathVariable Long id, @RequestBody ActionDTO dto) {
        // currentState: true 代表收藏成功，false 代表取消收藏
        boolean currentState = postService.toggleCollection(id, dto.getUserId());
        return ResponseEntity.ok(currentState);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deletePost(
            @PathVariable Long id,
            @RequestParam Long userId
    ) {
        postService.deletePost(id, userId);
        return ResponseEntity.ok("帖子已删除");
    }
}