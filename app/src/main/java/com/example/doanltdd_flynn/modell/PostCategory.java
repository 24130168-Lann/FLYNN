package com.example.doanltdd_flynn.modell;

public enum PostCategory {
    QUESTION("Hỏi đáp"),
    SHARE("Chia sẻ"),
    TIP("Mẹo hay");

    private final String label;

    PostCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static String[] labels() {
        PostCategory[] values = values();
        String[] out = new String[values.length];
        for (int i = 0; i < values.length; i++) out[i] = values[i].label;
        return out;
    }

    public static PostCategory fromLabel(String label) {
        for (PostCategory c : values()) {
            if (c.label.equals(label)) return c;
        }
        return SHARE;
    }
}
