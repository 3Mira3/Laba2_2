package ua.cn.stu.randomgallery.app.screens.gallery;

import androidx.recyclerview.widget.DiffUtil;
import ua.cn.stu.randomgallery.client.LocalPhoto;
import java.util.List;

public class EqualsDiffCallback extends DiffUtil.Callback {
    private final List<LocalPhoto> oldList;
    private final List<LocalPhoto> newList;

    public EqualsDiffCallback(List<LocalPhoto> oldList, List<LocalPhoto> newList) {
        this.oldList = oldList;
        this.newList = newList;
    }

    @Override
    public int getOldListSize() {
        return oldList.size();
    }

    @Override
    public int getNewListSize() {
        return newList.size();
    }

    @Override
    public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
        return oldList.get(oldItemPosition).getLocalId()
                .equals(newList.get(newItemPosition).getLocalId());
    }

    @Override
    public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
        return oldList.get(oldItemPosition).equals(newList.get(newItemPosition));
    }
}

