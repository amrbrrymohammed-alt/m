package com.example.ui.navigation

import kotlinx.serialization.Serializable

sealed interface MedoRoute {
    @Serializable data object Dashboard : MedoRoute
    @Serializable data object MyProjects : MedoRoute
    @Serializable data object NewProject : MedoRoute
    @Serializable data class UploadMedia(val projectId: String = "") : MedoRoute
    @Serializable data class AiAutoEdit(val projectId: String = "") : MedoRoute
    @Serializable data class VideoEditor(val projectId: String, val initialTool: String = "timeline") : MedoRoute
    @Serializable data class CaptionsStudio(val projectId: String) : MedoRoute
    @Serializable data class AudioStudio(val projectId: String) : MedoRoute
    @Serializable data class AiVoiceGenerator(val projectId: String = "") : MedoRoute
    @Serializable data class AiTranslation(val projectId: String = "") : MedoRoute
    @Serializable data class AiToolsHub(val projectId: String = "") : MedoRoute
    @Serializable data object Templates : MedoRoute
    @Serializable data class ExportStudio(val projectId: String) : MedoRoute
    @Serializable data object Profile : MedoRoute
    @Serializable data object Settings : MedoRoute
    @Serializable data object LanguageSettings : MedoRoute
    @Serializable data object StorageManagement : MedoRoute
}
