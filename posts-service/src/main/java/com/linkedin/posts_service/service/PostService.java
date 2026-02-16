package com.linkedin.posts_service.service;

import com.linkedin.posts_service.auth.UserContextHolder;
import com.linkedin.posts_service.client.ConnectionsClient;
import com.linkedin.posts_service.dto.PersonDto;
import com.linkedin.posts_service.dto.PostCreateRequestDto;
import com.linkedin.posts_service.dto.PostDto;
import com.linkedin.posts_service.entity.Post;
import com.linkedin.posts_service.event.PostCreatedEvent;
import com.linkedin.posts_service.exceptions.ResourceNotFoundException;
import com.linkedin.posts_service.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PostService {
    private final PostRepository postRepository;
    private final ModelMapper modelMapper;
    private final ConnectionsClient connectionsClient;
    private final KafkaTemplate<Long, PostCreatedEvent> kafkaTemplate;

    public PostDto createPost(PostCreateRequestDto postDto) {
        Long userId = UserContextHolder.getCurrentUserId();
        Post post = modelMapper.map(postDto,Post.class);
        post.setUserId(userId);
        Post savedPost = postRepository.save(post);

        // this event is an object to store the info about the post
        PostCreatedEvent postCreatedEvent = PostCreatedEvent.builder()
                .postId(savedPost.getId())
                .creatorId(userId)
                .content(savedPost.getContent())
                .build();

        // this template will send the info of post to topic created which further can be passed to consumer
        kafkaTemplate.send("post-created-topic", postCreatedEvent);
        return modelMapper.map(post,PostDto.class);
    }

    public PostDto getPostById(Long postId) {
        log.debug("Retrieving post with ID: {} ",postId);
        Long userId = UserContextHolder.getCurrentUserId();

        List<PersonDto> firstConnections = connectionsClient.getFirstConnections();

        // TODO send notifications to all connections

        Post post = postRepository.findById(postId).orElseThrow(() ->
                new ResourceNotFoundException("Post not found with id: "+postId));
        return modelMapper.map(post,PostDto.class);
    }

    public List<PostDto> getAllPostsOfUser(Long userId) {
        List<Post> posts = postRepository.getPostByUserId(userId);
        return posts.stream()
                .map((post) -> modelMapper.map(post,PostDto.class))
                .collect(Collectors.toList());
    }
}
