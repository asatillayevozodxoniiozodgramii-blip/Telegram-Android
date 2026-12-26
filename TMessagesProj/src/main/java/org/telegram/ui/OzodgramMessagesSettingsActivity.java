package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.OzodgramFeatureController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BackDrawable;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeDescription;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;

public class OzodgramMessagesSettingsActivity extends BaseFragment {
    private ListAdapter adapter;
    private RecyclerListView listView;
    private int rowCount;
    private int editHistoryHeaderRow;
    private int editHistoryRow;
    private int editHistorySectionRow;
    private int deletedHistoryRow;
    private int deletedHistorySectionRow;

    @Override
    public View createView(Context context) {
        fragmentView = new RecyclerListView(context);
        listView = (RecyclerListView) fragmentView;
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setVerticalScrollBarEnabled(false);
        listView.setAdapter(adapter = new ListAdapter(context));
        listView.setSections();

        fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        actionBar.setBackButtonDrawable(new BackDrawable(false));
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getString(R.string.OzodgramMessagesSettings));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        updateRows();

        listView.setOnItemClickListener((view, position, x, y) -> {
            if (position == editHistoryRow) {
                OzodgramFeatureController.setEditedMessageHistoryEnabled(
                    !OzodgramFeatureController.isEditedMessageHistoryEnabled());
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(OzodgramFeatureController.isEditedMessageHistoryEnabled());
                }
            } else if (position == deletedHistoryRow) {
                OzodgramFeatureController.setDeletedMessageHistoryEnabled(
                    !OzodgramFeatureController.isDeletedMessageHistoryEnabled());
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(OzodgramFeatureController.isDeletedMessageHistoryEnabled());
                }
            }
        });
        return fragmentView;
    }

    private void updateRows() {
        rowCount = 0;
        editHistoryHeaderRow = rowCount++;
        editHistoryRow = rowCount++;
        editHistorySectionRow = rowCount++;
        deletedHistoryRow = rowCount++;
        deletedHistorySectionRow = rowCount++;
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        private final Context context;

        ListAdapter(Context context) {
            this.context = context;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int position = holder.getAdapterPosition();
            return position == editHistoryRow || position == deletedHistoryRow;
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view;
            if (viewType == 0) {
                view = new HeaderCell(context);
            } else if (viewType == 1) {
                view = new TextCheckCell(context);
            } else {
                view = new ShadowSectionCell(context);
            }
            view.setLayoutParams(new RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT));
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            if (holder.getItemViewType() == 0) {
                ((HeaderCell) holder.itemView).setText(getString(R.string.OzodgramMessagesSettings));
            } else if (holder.getItemViewType() == 1) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (position == editHistoryRow) {
                    cell.setTextAndCheck(getString(R.string.OzodgramEditedHistory),
                        OzodgramFeatureController.isEditedMessageHistoryEnabled(), false);
                } else if (position == deletedHistoryRow) {
                    cell.setTextAndCheck(getString(R.string.OzodgramDeletedHistory),
                        OzodgramFeatureController.isDeletedMessageHistoryEnabled(), false);
                }
            }
        }

        @Override
        public int getItemCount() {
            return rowCount;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == editHistoryHeaderRow) {
                return 0;
            }
            if (position == editHistorySectionRow || position == deletedHistorySectionRow) {
                return 2;
            }
            return 1;
        }
    }

    @Override
    public ArrayList<ThemeDescription> getThemeDescriptions() {
        ArrayList<ThemeDescription> descriptions = new ArrayList<>();
        descriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_CELLBACKGROUNDCOLOR,
            new Class[]{HeaderCell.class, TextCheckCell.class}, null, null, null,
            Theme.key_windowBackgroundWhite));
        descriptions.add(new ThemeDescription(listView, 0,
            new Class[]{TextCheckCell.class}, new String[]{"checkBox"}, null, null, null,
            Theme.key_switchTrackChecked));
        descriptions.add(new ThemeDescription(listView, 0,
            new Class[]{TextCheckCell.class}, new String[]{"checkBox"}, null, null, null,
            Theme.key_switchTrack));
        return descriptions;
    }
}
