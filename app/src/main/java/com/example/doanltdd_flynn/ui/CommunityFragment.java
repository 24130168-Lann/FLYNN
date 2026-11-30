package com.example.doanltdd_flynn.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.doanltdd_flynn.R;
import com.example.doanltdd_flynn.adapter.PostAdapter;
import com.example.doanltdd_flynn.controller.PostController;
import com.example.doanltdd_flynn.modell.Post;
import com.example.doanltdd_flynn.modell.PostCategory;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class CommunityFragment extends Fragment {

    private PostController postController;
    private PostAdapter adapter;

    private RecyclerView rvPosts;
    private View emptyView;
    private TextView tvEmpty;
    private ChipGroup chipCategory;
    private Chip chipHashtagFilter;
    private FloatingActionButton fabAdd;

    private PostCategory categoryFilter = null;   // null = tất cả
    private String hashtagFilter = null;          // null = không lọc

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_community, container, false);

        rvPosts = view.findViewById(R.id.rvPosts);
        emptyView = view.findViewById(R.id.emptyView);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        chipCategory = view.findViewById(R.id.chipCategory);
        chipHashtagFilter = view.findViewById(R.id.chipHashtagFilter);
        fabAdd = view.findViewById(R.id.fabAdd);

        postController = new PostController();

        adapter = new PostAdapter(currentUserId(), false, new PostAdapter.Listener() {
            @Override
            public void onPostClick(Post post) {
                openDetail(post);
            }

            @Override
            public void onLikeClick(Post post) {
                toggleLike(post);
            }

            @Override
            public void onCommentClick(Post post) {
                openDetail(post);
            }

            @Override
            public void onHashtagClick(String hashtag) {
                applyHashtagFilter(hashtag);
            }

            @Override
            public void onEdit(Post post) {
                Intent i = new Intent(requireContext(), AddPostActivity.class);
                i.putExtra(AddPostActivity.EXTRA_POST_ID, post.getPostId());
                startActivity(i);
            }

            @Override
            public void onDelete(Post post) {
                confirmDelete(post);
            }
        });
        rvPosts.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvPosts.setAdapter(adapter);

        // Lọc theo chuyên mục
        chipCategory.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            int id = ids.get(0);
            if (id == R.id.chipQuestion) categoryFilter = PostCategory.QUESTION;
            else if (id == R.id.chipShare) categoryFilter = PostCategory.SHARE;
            else if (id == R.id.chipTip) categoryFilter = PostCategory.TIP;
            else categoryFilter = null;
            loadPosts();
        });

        // Bỏ lọc hashtag
        chipHashtagFilter.setOnCloseIconClickListener(v -> applyHashtagFilter(null));

        fabAdd.setOnClickListener(v -> {
            if (!requireLogin("đăng bài")) return;
            startActivity(new Intent(requireContext(), AddPostActivity.class));
        });
        return view;
    }

    // Nạp lại mỗi lần quay về (sau khi đăng / sửa / bình luận)
    @Override
    public void onResume() {
        super.onResume();
        adapter.setCurrentUserId(currentUserId());
        loadPosts();
    }

    private String currentUserId() {

        FirebaseUser user = FirebaseAuth
                .getInstance()
                .getCurrentUser();

        // Chưa đăng nhập hoặc đang sử dụng tài khoản ẩn danh
        // đều được xem là khách.
        if (user == null || user.isAnonymous()) {
            return null;
        }

        return user.getUid();
    }
    // Khách chỉ được xem, không đăng / thích / bình luận
    private boolean requireLogin(String action) {
        if (currentUserId() != null) return true;
        Toast.makeText(requireContext(), "Đăng nhập để " + action, Toast.LENGTH_SHORT).show();
        return false;
    }

    private void applyHashtagFilter(String hashtag) {
        hashtagFilter = hashtag;
        if (hashtag == null) {
            chipHashtagFilter.setVisibility(View.GONE);
        } else {
            chipHashtagFilter.setText("#" + hashtag);
            chipHashtagFilter.setVisibility(View.VISIBLE);
        }
        loadPosts();
    }

    private void loadPosts() {
        postController.getPosts(hashtagFilter, categoryFilter, posts -> {
            if (!isAdded()) return;
            adapter.submitList(posts);

            boolean empty = posts.isEmpty();
            emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
            rvPosts.setVisibility(empty ? View.GONE : View.VISIBLE);
            tvEmpty.setText(hashtagFilter != null
                    ? "Chưa có bài viết nào về #" + hashtagFilter + "."
                    : "Chưa có bài viết nào.\nHãy là người đầu tiên chia sẻ nhé!");
        }, e -> {
            if (!isAdded()) return;
            Toast.makeText(requireContext(), "Không tải được bài viết: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        });
    }

    private void openDetail(Post post) {
        Intent i = new Intent(requireContext(), PostDetailActivity.class);
        i.putExtra(PostDetailActivity.EXTRA_POST_ID, post.getPostId());
        startActivity(i);
    }

    private void toggleLike(Post post) {
        if (!requireLogin("thích bài viết")) return;
        String uid = currentUserId();
        boolean like = !post.isLikedBy(uid);

        // Đổi giao diện ngay, lỗi thì hoàn lại
        post.applyLike(uid, like);
        adapter.notifyDataSetChanged();

        postController.setLike(post.getPostId(), uid, like, unused -> { }, e -> {
            post.applyLike(uid, !like);
            adapter.notifyDataSetChanged();
            if (isAdded()) {
                Toast.makeText(requireContext(), e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void confirmDelete(Post post) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Xóa bài viết?")
                .setMessage("Bài viết và toàn bộ bình luận sẽ bị xóa, không thể khôi phục.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (d, w) ->
                        postController.deletePost(post, unused -> {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), "Đã xóa bài viết", Toast.LENGTH_SHORT).show();
                            loadPosts();
                        }, e -> {
                            if (isAdded()) {
                                Toast.makeText(requireContext(), e.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        }))
                .show();
    }
}
