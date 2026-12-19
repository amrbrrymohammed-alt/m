package com.example.localization

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

data class LanguageDialect(
    val id: String,
    val label: String,
    val bcp47Tag: String
)

data class SupportedLanguage(
    val number: Int,
    val code: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean = false,
    val dialects: List<LanguageDialect> = emptyList()
)

data class AppStrings(
    val appTagline: String,
    val freeForeverBadge: String,
    val signInWithGoogle: String,
    val signingIn: String,
    val signOut: String,
    val navHome: String,
    val navProjects: String,
    val navUpload: String,
    val navProfile: String,
    val newCreation: String,
    val createNewProject: String,
    val recentProjects: String,
    val myProjects: String,
    val aiTools: String,
    val templates: String,
    val aiVoice: String,
    val captions: String,
    val audioStudio: String,
    val exportStudio: String,
    val storageManagement: String,
    val settings: String,
    val languageSettings: String,
    val profile: String,
    val aiAutoEdit: String,
    val videoEditor: String,
    val timelineEditor: String,
    val transitions: String,
    val effects: String,
    val textEditor: String,
    val captionsStudio: String,
    val aiTranslation: String,
    val colorGrading: String,
    val backgroundTools: String,
    val export4k: String,
    val storageUsed: String,
    val storageAvailable: String,
    val uploadMedia: String,
    val addPhotosVideos: String,
    val addAudioMusic: String,
    val importSubtitles: String,
    val generateAutoEdit: String,
    val describeVideoPrompt: String,
    val selectVideoStyle: String,
    val generateCaptions: String,
    val translateCaptions: String,
    val exportSrt: String,
    val exportVtt: String,
    val burnInCaptions: String,
    val generateVoiceover: String,
    val addToTimeline: String,
    val exportVideoNow: String,
    val resolutionWarning4k: String,
    val deleteAccountData: String,
    val confirmDelete: String,
    val cancel: String,
    val save: String,
    val rename: String,
    val duplicate: String,
    val delete: String,
    val backupJson: String,
    val play: String,
    val pause: String,
    val emptyProjectsHint: String,
    val errorNetworkOrAuth: String,
    val loading: String,
    val freeAllToolsUnlocked: String,
    val shareApp: String,
    val shareAppSubtitle: String,
    val openInChrome: String,
    val copyLink: String,
    val linkCopied: String,
    val shareAppApk: String,
    val apkDownloadHint: String,
    val missingLocalFileHint: String
)

