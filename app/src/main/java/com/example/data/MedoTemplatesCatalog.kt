package com.example.data

import com.example.data.model.VideoTemplate

object MedoTemplatesCatalog {

    val videoStyles = listOf(
        "Cinematic",
        "Documentary",
        "Storytelling",
        "Educational",
        "Historical",
        "Marketing",
        "Social Media",
        "Corporate",
        "Minimal"
    )

    val transitions = listOf(
        "None",
        "Fade",
        "Dissolve",
        "Cross Dissolve",
        "Zoom",
        "Slide",
        "Wipe",
        "Blur",
        "Spin",
        "Flash",
        "Glitch",
        "Light Leak",
        "Morph",
        "Smooth Motion",
        "Cinematic Transitions"
    )

    val filters = listOf(
        "None",
        "Cinematic",
        "Vintage",
        "Black & White",
        "Blur",
        "Glow",
        "Glitch",
        "RGB Split",
        "Grain",
        "Vignette",
        "Light Effects",
        "Color Effects",
        "Motion Blur"
    )

    val captionTemplates = listOf(
        "Classic Captions",
        "Modern Captions",
        "Minimal Captions",
        "Cinematic Captions",
        "Bold Captions",
        "Highlight Captions",
        "Word-by-Word Captions",
        "Social Media Captions",
        "Documentary Subtitles"
    )

    val textAnimations = listOf(
        "Fade In",
        "Slide Up",
        "Zoom Pop",
        "Typewriter",
        "Glow Reveal",
        "Cinematic Drift"
    )

    val aspectRatios = listOf("16:9", "9:16", "1:1", "4:5", "21:9")
    val resolutions = listOf("720p", "1080p", "1440p", "4K")
    val frameRates = listOf(24, 25, 30, 50, 60)

    val templates = listOf(
        VideoTemplate(
            id = "tpl_youtube_4k",
            name = "YouTube Cinema 4K",
            category = "YouTube",
            aspectRatio = "16:9",
            style = "Cinematic",
            defaultDurationSec = 30,
            transition = "Cross Dissolve",
            filter = "Cinematic",
            captionStyle = "Cinematic Captions",
            titlePlaceholder = "YOUR STORY BEGINS HERE",
            accentHex = 0xFF4CC9FF
        ),
        VideoTemplate(
            id = "tpl_yt_shorts",
            name = "Shorts Viral Hook",
            category = "YouTube Shorts",
            aspectRatio = "9:16",
            style = "Social Media",
            defaultDurationSec = 15,
            transition = "Zoom",
            filter = "Color Effects",
            captionStyle = "Word-by-Word Captions",
            titlePlaceholder = "3 SECRETS YOU NEED",
            accentHex = 0xFFFF5A5F
        ),
        VideoTemplate(
            id = "tpl_tiktok",
            name = "TikTok Dynamic Beat",
            category = "TikTok",
            aspectRatio = "9:16",
            style = "Social Media",
            defaultDurationSec = 15,
            transition = "Flash",
            filter = "Glitch",
            captionStyle = "Bold Captions",
            titlePlaceholder = "WATCH UNTIL THE END",
            accentHex = 0xFF00F2EA
        ),
        VideoTemplate(
            id = "tpl_reels",
            name = "Reels Aesthetic Glass",
            category = "Instagram Reels",
            aspectRatio = "9:16",
            style = "Minimal",
            defaultDurationSec = 20,
            transition = "Smooth Motion",
            filter = "Glow",
            captionStyle = "Modern Captions",
            titlePlaceholder = "Daily Visual Diary",
            accentHex = 0xFFC084FC
        ),
        VideoTemplate(
            id = "tpl_facebook",
            name = "Facebook Square Story",
            category = "Facebook",
            aspectRatio = "1:1",
            style = "Storytelling",
            defaultDurationSec = 25,
            transition = "Slide",
            filter = "Light Effects",
            captionStyle = "Social Media Captions",
            titlePlaceholder = "Share Your Moment",
            accentHex = 0xFF3B82F6
        ),
        VideoTemplate(
            id = "tpl_marketing",
            name = "Product Launch Ad",
            category = "Marketing",
            aspectRatio = "4:5",
            style = "Marketing",
            defaultDurationSec = 20,
            transition = "Morph",
            filter = "Color Effects",
            captionStyle = "Highlight Captions",
            titlePlaceholder = "INTRODUCING THE FUTURE",
            accentHex = 0xFFF59E0B
        ),
        VideoTemplate(
            id = "tpl_educational",
            name = "Course & Explainer",
            category = "Educational",
            aspectRatio = "16:9",
            style = "Educational",
            defaultDurationSec = 45,
            transition = "Wipe",
            filter = "None",
            captionStyle = "Classic Captions",
            titlePlaceholder = "Lesson 01 · Core Concepts",
            accentHex = 0xFF10B981
        ),
        VideoTemplate(
            id = "tpl_documentary",
            name = "Deep Documentary",
            category = "Documentary",
            aspectRatio = "21:9",
            style = "Documentary",
            defaultDurationSec = 60,
            transition = "Dissolve",
            filter = "Vignette",
            captionStyle = "Documentary Subtitles",
            titlePlaceholder = "CHAPTER I · THE ARCHIVE",
            accentHex = 0xFF94A3B8
        ),
        VideoTemplate(
            id = "tpl_historical",
            name = "Historical Chronicle",
            category = "Historical",
            aspectRatio = "16:9",
            style = "Historical",
            defaultDurationSec = 40,
            transition = "Fade",
            filter = "Vintage",
            captionStyle = "Documentary Subtitles",
            titlePlaceholder = "1924 · TIMELESS MEMORY",
            accentHex = 0xFFD97706
        ),
        VideoTemplate(
            id = "tpl_cinematic",
            name = "Anamorphic Film",
            category = "Cinematic",
            aspectRatio = "21:9",
            style = "Cinematic",
            defaultDurationSec = 30,
            transition = "Light Leak",
            filter = "Cinematic",
            captionStyle = "Cinematic Captions",
            titlePlaceholder = "PROJECT AURORA",
            accentHex = 0xFF7B5CFF
        ),
        VideoTemplate(
            id = "tpl_business",
            name = "Executive Pitch",
            category = "Business",
            aspectRatio = "16:9",
            style = "Corporate",
            defaultDurationSec = 30,
            transition = "Smooth Motion",
            filter = "None",
            captionStyle = "Minimal Captions",
            titlePlaceholder = "Q4 Vision & Growth",
            accentHex = 0xFF38BDF8
        )
    )
}
