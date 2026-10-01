package dev.redstones.mediaplayerinfo.impl.win;

import dev.redstones.mediaplayerinfo.IMediaSession;
import dev.redstones.mediaplayerinfo.MediaPlayerInfo;
import java.util.List;

public class SafeWindowsMediaPlayerInfo
implements MediaPlayerInfo {

    private volatile WindowsMediaPlayerInfo delegate;

    @Override
    public List<IMediaSession> getMediaSessions() {
        WindowsMediaPlayerInfo d = this.delegate;
        if (d == null) {
            if (!WindowsNativeLoader.tryLoad()) {
                return List.of();
            }
            d = new WindowsMediaPlayerInfo();
            this.delegate = d;
        }
        return d.getMediaSessions();
    }
}
