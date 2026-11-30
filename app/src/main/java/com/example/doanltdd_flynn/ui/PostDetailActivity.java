package com.example.doanltdd_flynn.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.doanltdd_flynn.R;
import com.example.doanltdd_flynn.adapter.CommentAdapter;
import com.example.doanltdd_flynn.adapter.PostAdapter;
import com.example.doanltdd_flynn.controller.PostController;
import com.example.doanltdd_flynn.modell.Comment;
import com.example.doanltdd_flynn.modell.Post;
import com.example.doanltdd_flynn.utils.UserUtil;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.Collections;
import java.util.List;

public class PostDetailActivity extends AppCompatActivity {

    public static final String EXTRA_POST_ID = "post_id";

    private PostController postController;
    private FirebaseUser user;
    private String userId;       // null nếu là khách
    private String postId;

    private PostAdapter postAdapter;
    private CommentAdapter commentAdapter;
    private ConcatAdapter concatAdapter;

    private RecyclerView rvDetail;
    private EditText etComment;
    private MaterialButton btnSend;
    private Post currentPost;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_post_detail);

        // Chừa chỗ cho thanh hệ thống và bàn phím để ô bình luận không bị che
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        postId = getIntent().getStringExtra(EXTRA_POST_ID);
        if (postId == null) {
            finish();
            return;
        }
        user = FirebaseAuth.getInstance().getCurrentUser();
        userId = user == null ? null : user.getUid();
        postController = new PostController();

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        rvDetail = findViewById(R.id.rvDetail);
        etComment = findViewById(R.id.etComment);
        btnSend = findViewById(R.id.btnSend);

        postAdapter = new PostAdapter(userId, true, new PostAdapter.Listener() {
            @Override
            public void onPostClick(Post post) {
            }

            @Override
            public void onLikeClick(Post post) {
                toggleLike(post);
            }

            @Override
            public void onCommentClick(Post post) {
                etComment.requestFocus();
            }

            @Override
            public void onHashtagClick(String hashtag) {
                Toast.makeText(PostDetailActivity.this,
                        "Quay lại Cộng đồng và bấm #" + hashtag + " để lọc bài viết",
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onEdit(Post post) {
                Intent i = new Intent(PostDetailActivity.this, AddPostActivity.class);
                i.putExtra(AddPostActivity.EXTRA_POST_ID, post.getPostId());
                startActivity(i);
            }

            @Override
            public void onDelete(Post post) {
                confirmDeletePost();
            }
        });

        commentAdapter = new CommentAdapter(userId, this::confirmDeleteComment);

        concatAdapter = new ConcatAdapter(postAdapter, commentAdapter);
        rvDetail.setLayoutManager(new LinearLayoutManager(this));
        rvDetail.setAdapter(concatAdapter);

        btnSend.setOnClickListener(v -> sendComment());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (postController == null) return;
        loadPost();
        loadComments();
    }

    private void loadPost() {
        postController.getPost(postId, post -> {
            if (post == null) {          // bài đã bị xóa
                finish();
                return;
            }
            currentPost = post;
            postAdapter.submitList(Collections.singletonList(post));
        }, e -> Toast.makeText(this, "Không tải được bài viết: " + e.getMessage(),
                Toast.LENGTH_LONG).show());
    }

    private void loadComments() {
        postController.getComments(postId, this::renderComments,
                e -> Toast.makeText(this, "Không tải được bình luận: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
    }

    private void renderComments(List<Comment> comments) {
        commentAdapter.submitList(comments);
    }

    private void toggleLike(Post post) {
        if (userId == null) {
            Toast.makeText(this, "Đăng nhập để thích bài viết", Toast.LENGTH_SHORT).show();
            return;
        }
        boolean like = !post.isLikedBy(userId);
        post.applyLike(userId, like);
        postAdapter.submitList(Collections.singletonList(post));

        postController.setLike(postId, userId, like, unused -> { }, e -> {
            post.applyLike(userId, !like);
            postAdapter.submitList(Collections.singletonList(post));
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        });
    }

    private void sendComment() {
        if (userId == null) {
            Toast.makeText(this, "Đăng nhập để bình luận", Toast.LENGTH_SHORT).show();
            return;
        }
        Comment c = new Comment();
        c.setPostId(postId);
        c.setAuthorId(userId);
        c.setAuthorName(UserUtil.displayName(user));
        c.setContent(etComment.getText().toString());

        btnSend.setEnabled(false);
        postController.addComment(c, unused -> {
            btnSend.setEnabled(true);
            etComment.setText("");
            loadPost();
            loadComments();
            rvDetail.postDelayed(() ->
                    rvDetail.scrollToPosition(concatAdapter.getItemCount() - 1), 400);
        }, e -> {
            btnSend.setEnabled(true);
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        });
    }

    private void confirmDeleteComment(Comment comment) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Xóa bình luận?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (d, w) ->
                        postController.deleteComment(postId, comment.getCommentId(), unused -> {
                            loadPost();
                            loadComments();
                        }, e -> Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show()))
                .show();
    }

    private void confirmDeletePost() {
        if (currentPost == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Xóa bài viết?")
                .setMessage("Bài viết và toàn bộ bình luận sẽ bị xóa, không thể khôi phục.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (d, w) ->
                        postController.deletePost(currentPost, unused -> {
                            Toast.makeText(this, "Đã xóa bài viết", Toast.LENGTH_SHORT).show();
                            finish();
                        }, e -> Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show()))
                .show();
    }
}
