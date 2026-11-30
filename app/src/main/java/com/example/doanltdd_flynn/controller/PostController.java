package com.example.doanltdd_flynn.controller;

import com.example.doanltdd_flynn.modell.Comment;
import com.example.doanltdd_flynn.modell.PlantSuggestion;
import com.example.doanltdd_flynn.modell.Post;
import com.example.doanltdd_flynn.modell.PostCategory;
import com.example.doanltdd_flynn.repository.ImageRepository;
import com.example.doanltdd_flynn.repository.PlantSuggestionRepository;
import com.example.doanltdd_flynn.repository.PostRepository;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;

import java.util.ArrayList;
import java.util.List;

public class PostController {

    public static final int MAX_CONTENT = 1000;
    public static final int MAX_COMMENT = 500;
    public static final int MAX_HASHTAGS = 3;

    private final PostRepository postRepository;
    private final PlantSuggestionRepository plantSuggestionRepository;
    private final ImageRepository imageRepository;

    public PostController() {
        postRepository = new PostRepository();
        plantSuggestionRepository = new PlantSuggestionRepository();
        imageRepository = new ImageRepository();
    }

    // Kiểm tra dữ liệu bài viết. Trả về lỗi, hoặc null nếu hợp lệ.
    private String validate(Post post) {
        if (post == null || post.getAuthorId() == null) {
            return "Vui lòng đăng nhập để đăng bài";
        }
        String content = post.getContent() == null ? "" : post.getContent().trim();
        if (content.isEmpty()) {
            return "Vui lòng nhập nội dung bài viết";
        }
        if (content.length() > MAX_CONTENT) {
            return "Nội dung tối đa " + MAX_CONTENT + " ký tự";
        }
        if (post.getHashtags() != null && post.getHashtags().size() > MAX_HASHTAGS) {
            return "Chỉ gắn tối đa " + MAX_HASHTAGS + " cây";
        }
        return null;
    }

    public void createPost(Post post,
                           OnSuccessListener<Void> successListener,
                           OnFailureListener failureListener) {

        String error = validate(post);
        if (error != null) {
            failureListener.onFailure(new IllegalArgumentException(error));
            return;
        }
        post.setContent(post.getContent().trim());
        if (post.getCategory() == null) post.setCategory(PostCategory.SHARE);
        post.setCreatedAt(System.currentTimeMillis());
        post.setLikedBy(new ArrayList<>());
        post.setCommentCount(0);

        postRepository.insert(post, successListener, failureListener);
    }

    public void updatePost(Post post,
                           OnSuccessListener<Void> successListener,
                           OnFailureListener failureListener) {

        String error = validate(post);
        if (error != null || post.getPostId() == null) {
            failureListener.onFailure(new IllegalArgumentException(
                    error != null ? error : "Không xác định được bài viết cần sửa"));
            return;
        }
        post.setContent(post.getContent().trim());
        postRepository.update(post, successListener, failureListener);
    }


    // Đăng bài kèm ảnh (image = null thì đăng không ảnh)
    public void createPost(Post post, byte[] image,
                           OnSuccessListener<Void> successListener,
                           OnFailureListener failureListener) {
        if (image == null) {
            createPost(post, successListener, failureListener);
            return;
        }
        String error = validate(post);
        if (error != null) {
            failureListener.onFailure(new IllegalArgumentException(error));
            return;
        }
        imageRepository.upload(post.getAuthorId(), image, url -> {
            post.setImageUrl(url);
            createPost(post, successListener, failureListener);
        }, failureListener);
    }

    // Sửa bài kèm ảnh mới (image = null thì giữ nguyên imageUrl hiện có trong post)
    public void updatePost(Post post, byte[] image,
                           OnSuccessListener<Void> successListener,
                           OnFailureListener failureListener) {
        if (image == null) {
            updatePost(post, successListener, failureListener);
            return;
        }
        String error = validate(post);
        if (error != null) {
            failureListener.onFailure(new IllegalArgumentException(error));
            return;
        }
        imageRepository.upload(post.getAuthorId(), image, url -> {
            post.setImageUrl(url);
            updatePost(post, successListener, failureListener);
        }, failureListener);
    }

