package dev.redstones.mediaplayerinfo;

import dev.redstones.mediaplayerinfo.impl.DummyMediaPlayerInfo;
import dev.redstones.mediaplayerinfo.impl.win.SafeWindowsMediaPlayerInfo;
import java.util.List;

public interface MediaPlayerInfo {
    MediaPlayerInfo INSTANCE = SystemMediaPlayerInfo.getInstance();

    List<IMediaSession> getMediaSessions();

    class SystemMediaPlayerInfo {
        private static final MediaPlayerInfo instance = System.getProperty("os.name").toLowerCase().startsWith("windows") ? new SafeWindowsMediaPlayerInfo() : new DummyMediaPlayerInfo();

        public static MediaPlayerInfo getInstance() {
            return instance;
        }
    }
}

