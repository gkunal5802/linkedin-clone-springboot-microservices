package com.linkedin.posts_service.service;

import com.linkedin.posts_service.entity.PostLikes;
import com.linkedin.posts_service.exceptions.BadRequestException;
import com.linkedin.posts_service.exceptions.ResourceNotFoundException;
import com.linkedin.posts_service.repository.PostLikeRepository;
import com.linkedin.posts_service.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PostLikeService {
    private final PostLikeRepository postLikeRepository;
    private final PostRepository postRepository;

    public void likePost(Long postId, Long userId) {
        log.info("Attempting to like a post with id: "+postId);
        boolean exists = postRepository.existsById(postId);
        if(!exists) throw new ResourceNotFoundException("Post not found with id: "+postId);

        boolean alreadyLiked = postLikeRepository.existsByUserIdAndPostId(userId,postId);
        if(alreadyLiked) throw new BadRequestException("Can not like a post which is already liked");

        PostLikes likes = new PostLikes();
        likes.setPostId(postId);
        likes.setUserId(userId);

        postLikeRepository.save(likes);
        log.info("Successfully liked a post with id: "+postId);
    }

    public void unlikePost(Long postId, Long userId) {
        log.info("Attempting to unlike a post with id: "+postId);
        boolean exists = postRepository.existsById(postId);
        if(!exists) throw new ResourceNotFoundException("Post not found with id: "+postId);

        boolean alreadyLiked = postLikeRepository.existsByUserIdAndPostId(userId,postId);
        if(!alreadyLiked) throw new BadRequestException("Can not unlike a post which is not liked");

        postLikeRepository.deleteByUserIdAndPostId(userId,postId);

        log.info("Successfully unliked a post with id: "+postId);
    }
}
