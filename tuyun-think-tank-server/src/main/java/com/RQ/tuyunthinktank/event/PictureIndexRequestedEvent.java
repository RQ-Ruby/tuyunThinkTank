package com.RQ.tuyunthinktank.event;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * 图片发布状态变化后，请求刷新外部索引。
 */
public class PictureIndexRequestedEvent {

    private final Long pictureId;
    private final Integer revision;
    private final List<String> targets;

    public PictureIndexRequestedEvent(Long pictureId, Integer revision, Collection<String> targets) {
        this.pictureId = pictureId;
        this.revision = revision;
        this.targets = targets == null ? Collections.emptyList() : new ArrayList<>(targets);
    }

    public Long getPictureId() {
        return pictureId;
    }

    public Integer getRevision() {
        return revision;
    }

    public List<String> getTargets() {
        return Collections.unmodifiableList(targets);
    }
}
