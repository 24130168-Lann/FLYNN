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
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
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

    private String validateSignedInUser(String expectedUserId) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null || currentUser.isAnonymous()) {
            return "Vui lòng đăng nhập bằng tài khoản thành viên";
        }
        if (expectedUserId == null || !currentUser.getUid().equals(expectedUserId)) {
            return "Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.";
        }
        return null;
    }

    // Kiểm tra dữ liệu bài viết. Trả về lỗi, hoặc null nếu hợp lệ.
    private String validate(Post post) {

        if (post == null) {
            return "Dữ liệu bài viết không hợp lệ";
        }

        String userError = validateSignedInUser(post.getAuthorId());
        if (userError != null) {
            return userError;
        }

        String content = post.getContent() == null
                ? ""
                : post.getContent().trim();

        if (content.isEmpty()) {
            return "Vui lòng nhập nội dung bài viết";
        }

        if (content.length() > MAX_CONTENT) {
            return "Nội dung tối đa " + MAX_CONTENT + " ký tự";
        }

        if (post.getHashtags() != null
                && post.getHashtags().size() > MAX_HASHTAGS) {

            return "Chỉ gắn tối đa " + MAX_HASHTAGS + " cây";
        }

        return null;
    }


    /** Tạo bài viết không kèm ảnh. */
    public void createPost(Post post,
                           OnSuccessListener<Void> successListener,
                           OnFailureListener failureListener) {

        String error = validate(post);

        if (error != null) {
            failureListener.onFailure(new IllegalArgumentException(error));
            return;
        }

        post.setContent(post.getContent().trim());

        if (post.getCategory() == null) {
            post.setCategory(PostCategory.SHARE);
        }

        post.setCreatedAt(System.currentTimeMillis());
        post.setLikedBy(new ArrayList<>());
        post.setCommentCount(0);

        postRepository.insert(post, successListener, failureListener);
    }

    /** Cập nhật bài viết nhưng không thay đổi ảnh hiện tại. */
    public void updatePost(Post post,
                           OnSuccessListener<Void> successListener,
                           OnFailureListener failureListener) {

        String error = validate(post);

        if (error != null || post.getPostId() == null
                || post.getPostId().trim().isEmpty()) {

            failureListener.onFailure(new IllegalArgumentException(
                    error != null
                            ? error
                            : "Không xác định được bài viết cần sửa"
            ));
            return;
        }

        post.setContent(post.getContent().trim());
        postRepository.update(post, successListener, failureListener);
    }

    public void createPost(Post post,
                           byte[] image,
                           OnSuccessListener<Void> successListener,
                           OnFailureListener failureListener) {

        if (image == null) {

            createPost(post, successListener, failureListener);
            return;
        }

        String error = validate(post);

        if (error != null) {

            failureListener.onFailure(
                    new IllegalArgumentException(error)
            );

            return;
        }

        if (image.length == 0) {

            failureListener.onFailure(
                    new IllegalArgumentException("Ảnh tải lên không hợp lệ")
            );

            return;
        }

        imageRepository.upload(
                post.getAuthorId(),
                image,

                url -> {

                    post.setImageUrl(url);

                    // Nếu Firestore ghi thất bại, cố gắng xóa
                    // ảnh vừa tải lên để tránh ảnh mồ côi.
                    createPost(
                            post,

                            successListener,

                            errorAfterUpload -> {

                                imageRepository.deleteByUrl(url);

                                failureListener.onFailure(errorAfterUpload);
                            }
                    );
                },

                failureListener
        );
    }



    public void updatePost(Post post,
                           byte[] image,
                           OnSuccessListener<Void> successListener,
                           OnFailureListener failureListener) {

        if (image == null) {

            updatePost(post, successListener, failureListener);
            return;
        }

        String error = validate(post);

        if (error != null || post.getPostId() == null) {

            failureListener.onFailure(
                    new IllegalArgumentException(
                            error != null
                                    ? error
                                    : "Không xác định được bài viết cần sửa"
                    )
            );

            return;
        }

        if (image.length == 0) {

            failureListener.onFailure(
                    new IllegalArgumentException("Ảnh tải lên không hợp lệ")
            );

            return;
        }

        imageRepository.upload(
                post.getAuthorId(),
                image,

                url -> {

                    post.setImageUrl(url);

                    updatePost(
                            post,

                            successListener,

                            errorAfterUpload -> {

                                // Giữ lại ảnh cũ nếu cập nhật Firestore thất bại
                                imageRepository.deleteByUrl(url);

                                failureListener.onFailure(errorAfterUpload);
                            }
                    );
                },

                failureListener
        );
    }



    // Xóa ảnh trên Storage (không báo lỗi)
    public void deleteImage(String url) {
        imageRepository.deleteByUrl(url);
    }

    // Không tin authorId từ đối tượng do UI truyền vào; luôn tải bài viết thật
    // từ Firestore và xác minh tác giả trước khi xóa.
    public void deletePost(Post post,
                           OnSuccessListener<Void> successListener,
                           OnFailureListener failureListener) {
        if (post == null) {
            failureListener.onFailure(new IllegalArgumentException("Không xác định được bài viết cần xóa"));
            return;
        }
        deletePost(post.getPostId(), successListener, failureListener);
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
        String userError = validateSignedInUser(userId);
        if (userError != null) {
            failureListener.onFailure(new IllegalStateException(userError));
            return;
        }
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
        if (postId == null || postId.trim().isEmpty()) {
            failureListener.onFailure(new IllegalArgumentException("Không xác định được bài viết cần xóa"));
            return;
        }
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.isAnonymous()) {
            failureListener.onFailure(new IllegalStateException("Vui lòng đăng nhập để xóa bài viết"));
            return;
        }
        postRepository.findById(postId, post -> {
            if (post == null) {
                failureListener.onFailure(new IllegalStateException("Bài viết không còn tồn tại"));
                return;
            }
            String userError = validateSignedInUser(post.getAuthorId());
            if (userError != null) {
                failureListener.onFailure(new IllegalStateException("Bạn không có quyền xóa bài viết này"));
                return;
            }
            postRepository.delete(postId, unused -> {
                imageRepository.deleteByUrl(post.getImageUrl());
                successListener.onSuccess(null);
            }, failureListener);
        }, failureListener);
    }

    public void setLike(String postId, String userId, boolean like,
                        OnSuccessListener<Void> successListener,
                        OnFailureListener failureListener) {
        String userError = validateSignedInUser(userId);
        if (userError != null) {
            failureListener.onFailure(new IllegalStateException(userError));
            return;
        }
        if (postId == null || postId.trim().isEmpty()) {
            failureListener.onFailure(new IllegalArgumentException("Không xác định được bài viết"));
            return;
        }
        postRepository.setLike(postId, userId, like, successListener, failureListener);
    }

    public void addComment(Comment comment,
                           OnSuccessListener<Void> successListener,
                           OnFailureListener failureListener) {

        if (comment == null || comment.getPostId() == null || comment.getAuthorId() == null) {
            failureListener.onFailure(new IllegalArgumentException("Vui lòng đăng nhập để bình luận"));
            return;
        }
        String userError = validateSignedInUser(comment.getAuthorId());
        if (userError != null) {
            failureListener.onFailure(new IllegalStateException(userError));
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
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.isAnonymous()) {
            failureListener.onFailure(new IllegalStateException("Vui lòng đăng nhập để xóa bình luận"));
            return;
        }
        if (postId == null || postId.trim().isEmpty()
                || commentId == null || commentId.trim().isEmpty()) {
            failureListener.onFailure(new IllegalArgumentException("Không xác định được bình luận"));
            return;
        }
        postRepository.deleteComment(postId, commentId, user.getUid(), successListener, failureListener);
    }

    // Cây trong Bách khoa dùng để gắn hashtag
    public void getPlantSuggestions(OnSuccessListener<List<PlantSuggestion>> successListener,
                                    OnFailureListener failureListener) {
        plantSuggestionRepository.getSuggestions(successListener, failureListener);
    }
}

