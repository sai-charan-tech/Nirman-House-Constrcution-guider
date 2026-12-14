package com.nirman.app.utils;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.nirman.app.R;
import com.nirman.app.models.KeyValueItem;

import java.util.List;

/** Small shared helper so key-value list screens don't each re-implement row inflation. */
public class ViewUtils {

    public static void populateKeyValueRows(LayoutInflater inflater, LinearLayout container, List<KeyValueItem> items, boolean withDivider) {
        container.removeAllViews();
        for (int i = 0; i < items.size(); i++) {
            KeyValueItem item = items.get(i);
            View row = inflater.inflate(R.layout.row_key_value, container, false);
            ((TextView) row.findViewById(R.id.text_key)).setText(item.key);
            ((TextView) row.findViewById(R.id.text_value)).setText(item.value);
            ImageView icon = row.findViewById(R.id.rowIcon);
            if (item.iconRes != 0) {
                icon.setImageResource(item.iconRes);
                icon.setVisibility(View.VISIBLE);
            }
            container.addView(row);
            if (withDivider && i < items.size() - 1) {
                View divider = new View(container.getContext());
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1);
                params.setMargins(48, 0, 16, 0);
                divider.setLayoutParams(params);
                divider.setBackgroundResource(R.color.divider);
                container.addView(divider);
            }
        }
    }
}