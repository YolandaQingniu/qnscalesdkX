package com.qingniu.qnble.demo.util;

import android.app.Activity;
import android.view.View;
import android.widget.Button;

public final class ExpandableSectionHelper {
    private ExpandableSectionHelper() {
    }

    public static void bind(Activity activity, int toggleId, int contentId,
                            int collapsedLabel, int expandedLabel) {
        Button toggle = activity.findViewById(toggleId);
        View content = activity.findViewById(contentId);
        content.setVisibility(View.GONE);
        toggle.setText(collapsedLabel);
        toggle.setOnClickListener(v -> {
            boolean expanded = content.getVisibility() != View.VISIBLE;
            content.setVisibility(expanded ? View.VISIBLE : View.GONE);
            toggle.setText(expanded ? expandedLabel : collapsedLabel);
        });
    }
}
