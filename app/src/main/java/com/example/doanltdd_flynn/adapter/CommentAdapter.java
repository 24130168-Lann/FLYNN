package com.example.doanltdd_flynn.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.doanltdd_flynn.R;
import com.example.doanltdd_flynn.modell.Comment;
import com.example.doanltdd_flynn.utils.TimeUtil;

import java.util.ArrayList;
import java.util.List;

public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.ViewHolder> {

    public interface Listener {
        void onDelete(Comment comment);
    }

    private final List<Comment> comments = new ArrayList<>();
    private final Listener listener;
    private String currentUserId;

    public CommentAdapter(String currentUserId, Listener listener) {
        this.currentUserId = currentUserId;
        this.listener = listener;
    }

    public void submitList(List<Comment> list) {
        comments.clear();
        if (list != null) comments.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_comment, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Comment c = comments.get(position);

        String author = c.getAuthorName() == null || c.getAuthorName().trim().isEmpty()
                ? "Người dùng Flynn" : c.getAuthorName().trim();
        h.tvAvatar.setText(author.substring(0, 1).toUpperCase());
        h.tvAuthor.setText(author);
        h.tvTime.setText(TimeUtil.timeAgo(c.getCreatedAt()));
        h.tvContent.setText(c.getContent());

        boolean isOwner = currentUserId != null && currentUserId.equals(c.getAuthorId());
        h.tvDelete.setVisibility(isOwner ? View.VISIBLE : View.GONE);
        h.tvDelete.setOnClickListener(v -> listener.onDelete(c));
    }

    @Override
    public int getItemCount() {
        return comments.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvAvatar, tvAuthor, tvTime, tvContent, tvDelete;

        ViewHolder(@NonNull View v) {
            super(v);
            tvAvatar = v.findViewById(R.id.tvAvatar);
            tvAuthor = v.findViewById(R.id.tvAuthor);
            tvTime = v.findViewById(R.id.tvTime);
            tvContent = v.findViewById(R.id.tvContent);
            tvDelete = v.findViewById(R.id.tvDelete);
        }
    }
}
