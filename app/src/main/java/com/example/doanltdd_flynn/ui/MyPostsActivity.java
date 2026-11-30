package com.example.doanltdd_flynn.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class MyPostsActivity extends AppCompatActivity {
    public static class Post {
        public final int id; public final String title, body;
        public Post(int id, String title, String body) { this.id = id; this.title = title; this.body = body; }
    }

    /** Dữ liệu mẫu; thay bằng bài viết thật của tài khoản từ backend. */
    public static List<Post> load(Context c) {
        List<Post> out = new ArrayList<>();
        try {
            String raw = AppPrefs.get(c).getString(AppPrefs.POSTS, null);
            if (raw == null) {
                out.add(new Post(1, "Cà chua bi lên quả đầu tiên", "Sau 62 ngày gieo, cây ra chùm quả đầu."));
                out.add(new Post(2, "Mẹo tưới rau muống ngày nắng", "Tưới sáng sớm và chiều mát, tránh tưới giữa trưa."));
                out.add(new Post(3, "Hỏi về lá húng quế bị vàng", "Lá dưới gốc vàng dần, mình nên giảm nước hay thêm phân?"));
                save(c, out);
                return out;
            }
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                out.add(new Post(o.getInt("id"), o.getString("t"), o.getString("b")));
            }
        } catch (Exception ignored) {}
        return out;
    }

    private static void save(Context c, List<Post> list) {
        try {
            JSONArray a = new JSONArray();
            for (Post p : list) a.put(new JSONObject().put("id", p.id).put("t", p.title).put("b", p.body));
            AppPrefs.get(c).edit().putString(AppPrefs.POSTS, a.toString()).apply();
        } catch (Exception ignored) {}
    }

    private List<Post> posts;
    private Adapter adapter;
    private TextView tvEmpty;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_my_posts);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        tvEmpty = findViewById(R.id.tvEmpty);
        posts = load(this);
        RecyclerView rv = findViewById(R.id.rvPosts);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new Adapter();
        rv.setAdapter(adapter);
        toggleEmpty();
    }

    private void toggleEmpty() { tvEmpty.setVisibility(posts.isEmpty() ? View.VISIBLE : View.GONE); }

    /** Chỉ tác giả được xóa bài (quy tắc A07); danh sách này chỉ chứa bài của chính mình. */
    private void confirmDelete(int pos) {
        Post p = posts.get(pos);
        new MaterialAlertDialogBuilder(this)
                .setTitle("Xóa bài viết này?").setMessage(p.title)
                .setNegativeButton("Giữ lại", null)
                .setPositiveButton("Xóa bài", (d, w) -> {
                    posts.remove(pos);
                    save(this, posts);
                    adapter.notifyItemRemoved(pos);
                    adapter.notifyItemRangeChanged(pos, posts.size());
                    toggleEmpty();
                    Toast.makeText(this, "Đã xóa bài viết", Toast.LENGTH_SHORT).show();
                }).show();
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        class VH extends RecyclerView.ViewHolder {
            TextView title, body, delete;
            VH(View v) { super(v); title = v.findViewById(R.id.tvTitle); body = v.findViewById(R.id.tvBody); delete = v.findViewById(R.id.btnDelete); }
        }
        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_post, p, false));
        }
        @Override public void onBindViewHolder(@NonNull VH h, int i) {
            Post p = posts.get(i);
            h.title.setText(p.title);
            h.body.setText(p.body);
            h.delete.setOnClickListener(v -> confirmDelete(h.getBindingAdapterPosition()));
        }
        @Override public int getItemCount() { return posts.size(); }
    }
}