object SupportedLanguages {
    val all: List<SupportedLanguage> = listOf(
        SupportedLanguage(
            1, "ar", "العربية", "Arabic", isRtl = true,
            dialects = listOf(
                LanguageDialect("ar-MSA", "العربية الفصحى (MSA)", "ar-SA"),
                LanguageDialect("ar-EG", "المصرية (Egyptian)", "ar-EG"),
                LanguageDialect("ar-SA", "السعودية (Saudi)", "ar-SA"),
                LanguageDialect("ar-GULF", "الخليجية (Gulf)", "ar-AE"),
                LanguageDialect("ar-LEV", "الشامية (Levantine)", "ar-LB"),
                LanguageDialect("ar-MA", "المغربية (Moroccan)", "ar-MA")
            )
        ),
        SupportedLanguage(
            2, "en", "English", "English",
            dialects = listOf(
                LanguageDialect("en-US", "American English (US)", "en-US"),
                LanguageDialect("en-GB", "British English (UK)", "en-GB")
            )
        ),
        SupportedLanguage(3, "fr", "Français", "French"),
        SupportedLanguage(
            4, "es", "Español", "Spanish",
            dialects = listOf(
                LanguageDialect("es-ES", "Español de España", "es-ES"),
                LanguageDialect("es-MX", "Español de México", "es-MX")
            )
        ),
        SupportedLanguage(5, "de", "Deutsch", "German"),
        SupportedLanguage(6, "it", "Italiano", "Italian"),
        SupportedLanguage(
            7, "pt", "Português", "Portuguese",
            dialects = listOf(
                LanguageDialect("pt-BR", "Português Brasileiro", "pt-BR"),
                LanguageDialect("pt-PT", "Português Europeu", "pt-PT")
            )
        ),
        SupportedLanguage(8, "ru", "Русский", "Russian"),
        SupportedLanguage(9, "zh-CN", "简体中文", "Chinese (Simplified)"),
        SupportedLanguage(10, "zh-TW", "繁體中文", "Chinese (Traditional)"),
        SupportedLanguage(11, "ja", "日本語", "Japanese"),
        SupportedLanguage(12, "ko", "한국어", "Korean"),
        SupportedLanguage(13, "hi", "हिन्दी", "Hindi"),
        SupportedLanguage(14, "ur", "اردو", "Urdu", isRtl = true),
        SupportedLanguage(15, "tr", "Türkçe", "Turkish"),
        SupportedLanguage(16, "fa", "فارسی", "Persian", isRtl = true),
        SupportedLanguage(17, "nl", "Nederlands", "Dutch"),
        SupportedLanguage(18, "sv", "Svenska", "Swedish"),
        SupportedLanguage(19, "nb", "Norsk", "Norwegian"),
        SupportedLanguage(20, "da", "Dansk", "Danish"),
        SupportedLanguage(21, "fi", "Suomi", "Finnish"),
        SupportedLanguage(22, "pl", "Polski", "Polish"),
        SupportedLanguage(23, "uk", "Українська", "Ukrainian"),
        SupportedLanguage(24, "el", "Ελληνικά", "Greek"),
        SupportedLanguage(25, "he", "עברית", "Hebrew", isRtl = true),
        SupportedLanguage(26, "id", "Bahasa Indonesia", "Indonesian"),
        SupportedLanguage(27, "ms", "Bahasa Melayu", "Malay"),
        SupportedLanguage(28, "th", "ไทย", "Thai"),
        SupportedLanguage(29, "vi", "Tiếng Việt", "Vietnamese"),
        SupportedLanguage(30, "fil", "Filipino", "Filipino"),
        SupportedLanguage(31, "bn", "বাংলা", "Bengali"),
        SupportedLanguage(32, "pa", "ਪੰਜਾਬੀ", "Punjabi"),
        SupportedLanguage(33, "ta", "தமிழ்", "Tamil"),
        SupportedLanguage(34, "te", "తెలుగు", "Telugu"),
        SupportedLanguage(35, "mr", "मराठी", "Marathi"),
        SupportedLanguage(36, "sw", "Kiswahili", "Swahili"),
        SupportedLanguage(37, "am", "አማርኛ", "Amharic"),
        SupportedLanguage(38, "ro", "Română", "Romanian"),
        SupportedLanguage(39, "cs", "Čeština", "Czech"),
        SupportedLanguage(40, "sk", "Slovenčina", "Slovak"),
        SupportedLanguage(41, "hu", "Magyar", "Hungarian"),
        SupportedLanguage(42, "bg", "Български", "Bulgarian"),
        SupportedLanguage(43, "hr", "Hrvatski", "Croatian"),
        SupportedLanguage(44, "sr", "Српски", "Serbian"),
        SupportedLanguage(45, "sl", "Slovenščina", "Slovenian"),
        SupportedLanguage(46, "ca", "Català", "Catalan"),
        SupportedLanguage(47, "sq", "Shqip", "Albanian"),
        SupportedLanguage(48, "uz", "Oʻzbekcha", "Uzbek"),
        SupportedLanguage(49, "ne", "नेपाली", "Nepali"),
        SupportedLanguage(50, "is", "Íslenska", "Icelandic")
    )

    fun byCode(code: String): SupportedLanguage =
        all.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: all[1]

