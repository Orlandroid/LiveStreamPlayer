package com.example.livestreamplayer.sdk

data class StreamItem(
    val title: String,
    val url: String,
    val type: StreamType,
    val description: String
)

enum class StreamType {
    HLS_LIVE, HLS_VOD, DASH_LIVE, DASH_VOD
}

object StreamRepository {
    val sampleStreams = listOf(
        StreamItem(
            title = "Apple Basic 60s (HLS Live)",
            url = "https://devstreaming-cdn.apple.com/videos/streaming/examples/bipbop_adv_example_hevc/master.m3u8",
            type = StreamType.HLS_LIVE,
            description = "Apple HLS Advanced Live Stream test card"
        ),
        StreamItem(
            title = "Big Buck Bunny (HLS VOD)",
            url = "https://higherlogicdownload.s3.amazonaws.com/IMDA/UploadedImages/hls/sample.m3u8",
            type = StreamType.HLS_VOD,
            description = "Classic Big Buck Bunny test video in HLS VOD"
        ),
        StreamItem(
            title = "DASH Live / Clear Key Sample",
            url = "https://dash.akamaized.net/akamai/bbb_30fps/bbb_30fps.mpd",
            type = StreamType.DASH_VOD,
            description = "Big Buck Bunny DASH MPD VOD Stream"
        ),
        StreamItem(
            title = "Tears of Steel (DASH)",
            url = "https://dash.akamaized.net/envivio/EnvivioDash3/manifest.mpd",
            type = StreamType.DASH_VOD,
            description = "Envivio DASH test stream"
        )
    )
}