    // Xóa ảnh trên Storage (không báo lỗi)
    public void deleteImage(String url) {
        imageRepository.deleteByUrl(url);
    }

    // Xóa bài viết kèm ảnh
    public void deletePost(Post post,
                           OnSuccessListener<Void> successListener,
                           OnFailureListener failureListener) {
        postRepository.delete(post.getPostId(), unused -> {
            imageRepository.deleteByUrl(post.getImageUrl());
            successListener.onSuccess(unused);
        }, failureListener);
    }

    // Danh sách bài viết: lọc theo hashtag (server) và chuyên mục (phía máy)
    public void getPosts(String hashtag, PostCategory category,
                         OnSuccessListener<List<Post>> successListener,
                         OnFailureListener failureListener) {

        OnSuccessListener<List<Post>> filter = list -> {
            if (category == null) {
                successListener.onSuccess(list);
                return;
            }
            List<Post> out = new ArrayList<>();
            for (Post p : list) {
                if (p.getCategory() == category) out.add(p);
            }
            successListener.onSuccess(out);
        };

        if (hashtag != null && !hashtag.isEmpty()) {
            postRepository.getByHashtag(hashtag, filter, failureListener);
        } else {
            postRepository.getAll(filter, failureListener);
        }
    }

    // Dùng cho màn hình Cá nhân > Quản lý bài viết
    public void getMyPosts(String userId,
                           OnSuccessListener<List<Post>> successListener,
                           OnFailureListener failureListener) {
        postRepository.getByAuthor(userId, successListener, failureListener);
    }

    public void getPost(String postId,
                        OnSuccessListener<Post> successListener,
                        OnFailureListener failureListener) {
        postRepository.findById(postId, successListener, failureListener);
    }

    public void deletePost(String postId,
                           OnSuccessListener<Void> successListener,
                           OnFailureListener failureListener) {
        postRepository.delete(postId, successListener, failureListener);
    }

    public void setLike(String postId, String userId, boolean like,
                        OnSuccessListener<Void> successListener,
                        OnFailureListener failureListener) {
        postRepository.setLike(postId, userId, like, successListener, failureListener);
    }

    public void addComment(Comment comment,
                           OnSuccessListener<Void> successListener,
                           OnFailureListener failureListener) {

        if (comment == null || comment.getPostId() == null || comment.getAuthorId() == null) {
            failureListener.onFailure(new IllegalArgumentException("Vui lòng đăng nhập để bình luận"));
            return;
        }
        String content = comment.getContent() == null ? "" : comment.getContent().trim();
        if (content.isEmpty()) {
            failureListener.onFailure(new IllegalArgumentException("Vui lòng nhập bình luận"));
            return;
        }
        if (content.length() > MAX_COMMENT) {
            failureListener.onFailure(new IllegalArgumentException(
                    "Bình luận tối đa " + MAX_COMMENT + " ký tự"));
            return;
        }
        comment.setContent(content);
        comment.setCreatedAt(System.currentTimeMillis());

        postRepository.addComment(comment, successListener, failureListener);
    }

    public void getComments(String postId,
                            OnSuccessListener<List<Comment>> successListener,
                            OnFailureListener failureListener) {
        postRepository.getComments(postId, successListener, failureListener);
    }

    public void deleteComment(String postId, String commentId,
                              OnSuccessListener<Void> successListener,
                              OnFailureListener failureListener) {
        postRepository.deleteComment(postId, commentId, successListener, failureListener);
    }

    // Cây trong Bách khoa dùng để gắn hashtag
    public void getPlantSuggestions(OnSuccessListener<List<PlantSuggestion>> successListener,
                                    OnFailureListener failureListener) {
        plantSuggestionRepository.getSuggestions(successListener, failureListener);
    }
}
