package com.nekova.backend.service;

import com.nekova.backend.repository.PostCollectionRepository;
import com.nekova.backend.repository.PostLikeRepository;
import com.nekova.backend.repository.UserFollowRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RecommendationService {

    @Autowired
    private PostLikeRepository postLikeRepository;

    @Autowired
    private PostCollectionRepository postCollectionRepository;

    @Autowired
    private UserFollowRepository userFollowRepository;

    public List<Long> getRecommendedPostIds(Long currentUserId) {
        Map<Long, Map<Long, Double>> userItemMatrix = new HashMap<>();

        // 修改点 1：通过 like.getUser().getId() 获取 ID
        postLikeRepository.findAll().forEach(like -> {
            if (like.getUser() != null && like.getPost() != null) {
                userItemMatrix.computeIfAbsent(like.getUser().getId(), k -> new HashMap<>())
                        .merge(like.getPost().getId(), 2.0, Double::sum);
            }
        });

        // 修改点 2：通过 coll.getUser().getId() 获取 ID
        postCollectionRepository.findAll().forEach(coll -> {
            if (coll.getUser() != null && coll.getPost() != null) {
                userItemMatrix.computeIfAbsent(coll.getUser().getId(), k -> new HashMap<>())
                        .merge(coll.getPost().getId(), 3.0, Double::sum);
            }
        });

        if (!userItemMatrix.containsKey(currentUserId) || userItemMatrix.get(currentUserId).isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, Double> currentUserInteractions = userItemMatrix.get(currentUserId);
        Map<Long, Double> userSimilarities = new HashMap<>();

        userItemMatrix.forEach((otherUserId, otherInteractions) -> {
            if (!otherUserId.equals(currentUserId)) {
                double similarity = calculateCosineSimilarity(currentUserInteractions, otherInteractions);
                if (similarity > 0) {
                    userSimilarities.put(otherUserId, similarity);
                }
            }
        });

        Map<Long, Double> postScores = new HashMap<>();
        userSimilarities.forEach((simUserId, simValue) -> {
            Map<Long, Double> simUserInteractions = userItemMatrix.get(simUserId);
            simUserInteractions.forEach((postId, score) -> {
                postScores.merge(postId, simValue * score, Double::sum);
            });
        });

        // 修改点 3：适配你 UserFollowRepository 中已有的方法名
        try {
            userFollowRepository.findByFollowerIdOrderByCreatedAtDesc(currentUserId)
                    .forEach(follow -> {
                        // 此处可以根据关注的人增加权重逻辑
                    });
        } catch (Exception e) {
            // 忽略异常
        }

        return postScores.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(100)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    private double calculateCosineSimilarity(Map<Long, Double> v1, Map<Long, Double> v2) {
        double dotProduct = 0.0, normA = 0.0, normB = 0.0;
        Set<Long> allPostIds = new HashSet<>(v1.keySet());
        allPostIds.addAll(v2.keySet());

        for (Long postId : allPostIds) {
            double score1 = v1.getOrDefault(postId, 0.0);
            double score2 = v2.getOrDefault(postId, 0.0);
            dotProduct += score1 * score2;
            normA += Math.pow(score1, 2);
            normB += Math.pow(score2, 2);
        }
        if (normA == 0 || normB == 0)
            return 0.0;
        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }
    
}