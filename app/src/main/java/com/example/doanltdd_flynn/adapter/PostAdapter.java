package com.example.doanltdd_flynn.adapter;

import android.content.res.ColorStateList;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.doanltdd_flynn.R;
import com.example.doanltdd_flynn.modell.Post;
import com.example.doanltdd_flynn.modell.PostCategory;
import com.example.doanltdd_flynn.utils.TimeUtil;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class PostAdapter extends RecyclerView.Adapter<PostAdapter.ViewHolder> {

    public interface Listener {
        void onPostClick(Post post);
        void onLikeClick(Post post);
        void onCommentClick(Post post);
        void onHashtagClick(String hashtag);
        void onEdit(Post post);
        void onDelete(Post post);
    }

    private final List<Post> posts = new ArrayList<>();
    private final Listener listener;
    private final boolean expanded;     // true: màn chi tiết, hiện đủ nội dung
    private String currentUserId;

    public PostAdapter(String currentUserId, boolean expanded, Listener listener) {
        this.currentUserId = currentUserId;
        this.expanded = expanded;
        this.listener = listener;
    }

    public void setCurrentUserId(String currentUserId) {
        this.currentUserId = currentUserId;
    }

    public void submitList(List<Post> list) {
        posts.clear();
        if (list != null) posts.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_post, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Post post = posts.get(position);
        android.content.Context ctx = h.itemView.getContext();

        // Tác giả
        String author = post.getAuthorName() == null || post.getAuthorName().trim().isEmpty()
                ? "Người dùng Flynn" : post.getAuthorName().trim();
        h.tvAvatar.setText(author.substring(0, 1).toUpperCase());
        h.tvAuthor.setText(author);
        h.tvTime.setText(TimeUtil.timeAgo(post.getCreatedAt()));

        // Chuyên mục: Hỏi đáp = cam, Mẹo hay = xám, Chia sẻ = xanh
        PostCategory category = post.getCategory() == null ? PostCategory.SHARE : post.getCategory();
        int bg;
        int fg;
        switch (category) {
            case QUESTION:
                bg = R.color.flynn_orange_light;
                fg = R.color.flynn_orange;
                break;
            case TIP:
                bg = R.color.flynn_grey_light;
                fg = R.color.flynn_grey;
                break;
            default:
                bg = R.color.flynn_green_light;
                fg = R.color.flynn_green_dark;
                break;
        }
        h.tvCategory.setText(category.getLabel());
        h.tvCategory.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, bg)));
        h.tvCategory.setTextColor(ContextCompat.getColor(ctx, fg));

        // Nội dung
        h.tvContent.setText(post.getContent());
        h.tvContent.setMaxLines(expanded ? Integer.MAX_VALUE : 5);

        // Hashtag (bấm để lọc bài viết theo cây)
        bindHashtags(h, post, ctx);

        // Ảnh
        String img = post.getImageUrl();
        if (img == null || img.trim().isEmpty()) {
            h.cardImage.setVisibility(View.GONE);
        } else {
            h.cardImage.setVisibility(View.VISIBLE);
            Glide.with(h.itemView).load(img).centerCrop().into(h.imgPost);
        }

        // Thích
        boolean liked = post.isLikedBy(currentUserId);
        h.imgLike.setImageResource(liked ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
        ImageViewCompat.setImageTintList(h.imgLike, ColorStateList.valueOf(
                ContextCompat.getColor(ctx, liked ? R.color.flynn_orange : R.color.flynn_text_secondary)));
        h.tvLikeCount.setText(String.valueOf(post.getLikeCount()));
        h.tvCommentCount.setText(String.valueOf(post.getCommentCount()));

        // Menu sửa / xóa chỉ dành cho chủ bài viết
        boolean isOwner = currentUserId != null && currentUserId.equals(post.getAuthorId());
        h.btnMore.setVisibility(isOwner ? View.VISIBLE : View.GONE);
        h.btnMore.setOnClickListener(anchor -> {
            PopupMenu menu = new PopupMenu(anchor.getContext(), anchor);
            menu.getMenuInflater().inflate(R.menu.menu_post_item, menu.getMenu());
            menu.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.action_edit) {
                    listener.onEdit(post);
                    return true;
                } else if (item.getItemId() == R.id.action_delete) {
                    listener.onDelete(post);
                    return true;
                }
                return false;
            });
            menu.show();
        });

        h.itemView.setOnClickListener(v -> listener.onPostClick(post));
        h.btnLike.setOnClickListener(v -> listener.onLikeClick(post));
        h.btnComment.setOnClickListener(v -> listener.onCommentClick(post));
    }

    private void bindHashtags(ViewHolder h, Post post, android.content.Context ctx) {
        List<String> tags = post.getHashtags();
        if (tags == null || tags.isEmpty()) {
            h.tvHashtags.setVisibility(View.GONE);
            return;
        }
        final int color = ContextCompat.getColor(ctx, R.color.flynn_green);
        SpannableStringBuilder sb = new SpannableStringBuilder();
        for (String tag : tags) {
            final String t = tag;
            int start = sb.length();
            sb.append("#").append(t);
            sb.setSpan(new ClickableSpan() {
                @Override
                public void onClick(@NonNull View widget) {
                    listener.onHashtagClick(t);
                }

                @Override
                public void updateDrawState(@NonNull TextPaint ds) {
                    ds.setColor(color);
                    ds.setUnderlineText(false);
                    ds.setFakeBoldText(true);
                }
            }, start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.append("   ");
        }
        h.tvHashtags.setVisibility(View.VISIBLE);
        h.tvHashtags.setText(sb);
        h.tvHashtags.setMovementMethod(LinkMovementMethod.getInstance());
    }

    @Override
    public int getItemCount() {
        return posts.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvAvatar, tvAuthor, tvTime, tvCategory, tvContent, tvHashtags;
        final TextView tvLikeCount, tvCommentCount;
        final ImageView imgPost, imgLike;
        final MaterialCardView cardImage;
        final ImageButton btnMore;
        final View btnLike, btnComment;

        ViewHolder(@NonNull View v) {
            super(v);
            tvAvatar = v.findViewById(R.id.tvAvatar);
            tvAuthor = v.findViewById(R.id.tvAuthor);
            tvTime = v.findViewById(R.id.tvTime);
            tvCategory = v.findViewById(R.id.tvCategory);
            tvContent = v.findViewById(R.id.tvContent);
            tvHashtags = v.findViewById(R.id.tvHashtags);
            tvLikeCount = v.findViewById(R.id.tvLikeCount);
            tvCommentCount = v.findViewById(R.id.tvCommentCount);
            imgPost = v.findViewById(R.id.imgPost);
            imgLike = v.findViewById(R.id.imgLike);
            cardImage = v.findViewById(R.id.cardImage);
            btnMore = v.findViewById(R.id.btnMore);
            btnLike = v.findViewById(R.id.btnLike);
            btnComment = v.findViewById(R.id.btnComment);
        }
    }
}
