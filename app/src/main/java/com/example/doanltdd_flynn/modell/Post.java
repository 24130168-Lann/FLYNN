package com.example.doanltdd_flynn.modell;

import com.example.doanltdd_flynn.modell.PostCategory;
import com.google.firebase.firestore.Exclude;

import java.util.ArrayList;
import java.util.List;

public class Post {

    private String postId;
    private String authorId;
    private String authorName;
    private String content;
    private String imageUrl;
    private PostCategory category;

    // Hashtag = tên cây trong Bách khoa (plantIds song song, có thể null nếu chọn từ danh sách mặc định)
    private List<String> hashtags = new ArrayList<>();
    private List<String> plantIds = new ArrayList<>();

    // Danh sách người đã thích (số lượt thích = kích thước danh sách)
    private List<String> likedBy = new ArrayList<>();

    private long createdAt;      // mili giây
    private int commentCount;

    // Constructor rỗng cho Firebase Firestore
    public Post() {
    }

    public String getPostId() { return postId; }
    public void setPostId(String postId) { this.postId = postId; }

    public String getAuthorId() { return authorId; }
    public void setAuthorId(String authorId) { this.authorId = authorId; }

    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public PostCategory getCategory() { return category; }
    public void setCategory(PostCategory category) { this.category = category; }

    public List<String> getHashtags() { return hashtags; }
    public void setHashtags(List<String> hashtags) {
        this.hashtags = hashtags == null ? new ArrayList<>() : hashtags;
    }

    public List<String> getPlantIds() { return plantIds; }
    public void setPlantIds(List<String> plantIds) {
        this.plantIds = plantIds == null ? new ArrayList<>() : plantIds;
    }

    public List<String> getLikedBy() { return likedBy; }
    public void setLikedBy(List<String> likedBy) {
        this.likedBy = likedBy == null ? new ArrayList<>() : likedBy;
    }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public int getCommentCount() { return commentCount; }
    public void setCommentCount(int commentCount) { this.commentCount = commentCount; }

    @Exclude
    public int getLikeCount() {
        return likedBy.size();
    }

    @Exclude
    public boolean isLikedBy(String userId) {
        return userId != null && likedBy.contains(userId);
    }

    // Cập nhật lượt thích trên bản sao cục bộ (để giao diện đổi ngay)
    @Exclude
    public void applyLike(String userId, boolean like) {
        if (userId == null) return;
        if (like && !likedBy.contains(userId)) likedBy.add(userId);
        if (!like) likedBy.remove(userId);
    }
}
