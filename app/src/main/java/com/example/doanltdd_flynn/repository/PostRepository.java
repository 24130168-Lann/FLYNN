package com.example.doanltdd_flynn.repository;

import com.example.doanltdd_flynn.modell.Comment;
import com.example.doanltdd_flynn.modell.Post;
import com.example.doanltdd_flynn.modell.PostCategory;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PostRepository {

    private final FirebaseFirestore db;

    public PostRepository() {
        db = FirebaseFirestore.getInstance();
    }

    private CollectionReference posts() {
        return db.collection("bai_viet");
    }

    private CollectionReference comments(String postId) {
        return posts().document(postId).collection("binh_luan");
    }

    private List<Post> toPosts(QuerySnapshot snapshot) {
        List<Post> list = new ArrayList<>();
        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            Post post = doc.toObject(Post.class);
            if (post != null) {
                post.setPostId(doc.getId());
                list.add(post);
            }
        }
        // Mới nhất lên đầu (sắp xếp phía máy để không cần tạo chỉ mục kép trên Firestore)
        Collections.sort(list, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
        return list;
    }

    // ===== Bài viết =====

    public void insert(Post post,
                       OnSuccessListener<Void> successListener,
                       OnFailureListener failureListener) {

        String id = posts().document().getId();
        post.setPostId(id);

        posts().document(id)
                .set(post)
                .addOnSuccessListener(successListener)
                .addOnFailureListener(failureListener);
    }

    public void getAll(OnSuccessListener<List<Post>> successListener,
                       OnFailureListener failureListener) {

        posts().orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .get()
                .addOnSuccessListener(qs -> successListener.onSuccess(toPosts(qs)))
                .addOnFailureListener(failureListener);
    }

    public void getByAuthor(String authorId,
                            OnSuccessListener<List<Post>> successListener,
                            OnFailureListener failureListener) {

        posts().whereEqualTo("authorId", authorId)
                .get()
                .addOnSuccessListener(qs -> successListener.onSuccess(toPosts(qs)))
                .addOnFailureListener(failureListener);
    }

    public void getByHashtag(String hashtag,
                             OnSuccessListener<List<Post>> successListener,
                             OnFailureListener failureListener) {

        posts().whereArrayContains("hashtags", hashtag)
                .get()
                .addOnSuccessListener(qs -> successListener.onSuccess(toPosts(qs)))
                .addOnFailureListener(failureListener);
    }

    public void findById(String postId,
                         OnSuccessListener<Post> successListener,
                         OnFailureListener failureListener) {

        posts().document(postId)
                .get()
                .addOnSuccessListener(doc -> {
                    Post post = doc.exists() ? doc.toObject(Post.class) : null;
                    if (post != null) post.setPostId(doc.getId());
                    successListener.onSuccess(post);
                })
                .addOnFailureListener(failureListener);
    }

    // Chỉ sửa nội dung, chuyên mục, hashtag (giữ nguyên lượt thích, bình luận)
    public void update(Post post,
                       OnSuccessListener<Void> successListener,
                       OnFailureListener failureListener) {

        PostCategory category = post.getCategory() == null ? PostCategory.SHARE : post.getCategory();

        posts().document(post.getPostId())
                .update("content", post.getContent(),
                        "category", category.name(),
                        "hashtags", post.getHashtags(),
                        "plantIds", post.getPlantIds(),
                        "imageUrl", post.getImageUrl())
                .addOnSuccessListener(successListener)
                .addOnFailureListener(failureListener);
    }

    // Xóa bài viết kèm toàn bộ bình luận
    public void delete(String postId,
                       OnSuccessListener<Void> successListener,
                       OnFailureListener failureListener) {

        comments(postId).get()
                .addOnSuccessListener(qs -> {
                    WriteBatch batch = db.batch();
                    for (DocumentSnapshot doc : qs.getDocuments()) {
                        batch.delete(doc.getReference());
                    }
                    batch.delete(posts().document(postId));

                    batch.commit()
                            .addOnSuccessListener(successListener)
                            .addOnFailureListener(failureListener);
                })
                .addOnFailureListener(failureListener);
    }

    // ===== Thích =====

    public void setLike(String postId, String userId, boolean like,
                        OnSuccessListener<Void> successListener,
                        OnFailureListener failureListener) {

        posts().document(postId)
                .update("likedBy", like
                        ? FieldValue.arrayUnion(userId)
                        : FieldValue.arrayRemove(userId))
                .addOnSuccessListener(successListener)
                .addOnFailureListener(failureListener);
    }

    // ===== Bình luận =====

    public void addComment(Comment comment,
                           OnSuccessListener<Void> successListener,
                           OnFailureListener failureListener) {

        String postId = comment.getPostId();
        String id = comments(postId).document().getId();
        comment.setCommentId(id);

        WriteBatch batch = db.batch();
        batch.set(comments(postId).document(id), comment);
        batch.update(posts().document(postId), "commentCount", FieldValue.increment(1));

        batch.commit()
                .addOnSuccessListener(successListener)
                .addOnFailureListener(failureListener);
    }

    public void getComments(String postId,
                            OnSuccessListener<List<Comment>> successListener,
                            OnFailureListener failureListener) {

        comments(postId).get()
                .addOnSuccessListener(qs -> {
                    List<Comment> list = new ArrayList<>();
                    for (DocumentSnapshot doc : qs.getDocuments()) {
                        Comment c = doc.toObject(Comment.class);
                        if (c != null) {
                            c.setCommentId(doc.getId());
                            list.add(c);
                        }
                    }
                    // Cũ nhất lên đầu
                    Collections.sort(list, (a, b) -> Long.compare(a.getCreatedAt(), b.getCreatedAt()));
                    successListener.onSuccess(list);
                })
                .addOnFailureListener(failureListener);
    }

    public void deleteComment(String postId, String commentId,
                              OnSuccessListener<Void> successListener,
                              OnFailureListener failureListener) {

        WriteBatch batch = db.batch();
        batch.delete(comments(postId).document(commentId));
        batch.update(posts().document(postId), "commentCount", FieldValue.increment(-1));

        batch.commit()
                .addOnSuccessListener(successListener)
                .addOnFailureListener(failureListener);
    }
}
