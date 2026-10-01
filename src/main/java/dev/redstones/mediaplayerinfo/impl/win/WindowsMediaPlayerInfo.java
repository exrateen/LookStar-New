package dev.redstones.mediaplayerinfo.impl.win;

import dev.redstones.mediaplayerinfo.IMediaSession;
import dev.redstones.mediaplayerinfo.MediaPlayerInfo;
import java.util.List;

public class WindowsMediaPlayerInfo implements MediaPlayerInfo {
    @Override
    public native List<IMediaSession> getMediaSessions();
}
