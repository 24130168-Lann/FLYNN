
package com.example.doanltdd_flynn.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.doanltdd_flynn.R;
import com.example.doanltdd_flynn.adapter.PostAdapter;
import com.example.doanltdd_flynn.controller.PostController;
import com.example.doanltdd_flynn.modell.Post;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.List;

public class MyPostsActivity extends AppCompatActivity {

    private PostController postController;
    private PostAdapter adapter;

    private RecyclerView rvPosts;
    private TextView tvEmpty;

    private String currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_my_posts);

        // Khởi tạo giao diện
        rvPosts = findViewById(R.id.rvPosts);
        tvEmpty = findViewById(R.id.tvEmpty);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        rvPosts.setLayoutManager(new LinearLayoutManager(this));

        // Khởi tạo Controller
        postController = new PostController();

        // Kiểm tra tài khoản hiện tại
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null || user.isAnonymous()) {

            tvEmpty.setText("Vui lòng đăng nhập để xem bài viết của bạn.");
            tvEmpty.setVisibility(View.VISIBLE);
            rvPosts.setVisibility(View.GONE);

            return;
        }

        currentUserId = user.getUid();

        // Khởi tạo Adapter sử dụng chung với Cộng đồng
        adapter = new PostAdapter(
                currentUserId,
                false,
                new PostAdapter.Listener() {

                    @Override
                    public void onPostClick(Post post) {
                        openPostDetail(post);
                    }

                    @Override
                    public void onLikeClick(Post post) {
                        toggleLike(post);
                    }

                    @Override
                    public void onCommentClick(Post post) {
                        openPostDetail(post);
                    }

                    @Override
                    public void onHashtagClick(String hashtag) {
                        Toast.makeText(
                                MyPostsActivity.this,
                                "Cây được gắn thẻ: #" + hashtag,
                                Toast.LENGTH_SHORT
                        ).show();
                    }

                    @Override
                    public void onEdit(Post post) {
                        editPost(post);
                    }

                    @Override
                    public void onDelete(Post post) {
                        confirmDelete(post);
                    }
                }
        );

        rvPosts.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Tải lại danh sách khi quay về từ màn hình sửa bài
        if (postController != null
                && currentUserId != null
                && adapter != null) {

            loadMyPosts();
        }
    }

    private void loadMyPosts() {

        postController.getMyPosts(
                currentUserId,

                posts -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    adapter.submitList(posts);

                    boolean empty = posts == null || posts.isEmpty();

                    tvEmpty.setVisibility(
                            empty ? View.VISIBLE : View.GONE
                    );

                    rvPosts.setVisibility(
                            empty ? View.GONE : View.VISIBLE
                    );

                    if (empty) {
                        tvEmpty.setText(
                                "Bạn chưa đăng bài nào. "
                                        + "Hãy chia sẻ cây của bạn ở tab Cộng đồng nhé."
                        );
                    }
                },

                error -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    rvPosts.setVisibility(View.GONE);
                    tvEmpty.setVisibility(View.VISIBLE);

                    tvEmpty.setText(
                            "Không thể tải bài viết. Vui lòng thử lại."
                    );

                    Toast.makeText(
                            this,
                            "Lỗi tải bài viết: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                }
        );
    }

    // =========================
    // MỞ CHI TIẾT BÀI VIẾT
    // =========================

    private void openPostDetail(Post post) {

        if (post == null || post.getPostId() == null) {
            return;
        }

        Intent intent = new Intent(
                this,
                PostDetailActivity.class
        );

        intent.putExtra(
                PostDetailActivity.EXTRA_POST_ID,
                post.getPostId()
        );

        startActivity(intent);
    }

    // =========================
    // SỬA BÀI VIẾT
    // =========================

    private void editPost(Post post) {

        if (post == null || post.getPostId() == null) {
            return;
        }

        Intent intent = new Intent(
                this,
                AddPostActivity.class
        );

        intent.putExtra(
                AddPostActivity.EXTRA_POST_ID,
                post.getPostId()
        );

        startActivity(intent);
    }

    private void toggleLike(Post post) {

        if (post == null || post.getPostId() == null) {
            return;
        }

        boolean like = !post.isLikedBy(currentUserId);

        // Cập nhật giao diện trước
        post.applyLike(currentUserId, like);

        adapter.notifyDataSetChanged();

        // Lưu trạng thái lên Firestore
        postController.setLike(
                post.getPostId(),
                currentUserId,
                like,

                unused -> {
                    // Firestore xác nhận thành công
                },

                error -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    // Khôi phục trạng thái nếu lưu thất bại
                    post.applyLike(currentUserId, !like);

                    adapter.notifyDataSetChanged();

                    Toast.makeText(
                            this,
                            "Không thể cập nhật lượt thích: "
                                    + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                }
        );
    }



    private void confirmDelete(Post post) {

        if (post == null || post.getPostId() == null) {
            return;
        }

        new MaterialAlertDialogBuilder(this)

                .setTitle("Xóa bài viết?")

                .setMessage(
                        "Bài viết và toàn bộ bình luận sẽ bị xóa. "
                                + "Bạn không thể khôi phục sau khi xóa."
                )

                .setNegativeButton("Hủy", null)

                .setPositiveButton("Xóa bài viết", (dialog, which) -> {

                    postController.deletePost(
                            post,

                            unused -> {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                Toast.makeText(
                                        this,
                                        "Đã xóa bài viết",
                                        Toast.LENGTH_SHORT
                                ).show();

                                // Tải lại danh sách sau khi xóa
                                loadMyPosts();
                            },

                            error -> {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                Toast.makeText(
                                        this,
                                        "Không thể xóa bài viết: "
                                                + error.getMessage(),
                                        Toast.LENGTH_LONG
                                ).show();
                            }
                    );
                })

                .show();
    }
}