    fun layoutDirectionFor(code: String): LayoutDirection =
        if (byCode(code).isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    fun localeFor(code: String): Locale = Locale.forLanguageTag(code)

    fun stringsFor(code: String): AppStrings = when (code.lowercase()) {
        "ar" -> AppStrings(
            appTagline = "قصتك. رؤيتك. مونتاج بالذكاء الاصطناعي.",
            freeForeverBadge = "مجاني 100% للأبد · بدون علامة مائية · حتى 4K",
            signInWithGoogle = "تسجيل الدخول عبر Google",
            signingIn = "جارٍ تسجيل الدخول...",
            signOut = "تسجيل الخروج",
            navHome = "الرئيسية",
            navProjects = "المشاريع",
            navUpload = "رفع ملفات",
            navProfile = "حسابي",
            newCreation = "إبداع جديد",
            createNewProject = "إنشاء مشروع جديد",
            recentProjects = "المشاريع الأخيرة",
            myProjects = "مشاريعي",
            aiTools = "أدوات الذكاء الاصطناعي",
            templates = "القوالب",
            aiVoice = "التعليق الصوتي AI",
            captions = "الكابشن",
            audioStudio = "استوديو الصوت",
            exportStudio = "استوديو التصدير",
            storageManagement = "إدارة التخزين",
            settings = "الإعدادات",
            languageSettings = "إعدادات اللغة (50 لغة)",
            profile = "الملف الشخصي",
            aiAutoEdit = "المونتاج التلقائي بالذكاء الاصطناعي",
            videoEditor = "محرر الفيديو الاحترافي",
            timelineEditor = "الخط الزمني متعدد المسارات",
            transitions = "الانتقالات",
            effects = "المؤثرات والفلاتر",
            textEditor = "محرر النصوص والعناوين",
            captionsStudio = "استوديو الكابشن والترجمة",
            aiTranslation = "الترجمة التلقائية بالذكاء الاصطناعي",
            colorGrading = "تصحيح الألوان",
            backgroundTools = "أدوات الخلفية والعزل",
            export4k = "تصدير 4K حقيقي",
            storageUsed = "المساحة المستخدمة",
            storageAvailable = "المساحة المتاحة",
            uploadMedia = "رفع الوسائط",
            addPhotosVideos = "إضافة صور وفيديوهات",
            addAudioMusic = "إضافة صوت وموسيقى",
            importSubtitles = "استيراد ترجمة SRT/VTT",
            generateAutoEdit = "إنشاء مونتاج تلقائي ذكي",
            describeVideoPrompt = "صف شكل الفيديو المطلوب وتسلسل المشاهد...",
            selectVideoStyle = "اختر نمط الفيديو",
            generateCaptions = "توليد الكابشن تلقائيًا",
            translateCaptions = "ترجمة الكابشن",
            exportSrt = "تصدير SRT",
            exportVtt = "تصدير VTT",
            burnInCaptions = "حرق الترجمة داخل الفيديو",
            generateVoiceover = "توليد تعليق صوتي",
            addToTimeline = "إضافة للخط الزمني",
            exportVideoNow = "بدء التصدير الفعلي",
            resolutionWarning4k = "ملاحظة دقة 4K الحقيقية: لا يتم تكبير المصادر منخفضة الدقة بشكل وهمي؛ أضف ملفات 4K لإخراج 3840×2160 أصلي.",
            deleteAccountData = "حذف الحساب وجميع البيانات",
            confirmDelete = "تأكيد الحذف",
            cancel = "إلغاء",
            save = "حفظ",
            rename = "إعادة تسمية",
            duplicate = "نسخ المشروع",
            delete = "حذف",
            backupJson = "تصدير نسخة احتياطية",
            play = "تشغيل",
            pause = "إيقاف مؤقت",
            emptyProjectsHint = "ابدأ مشروعك الأول بالضغط على + إبداع جديد لرفع الوسائط والمونتاج بالذكاء الاصطناعي.",
            errorNetworkOrAuth = "يرجى التحقق من الاتصال والمحاولة مجددًا.",
            loading = "جارٍ التحميل...",
            freeAllToolsUnlocked = "جميع أدوات المونتاج والذكاء الاصطناعي وتصدير 4K متاحة مجانًا للجميع.",
            shareApp = "مشاركة وتحميل التطبيق",
            shareAppSubtitle = "افتح رابط MEDO AI من متصفح Chrome للمعاينة والمشاركة، أو قم بتنزيل ملف APK مباشرة من قائمة Export في AI Studio.",
            openInChrome = "فتح الرابط في Chrome",
            copyLink = "نسخ الرابط",
            linkCopied = "تم نسخ رابط التطبيق بنجاح.",
            shareAppApk = "مشاركة حزمة APK من الجهاز",
            apkDownloadHint = "لتنزيل ملف APK مباشر على هاتفك: اختر Settings ثم Generate APK من شريط AI Studio.",
            missingLocalFileHint = "الملف المحلي مفقود — اضغط استبدال لاختيار الوسائط"
        )
        "fr" -> englishStrings.copy(
            appTagline = "Votre histoire. Votre vision. Montage IA.",
            freeForeverBadge = "100% Gratuit · Sans filigrane · Jusqu'à 4K",
            signInWithGoogle = "Se connecter avec Google",
            navHome = "Accueil", navProjects = "Projets", navUpload = "Importer", navProfile = "Profil",
            newCreation = "Nouvelle création", createNewProject = "Créer un projet",
            recentProjects = "Projets récents", myProjects = "Mes projets",
            aiTools = "Outils IA", templates = "Modèles", aiVoice = "Voix IA", captions = "Sous-titres",
            audioStudio = "Studio Audio", exportStudio = "Studio Export", settings = "Paramètres",
            languageSettings = "Langue (50 langues)", cancel = "Annuler", save = "Enregistrer", delete = "Supprimer"
        )
        "es" -> englishStrings.copy(
            appTagline = "Tu historia. Tu visión. Edición con IA.",
            freeForeverBadge = "100% Gratis · Sin marca de agua · Hasta 4K",
            signInWithGoogle = "Iniciar sesión con Google",
            navHome = "Inicio", navProjects = "Proyectos", navUpload = "Subir", navProfile = "Perfil",
            newCreation = "Nueva creación", createNewProject = "Crear proyecto",
            recentProjects = "Proyectos recientes", myProjects = "Mis proyectos",
            aiTools = "Herramientas IA", templates = "Plantillas", aiVoice = "Voz IA", captions = "Subtítulos",
            audioStudio = "Estudio de Audio", exportStudio = "Exportar", settings = "Ajustes",
            languageSettings = "Idioma (50 idiomas)", cancel = "Cancelar", save = "Guardar", delete = "Eliminar"
        )
        "de" -> englishStrings.copy(
            appTagline = "Deine Story. Deine Vision. KI-Schnitt.",
            freeForeverBadge = "100% Kostenlos · Kein Wasserzeichen · Bis 4K",
            signInWithGoogle = "Mit Google anmelden",
            navHome = "Start", navProjects = "Projekte", navUpload = "Medien", navProfile = "Profil",
            newCreation = "Neues Projekt", createNewProject = "Neues Projekt erstellen",
            recentProjects = "Letzte Projekte", myProjects = "Meine Projekte",
            aiTools = "KI-Tools", templates = "Vorlagen", aiVoice = "KI-Stimme", captions = "Untertitel",
            audioStudio = "Audio-Studio", exportStudio = "Export-Studio", settings = "Einstellungen",
            languageSettings = "Sprache (50 Sprachen)", cancel = "Abbrechen", save = "Speichern", delete = "Löschen"
        )
        "it" -> englishStrings.copy(
            appTagline = "La tua storia. La tua visione. Editing IA.",
            signInWithGoogle = "Accedi con Google",
            navHome = "Home", navProjects = "Progetti", navUpload = "Carica", navProfile = "Profilo",
            newCreation = "Nuova creazione", myProjects = "I miei progetti", aiTools = "Strumenti IA",
            templates = "Modelli", captions = "Sottotitoli", settings = "Impostazioni", cancel = "Annulla", save = "Salva"
        )
        "pt" -> englishStrings.copy(
            appTagline = "Sua história. Sua visão. Edição com IA.",
            signInWithGoogle = "Entrar com o Google",
            navHome = "Início", navProjects = "Projetos", navUpload = "Enviar", navProfile = "Perfil",
            newCreation = "Nova criação", myProjects = "Meus projetos", aiTools = "Ferramentas IA",
            templates = "Modelos", captions = "Legendas", settings = "Configurações", cancel = "Cancelar", save = "Salvar"
        )
        "ru" -> englishStrings.copy(
            appTagline = "Ваша история. Ваше видение. ИИ-монтаж.",
            signInWithGoogle = "Войти через Google",
            navHome = "Главная", navProjects = "Проекты", navUpload = "Загрузить", navProfile = "Профиль",
            newCreation = "Создать", myProjects = "Мои проекты", aiTools = "ИИ-инструменты",
            templates = "Шаблоны", captions = "Субтитры", settings = "Настройки", cancel = "Отмена", save = "Сохранить"
        )
        "zh-cn" -> englishStrings.copy(
            appTagline = "你的故事，你的视野，AI 智能剪辑。",
            signInWithGoogle = "使用 Google 登录",
            navHome = "首页", navProjects = "项目", navUpload = "上传", navProfile = "我的",
            newCreation = "新建创作", myProjects = "我的项目", aiTools = "AI 工具",
            templates = "模板", captions = "字幕", settings = "设置", cancel = "取消", save = "保存"
        )
        "zh-tw" -> englishStrings.copy(
            appTagline = "你的故事，你的視野，AI 專業剪輯。",
            signInWithGoogle = "使用 Google 登入",
            navHome = "首頁", navProjects = "專案", navUpload = "上傳", navProfile = "個人檔案",
            newCreation = "新增創作", myProjects = "我的專案", aiTools = "AI 工具",
            templates = "範本", captions = "字幕", settings = "設定", cancel = "取消", save = "儲存"
        )
        "ja" -> englishStrings.copy(
            appTagline = "あなたの物語を、AI編集で。",
            signInWithGoogle = "Google でログイン",
            navHome = "ホーム", navProjects = "プロジェクト", navUpload = "追加", navProfile = "プロフィール",
            newCreation = "新規作成", myProjects = "マイプロジェクト", aiTools = "AI ツール",
            templates = "テンプレート", captions = "字幕", settings = "設定", cancel = "キャンセル", save = "保存"
        )
        "ko" -> englishStrings.copy(
            appTagline = "당신의 이야기, 당신의 비전, AI 편집.",
            signInWithGoogle = "Google로 로그인",
            navHome = "홈", navProjects = "프로젝트", navUpload = "업로드", navProfile = "프로필",
            newCreation = "새 프로젝트", myProjects = "내 프로젝트", aiTools = "AI 도구",
            templates = "템플릿", captions = "자막", settings = "설정", cancel = "취소", save = "저장"
        )
        "hi" -> englishStrings.copy(
            appTagline = "आपकी कहानी। आपका विज़न। AI संपादन।",
            signInWithGoogle = "Google से साइन इन करें",
            navHome = "होम", navProjects = "प्रोजेक्ट्स", navUpload = "अपलोड", navProfile = "प्रोफ़ाइल",
            newCreation = "नया निर्माण", myProjects = "मेरे प्रोजेक्ट्स", aiTools = "AI टूल्स",
            templates = "टेम्पलेट्स", captions = "कैप्शन", settings = "सेटिंग्स", cancel = "रद्द करें", save = "सहेजें"
        )
        "ur" -> englishStrings.copy(
            appTagline = "آپ کی کہانی۔ آپ کا وژن۔ AI ایڈیٹنگ۔",
            freeForeverBadge = "ہمیشہ 100% مفت · کوئی واٹر مارک نہیں · 4K تک",
            signInWithGoogle = "Google کے ساتھ سائن ان کریں",
            navHome = "ہوم", navProjects = "پروجیکٹس", navUpload = "اپ لوڈ", navProfile = "پروفائل",
            newCreation = "نئی تخلیق", createNewProject = "نیا پروجیکٹ بنائیں",
            myProjects = "میرے پروجیکٹس", aiTools = "AI ٹولز", templates = "ٹیمپلیٹس",
            aiVoice = "AI آواز", captions = "کیپشنز", settings = "ترتیبات",
            languageSettings = "زبان کی ترتیبات (50 زبانیں)", cancel = "منسوخ", save = "محفوظ کریں", delete = "حذف کریں"
        )
        "tr" -> englishStrings.copy(
            appTagline = "Hikayen. Vizyonun. Yapay Zeka Kurgu.",
            signInWithGoogle = "Google ile Giriş Yap",
            navHome = "Ana Sayfa", navProjects = "Projeler", navUpload = "Yükle", navProfile = "Profil",
            newCreation = "Yeni Oluştur", myProjects = "Projelerim", aiTools = "AI Araçları",
            templates = "Şablonlar", captions = "Altyazılar", settings = "Ayarlar", cancel = "İptal", save = "Kaydet"
        )
        "fa" -> englishStrings.copy(
            appTagline = "داستان شما. دیدگاه شما. تدوین هوش مصنوعی.",
            freeForeverBadge = "100% رایگان همیشگی · بدون واترمارک · تا 4K",
            signInWithGoogle = "ورود با Google",
            navHome = "خانه", navProjects = "پروژه‌ها", navUpload = "آپلود", navProfile = "پروفایل",
            newCreation = "پروژه جدید", createNewProject = "ایجاد پروژه جدید",
            myProjects = "پروژه‌های من", aiTools = "ابزارهای هوش مصنوعی", templates = "قالب‌ها",
            aiVoice = "صدای هوش مصنوعی", captions = "زیرنویس", settings = "تنظیمات",
            languageSettings = "تنظیمات زبان (50 زبان)", cancel = "لغو", save = "ذخیره", delete = "حذف"
        )
        "he" -> englishStrings.copy(
            appTagline = "הסיפור שלך. החזון שלך. עריכת AI.",
            freeForeverBadge = "100% חינם לתמיד · ללא סימן מים · עד 4K",
            signInWithGoogle = "התחבר עם Google",
            navHome = "בית", navProjects = "פרויקטים", navUpload = "העלאה", navProfile = "פרופיל",
            newCreation = "יצירה חדשה", createNewProject = "צור פרויקט חדש",
            myProjects = "הפרויקטים שלי", aiTools = "כלי AI", templates = "תבניות",
            aiVoice = "קריינות AI", captions = "כתוביות", settings = "הגדרות",
            languageSettings = "הגדרות שפה (50 שפות)", cancel = "ביטול", save = "שמור", delete = "מחק"
        )
        "nl" -> englishStrings.copy(navHome = "Home", navProjects = "Projecten", navUpload = "Uploaden", navProfile = "Profiel", newCreation = "Nieuw project", settings = "Instellingen")
        "sv" -> englishStrings.copy(navHome = "Hem", navProjects = "Projekt", navUpload = "Ladda upp", navProfile = "Profil", newCreation = "Nytt projekt", settings = "Inställningar")
        "nb" -> englishStrings.copy(navHome = "Hjem", navProjects = "Prosjekter", navUpload = "Last opp", navProfile = "Profil", newCreation = "Nytt prosjekt", settings = "Innstillinger")
        "da" -> englishStrings.copy(navHome = "Hjem", navProjects = "Projekter", navUpload = "Upload", navProfile = "Profil", newCreation = "Nyt projekt", settings = "Indstillinger")
        "fi" -> englishStrings.copy(navHome = "Koti", navProjects = "Projektit", navUpload = "Lataa", navProfile = "Profiili", newCreation = "Uusi luomus", settings = "Asetukset")
        "pl" -> englishStrings.copy(navHome = "Start", navProjects = "Projekty", navUpload = "Dodaj", navProfile = "Profil", newCreation = "Nowy projekt", settings = "Ustawienia")
        "uk" -> englishStrings.copy(navHome = "Головна", navProjects = "Проєкти", navUpload = "Додати", navProfile = "Профіль", newCreation = "Створити", settings = "Налаштування")
        "el" -> englishStrings.copy(navHome = "Αρχική", navProjects = "Έργα", navUpload = "Μεταφόρτωση", navProfile = "Προφίλ", newCreation = "Νέα δημιουργία", settings = "Ρυθμίσεις")
        "id" -> englishStrings.copy(navHome = "Beranda", navProjects = "Proyek", navUpload = "Unggah", navProfile = "Profil", newCreation = "Kreasi Baru", settings = "Pengaturan")
        "ms" -> englishStrings.copy(navHome = "Utama", navProjects = "Projek", navUpload = "Muat Naik", navProfile = "Profil", newCreation = "Ciptaan Baharu", settings = "Tetapan")
        "th" -> englishStrings.copy(navHome = "หน้าหลัก", navProjects = "โปรเจกต์", navUpload = "อัปโหลด", navProfile = "โปรไฟล์", newCreation = "สร้างใหม่", settings = "การตั้งค่า")
        "vi" -> englishStrings.copy(navHome = "Trang chủ", navProjects = "Dự án", navUpload = "Tải lên", navProfile = "Hồ sơ", newCreation = "Tạo mới", settings = "Cài đặt")
        "fil" -> englishStrings.copy(navHome = "Tahanan", navProjects = "Proyekto", navUpload = "I-upload", navProfile = "Profile", newCreation = "Bagong Likha", settings = "Mga Setting")
        "bn" -> englishStrings.copy(navHome = "হোম", navProjects = "প্রজেক্ট", navUpload = "আপলোড", navProfile = "প্রোফাইল", newCreation = "নতুন তৈরি", settings = "সেটিংস")
        "pa" -> englishStrings.copy(navHome = "ਘਰ", navProjects = "ਪ੍ਰੋਜੈਕਟ", navUpload = "ਅੱਪਲੋਡ", navProfile = "ਪ੍ਰੋਫਾਈਲ", newCreation = "ਨਵੀਂ ਰਚਨਾ", settings = "ਸੈਟਿੰਗਾਂ")
        "ta" -> englishStrings.copy(navHome = "முகப்பு", navProjects = "திட்டங்கள்", navUpload = "பதிவேற்று", navProfile = "சுயவிவரம்", newCreation = "புதிய படைப்பு", settings = "அமைப்புகள்")
        "te" -> englishStrings.copy(navHome = "హోమ్", navProjects = "ప్రాజెక్ట్స్", navUpload = "అప్‌లోడ్", navProfile = "ప్రొఫైల్", newCreation = "కొత్త క్రియేషన్", settings = "సెట్టింగ్స్")
        "mr" -> englishStrings.copy(navHome = "मुख्यपृष्ठ", navProjects = "प्रकल्प", navUpload = "अपलोड", navProfile = "प्रोफाइल", newCreation = "नवीन निर्मिती", settings = "सेटिंग्ज")
        "sw" -> englishStrings.copy(navHome = "Nyumbani", navProjects = "Miradi", navUpload = "Pakia", navProfile = "Wasifu", newCreation = "Ubunifu Mpya", settings = "Mipangilio")
        "am" -> englishStrings.copy(navHome = "መነሻ", navProjects = "ፕሮጀክቶች", navUpload = "ስቀል", navProfile = "መገለጫ", newCreation = "አዲስ ፈጠራ", settings = "ቅንብሮች")
        "ro" -> englishStrings.copy(navHome = "Acasă", navProjects = "Proiecte", navUpload = "Încarcă", navProfile = "Profil", newCreation = "Creație nouă", settings = "Setări")
        "cs" -> englishStrings.copy(navHome = "Domů", navProjects = "Projekty", navUpload = "Nahrát", navProfile = "Profil", newCreation = "Nový projekt", settings = "Nastavení")
        "sk" -> englishStrings.copy(navHome = "Domov", navProjects = "Projekty", navUpload = "Nahrať", navProfile = "Profil", newCreation = "Nový projekt", settings = "Nastavenia")
        "hu" -> englishStrings.copy(navHome = "Kezdőlap", navProjects = "Projektek", navUpload = "Feltöltés", navProfile = "Profil", newCreation = "Új projekt", settings = "Beállítások")
        "bg" -> englishStrings.copy(navHome = "Начало", navProjects = "Проекти", navUpload = "Качване", navProfile = "Профил", newCreation = "Нов проект", settings = "Настройки")
        "hr" -> englishStrings.copy(navHome = "Početna", navProjects = "Projekti", navUpload = "Prenesi", navProfile = "Profil", newCreation = "Nova kreacija", settings = "Postavke")
        "sr" -> englishStrings.copy(navHome = "Почетна", navProjects = "Пројекти", navUpload = "Отпреми", navProfile = "Профил", newCreation = "Нови пројекат", settings = "Подешавања")
        "sl" -> englishStrings.copy(navHome = "Domov", navProjects = "Projekti", navUpload = "Naloži", navProfile = "Profil", newCreation = "Nov projekt", settings = "Nastavitve")
        "ca" -> englishStrings.copy(navHome = "Inici", navProjects = "Projectes", navUpload = "Puja", navProfile = "Perfil", newCreation = "Nova creació", settings = "Configuració")
        "sq" -> englishStrings.copy(navHome = "Kreu", navProjects = "Projektet", navUpload = "Ngarko", navProfile = "Profili", newCreation = "Krijim i ri", settings = "Cilësimet")
        "uz" -> englishStrings.copy(navHome = "Bosh sahifa", navProjects = "Loyihalar", navUpload = "Yuklash", navProfile = "Profil", newCreation = "Yangi loyiha", settings = "Sozlamalar")
        "ne" -> englishStrings.copy(navHome = "गृह", navProjects = "परियोजनाहरू", navUpload = "अपलोड", navProfile = "प्रोफाइल", newCreation = "नयाँ सिर्जना", settings = "सेटिङहरू")
        "is" -> englishStrings.copy(navHome = "Heim", navProjects = "Verkefni", navUpload = "Hlaða upp", navProfile = "Prófíll", newCreation = "Ný sköpun", settings = "Stillingar")
        else -> englishStrings
    }

    private val englishStrings = AppStrings(
        appTagline = "Your Story. Your Vision. AI Editing.",
        freeForeverBadge = "100% Free Forever · No Watermarks · Up to 4K",
        signInWithGoogle = "Sign in with Google",
        signingIn = "Signing in...",
        signOut = "Sign Out",
        navHome = "Home",
        navProjects = "Projects",
        navUpload = "Upload",
        navProfile = "Profile",
        newCreation = "New Creation",
        createNewProject = "Create New Project",
        recentProjects = "Recent Projects",
        myProjects = "My Projects",
        aiTools = "AI Tools",
        templates = "Templates",
        aiVoice = "AI Voice",
        captions = "Captions",
        audioStudio = "Audio Studio",
        exportStudio = "Export Studio",
        storageManagement = "Storage Management",
        settings = "Settings",
        languageSettings = "Language Settings (50 Languages)",
        profile = "Profile",
        aiAutoEdit = "AI Auto Edit",
        videoEditor = "Video Editor",
        timelineEditor = "Multi-Track Timeline",
        transitions = "Transitions",
        effects = "Effects & Filters",
        textEditor = "Text & Title Editor",
        captionsStudio = "Captions Studio",
        aiTranslation = "AI Translation",
        colorGrading = "Color Grading",
        backgroundTools = "Background Tools",
        export4k = "True 4K Export",
        storageUsed = "Storage Used",
        storageAvailable = "Available",
        uploadMedia = "Upload Media",
        addPhotosVideos = "Add Photos & Videos",
        addAudioMusic = "Add Audio & Music",
        importSubtitles = "Import SRT / VTT",
        generateAutoEdit = "Run AI Auto Edit",
        describeVideoPrompt = "Describe the video story, pacing, mood, and scene order...",
        selectVideoStyle = "Select Video Style",
        generateCaptions = "Generate Auto Captions",
        translateCaptions = "Translate Captions",
        exportSrt = "Export SRT",
        exportVtt = "Export VTT",
        burnInCaptions = "Burn Captions Into Export",
        generateVoiceover = "Generate AI Voiceover",
        addToTimeline = "Add to Timeline",
        exportVideoNow = "Start Real Export",
        resolutionWarning4k = "True 4K Integrity: Low-resolution sources are never upscaled artificially. Add 4K media for native 3840×2160 output.",
        deleteAccountData = "Delete Account & All Data",
        confirmDelete = "Confirm Delete",
        cancel = "Cancel",
        save = "Save",
        rename = "Rename",
        duplicate = "Duplicate",
        delete = "Delete",
        backupJson = "Export Backup JSON",
        play = "Play",
        pause = "Pause",
        emptyProjectsHint = "Tap + New Creation to import media, run AI Auto Edit, and cut in 4K.",
        errorNetworkOrAuth = "Please check your connection and try again.",
        loading = "Loading...",
        freeAllToolsUnlocked = "Every editing tool, AI engine, caption template, and 4K export is 100% free.",
        shareApp = "Share & Download App",
        shareAppSubtitle = "Open the MEDO AI link in Chrome to preview and share, or export an installable APK from the AI Studio menu.",
        openInChrome = "Open in Chrome",
        copyLink = "Copy Link",
        linkCopied = "App link copied to clipboard.",
        shareAppApk = "Share Device APK",
        apkDownloadHint = "Tip: To download an installable APK directly, open Settings → Generate APK in AI Studio.",
        missingLocalFileHint = "Local file missing — tap Replace to relink media"
    )
}

val LocalAppStrings = compositionLocalOf { SupportedLanguages.stringsFor("en") }
val LocalLanguageCode = compositionLocalOf { "en" }
