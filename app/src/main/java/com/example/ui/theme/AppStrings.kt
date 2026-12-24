package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf

data class LanguageOption(
    val code: String,
    val label: String,
    val nativeLabel: String,
    val countryTag: String
)

val SUPPORTED_LANGUAGE_OPTIONS: List<LanguageOption> = listOf(
    LanguageOption("English", "English", "English", "US / UK"),
    LanguageOption("Hindi", "Hindi", "हिन्दी", "IN"),
    LanguageOption("Spanish", "Spanish", "Español", "ES / MX"),
    LanguageOption("Portuguese", "Portuguese", "Português", "BR / PT"),
    LanguageOption("French", "French", "Français", "FR"),
    LanguageOption("German", "German", "Deutsch", "DE"),
    LanguageOption("Arabic", "Arabic", "العربية", "SA / AE"),
    LanguageOption("Russian", "Russian", "Русский", "RU"),
    LanguageOption("Japanese", "Japanese", "日本語", "JP"),
    LanguageOption("Korean", "Korean", "한국어", "KR"),
    LanguageOption("Chinese", "Chinese", "简体中文", "CN"),
    LanguageOption("Indonesian", "Indonesian", "Bahasa Indonesia", "ID"),
    LanguageOption("Turkish", "Turkish", "Türkçe", "TR"),
    LanguageOption("Vietnamese", "Vietnamese", "Tiếng Việt", "VN"),
    LanguageOption("Thai", "Thai", "ไทย", "TH"),
    LanguageOption("Italian", "Italian", "Italiano", "IT"),
    LanguageOption("Polish", "Polish", "Polski", "PL"),
    LanguageOption("Dutch", "Dutch", "Nederlands", "NL"),
    LanguageOption("Bengali", "Bengali", "বাংলা", "BD / IN"),
    LanguageOption("Urdu", "Urdu", "اردو", "PK"),
    LanguageOption("Tamil", "Tamil", "தமிழ்", "IN / LK"),
    LanguageOption("Telugu", "Telugu", "తెలుగు", "IN"),
    LanguageOption("Filipino", "Filipino", "Filipino", "PH"),
    LanguageOption("Malay", "Malay", "Bahasa Melayu", "MY"),
    LanguageOption("Persian", "Persian", "فارسی", "IR"),
    LanguageOption("Ukrainian", "Ukrainian", "Українська", "UA"),
    LanguageOption("Swedish", "Swedish", "Svenska", "SE"),
    LanguageOption("Greek", "Greek", "Ελληνικά", "GR")
)

data class AppStrings(
    val languageName: String = "English",
    // Main Menu
    val play: String = "Play",
    val login: String = "Login",
    val workshop: String = "Workshop",
    val localMode: String = "Local",
    val onlineMode: String = "Online",
    val shop: String = "Shop",
    val leaderboard: String = "Leaderboard",
    val dailyRewards: String = "Daily Rewards",
    val share: String = "Share",
    val settings: String = "Settings",
    val playerName: String = "Player Name",
    // HUD
    val topPlayers: String = "Top players",
    val inArena: String = "in the arena",
    val collectCoinsFormat: String = "Collect %d coins",
    val defeatEnemySingular: String = "Defeat 1 enemy",
    val defeatEnemiesFormat: String = "Defeat %d enemies",
    // Settings Tabs
    val tabGeneral: String = "General",
    val tabArena: String = "Arena",
    val tabControls: String = "Controls",
    val tabLanguage: String = "Language",
    // Settings General
    val music: String = "Music",
    val soundFx: String = "Sound FX",
    val vibration: String = "Vibration",
    val graphics: String = "Graphics",
    val on: String = "ON",
    val off: String = "OFF",
    val high: String = "HIGH",
    val low: String = "LOW",
    val muteAllAudio: String = "Mute All Audio",
    val unmuteAllAudio: String = "Unmute All Audio",
    // Settings Arena
    val miniMapPosition: String = "Mini-map position",
    val miniMapSize: String = "Mini-map size",
    val left: String = "Left",
    val right: String = "Right",
    val hudInterface: String = "Interface",
    val overlay: String = "Overlay",
    // Settings Controls
    val floatingJoystick: String = "Floating Joystick",
    val fixedJoystick: String = "Fixed Joystick",
    val leftSideTouch: String = "Left Side Touch",
    val leftSideDesc: String = "Hold for Speed Boost\nDouble-tap for Drift Dash",
    val rightSideJoystick: String = "Right Side Joystick",
    val rightFixedDesc: String = "Locked to bottom-right corner",
    val rightFloatingDesc: String = "Appears wherever your thumb touches",
    // Settings Language & Legal
    val selectLanguage: String = "Select Language",
    val privacyPolicy: String = "Privacy Policy",
    val terms: String = "Terms",
    // Account / Google Sign-In
    val fighterAccount: String = "Fighter Account",
    val googleSignedInSub: String = "Signed in with Google",
    val guestSub: String = "Sign in with Google to secure your account",
    val googleAccountBadge: String = "GOOGLE ACCOUNT",
    val guestModeBadge: String = "GUEST MODE",
    val guestFighter: String = "Guest Fighter",
    val levelProgress: String = "LEVEL PROGRESS",
    val matches: String = "MATCHES",
    val kills: String = "KILLS",
    val fighterTag: String = "FIGHTER TAG",
    val enterFighterName: String = "Enter your fighter name",
    val saveFighterTag: String = "Save Fighter Tag",
    val signInWithGoogle: String = "Sign in with Google",
    val signingIn: String = "Signing in...",
    val signOut: String = "Sign Out",
    val currentlyGuest: String = "Currently in Guest Mode",
    val close: String = "Close",
    // Email & Password Auth
    val emailAddress: String = "Email",
    val passwordLabel: String = "Password",
    val signInTab: String = "Sign In",
    val createAccountTab: String = "Create Account",
    val signInWithEmail: String = "Sign in with Email",
    val createAccountAction: String = "Create Account",
    val forgotPassword: String = "Forgot password?",
    val orDivider: String = "OR",
    val emailAccountBadge: String = "EMAIL ACCOUNT",
    val emailSignedInSub: String = "Signed in with Email",
    val accountSecuredSub: String = "Sign in with Email or Google to save progress"
)

val LocalAppStrings = staticCompositionLocalOf { AppStrings() }

object AppStringsCatalog {
    private val EN = AppStrings()

    private val HI = AppStrings(
        languageName = "Hindi",
        play = "खेलें", login = "लॉगिन", workshop = "वर्कशॉप", localMode = "लोकल", onlineMode = "ऑनलाइन",
        shop = "दुकान", leaderboard = "लीडरबोर्ड", dailyRewards = "दैनिक इनाम", share = "शेयर", settings = "सेटिंग्स",
        playerName = "खिलाड़ी का नाम", topPlayers = "शीर्ष खिलाड़ी", inArena = "अखाड़े में",
        collectCoinsFormat = "%d सिक्के इकट्ठा करें", defeatEnemySingular = "1 दुश्मन हराएँ", defeatEnemiesFormat = "%d दुश्मन हराएँ",
        tabGeneral = "सामान्य", tabArena = "अखाड़ा", tabControls = "नियंत्रण", tabLanguage = "भाषा",
        music = "संगीत", soundFx = "ध्वनि प्रभाव", vibration = "कंपन", graphics = "ग्राफ़िक्स",
        on = "चालू", off = "बंद", high = "उच्च", low = "कम",
        muteAllAudio = "सभी ऑडियो म्यूट करें", unmuteAllAudio = "सभी ऑडियो चालू करें",
        miniMapPosition = "मिनी-मैप स्थान", miniMapSize = "मिनी-मैप आकार", left = "बाएँ", right = "दाएँ",
        hudInterface = "इंटरफ़ेस", overlay = "ओवरले",
        floatingJoystick = "फ़्लोटिंग जॉयस्टिक", fixedJoystick = "फ़िक्स्ड जॉयस्टिक",
        leftSideTouch = "बाईं ओर टच", leftSideDesc = "स्पीड बूस्ट के लिए दबाएँ\nडैश के लिए डबल-टैप करें",
        rightSideJoystick = "दाईं ओर जॉयस्टिक", rightFixedDesc = "नीचे-दाएँ कोने में लॉक",
        rightFloatingDesc = "जहाँ अंगूठा छुए वहीं दिखाई देगा",
        selectLanguage = "भाषा चुनें", privacyPolicy = "गोपनीयता नीति", terms = "नियम",
        fighterAccount = "फ़ाइटर खाता", googleSignedInSub = "Google से साइन इन",
        guestSub = "खाता सुरक्षित करने के लिए Google से साइन इन करें",
        googleAccountBadge = "Google खाता", guestModeBadge = "गेस्ट मोड", guestFighter = "गेस्ट फ़ाइटर",
        levelProgress = "लेवल प्रगति", matches = "मैच", kills = "किल्स", fighterTag = "फ़ाइटर टैग",
        enterFighterName = "अपना नाम दर्ज करें", saveFighterTag = "नाम सहेजें",
        signInWithGoogle = "Google से साइन इन करें", signingIn = "साइन इन हो रहा है...",
        signOut = "साइन आउट", currentlyGuest = "अभी गेस्ट मोड में", close = "बंद करें"
    )

    private val ES = AppStrings(
        languageName = "Spanish",
        play = "Jugar", login = "Entrar", workshop = "Taller", localMode = "Local", onlineMode = "En línea",
        shop = "Tienda", leaderboard = "Ranking", dailyRewards = "Premios diarios", share = "Compartir", settings = "Ajustes",
        playerName = "Nombre", topPlayers = "Mejores jugadores", inArena = "en la arena",
        collectCoinsFormat = "Recoge %d monedas", defeatEnemySingular = "Derrota 1 enemigo", defeatEnemiesFormat = "Derrota %d enemigos",
        tabGeneral = "General", tabArena = "Arena", tabControls = "Controles", tabLanguage = "Idioma",
        music = "Música", soundFx = "Efectos", vibration = "Vibración", graphics = "Gráficos",
        on = "SÍ", off = "NO", high = "ALTO", low = "BAJO",
        muteAllAudio = "Silenciar todo", unmuteAllAudio = "Activar audio",
        miniMapPosition = "Posición minimapa", miniMapSize = "Tamaño minimapa", left = "Izq.", right = "Der.",
        hudInterface = "Interfaz", overlay = "Capa",
        floatingJoystick = "Joystick flotante", fixedJoystick = "Joystick fijo",
        leftSideTouch = "Toque izquierdo", leftSideDesc = "Mantén para acelerar\nDoble toque para embestir",
        rightSideJoystick = "Joystick derecho", rightFixedDesc = "Fijo en la esquina inferior",
        rightFloatingDesc = "Aparece donde toques",
        selectLanguage = "Elegir idioma", privacyPolicy = "Privacidad", terms = "Términos",
        fighterAccount = "Cuenta", googleSignedInSub = "Conectado con Google",
        guestSub = "Inicia sesión con Google para guardar tu perfil",
        googleAccountBadge = "CUENTA GOOGLE", guestModeBadge = "INVITADO", guestFighter = "Invitado",
        levelProgress = "PROGRESO", matches = "PARTIDAS", kills = "BAJAS", fighterTag = "NOMBRE",
        enterFighterName = "Escribe tu nombre", saveFighterTag = "Guardar nombre",
        signInWithGoogle = "Iniciar con Google", signingIn = "Entrando...",
        signOut = "Cerrar sesión", currentlyGuest = "Modo invitado activo", close = "Cerrar"
    )

    private val PT = AppStrings(
        languageName = "Portuguese",
        play = "Jogar", login = "Entrar", workshop = "Oficina", localMode = "Local", onlineMode = "Online",
        shop = "Loja", leaderboard = "Ranking", dailyRewards = "Diários", share = "Compartilhar", settings = "Ajustes",
        playerName = "Nome", topPlayers = "Melhores jogadores", inArena = "na arena",
        collectCoinsFormat = "Colete %d moedas", defeatEnemySingular = "Derrote 1 inimigo", defeatEnemiesFormat = "Derrote %d inimigos",
        tabGeneral = "Geral", tabArena = "Arena", tabControls = "Controles", tabLanguage = "Idioma",
        music = "Música", soundFx = "Efeitos", vibration = "Vibração", graphics = "Gráficos",
        on = "LIG.", off = "DESL.", high = "ALTO", low = "BAIXO",
        muteAllAudio = "Silenciar áudio", unmuteAllAudio = "Ativar áudio",
        miniMapPosition = "Posição minimapa", miniMapSize = "Tamanho minimapa", left = "Esq.", right = "Dir.",
        hudInterface = "Interface", overlay = "Sobreposição",
        floatingJoystick = "Joystick flutuante", fixedJoystick = "Joystick fixo",
        leftSideTouch = "Toque esquerdo", leftSideDesc = "Segure para acelerar\nToque duplo para avançar",
        rightSideJoystick = "Joystick direito", rightFixedDesc = "Fixo no canto inferior direito",
        rightFloatingDesc = "Aparece onde você tocar",
        selectLanguage = "Escolher idioma", privacyPolicy = "Privacidade", terms = "Termos",
        fighterAccount = "Conta", googleSignedInSub = "Conectado com Google",
        guestSub = "Entre com Google para proteger sua conta",
        googleAccountBadge = "CONTA GOOGLE", guestModeBadge = "CONVIDADO", guestFighter = "Convidado",
        levelProgress = "PROGRESSO", matches = "PARTIDAS", kills = "ABATES", fighterTag = "NOME",
        enterFighterName = "Digite seu nome", saveFighterTag = "Salvar nome",
        signInWithGoogle = "Entrar com Google", signingIn = "Entrando...",
        signOut = "Sair", currentlyGuest = "Modo convidado", close = "Fechar"
    )

    private val FR = AppStrings(
        languageName = "French",
        play = "Jouer", login = "Connexion", workshop = "Atelier", localMode = "Local", onlineMode = "En ligne",
        shop = "Boutique", leaderboard = "Classement", dailyRewards = "Récompenses", share = "Partager", settings = "Paramètres",
        playerName = "Pseudo", topPlayers = "Meilleurs joueurs", inArena = "dans l'arène",
        collectCoinsFormat = "Collecte %d pièces", defeatEnemySingular = "Battez 1 ennemi", defeatEnemiesFormat = "Battez %d ennemis",
        tabGeneral = "Général", tabArena = "Arène", tabControls = "Contrôles", tabLanguage = "Langue",
        music = "Musique", soundFx = "Effets", vibration = "Vibration", graphics = "Graphismes",
        on = "OUI", off = "NON", high = "HAUT", low = "BAS",
        muteAllAudio = "Couper le son", unmuteAllAudio = "Activer le son",
        miniMapPosition = "Position mini-carte", miniMapSize = "Taille mini-carte", left = "Gauche", right = "Droite",
        hudInterface = "Interface", overlay = "Calque",
        floatingJoystick = "Joystick flottant", fixedJoystick = "Joystick fixe",
        leftSideTouch = "Touche gauche", leftSideDesc = "Maintenir pour booster\nDouble-tap pour foncer",
        rightSideJoystick = "Joystick droit", rightFixedDesc = "Fixé en bas à droite",
        rightFloatingDesc = "Apparaît sous votre pouce",
        selectLanguage = "Choisir la langue", privacyPolicy = "Confidentialité", terms = "Conditions",
        fighterAccount = "Compte", googleSignedInSub = "Connecté via Google",
        guestSub = "Connectez-vous avec Google",
        googleAccountBadge = "COMPTE GOOGLE", guestModeBadge = "INVITÉ", guestFighter = "Invité",
        levelProgress = "PROGRESSION", matches = "MATCHS", kills = "KILLS", fighterTag = "PSEUDO",
        enterFighterName = "Entrez votre pseudo", saveFighterTag = "Enregistrer",
        signInWithGoogle = "Continuer avec Google", signingIn = "Connexion...",
        signOut = "Se déconnecter", currentlyGuest = "Mode invité actif", close = "Fermer"
    )

    private val DE = AppStrings(
        languageName = "German",
        play = "Spielen", login = "Login", workshop = "Werkstatt", localMode = "Lokal", onlineMode = "Online",
        shop = "Shop", leaderboard = "Rangliste", dailyRewards = "Täglich", share = "Teilen", settings = "Einstellungen",
        playerName = "Spielername", topPlayers = "Top-Spieler", inArena = "in der Arena",
        collectCoinsFormat = "Sammle %d Münzen", defeatEnemySingular = "Besiege 1 Gegner", defeatEnemiesFormat = "Besiege %d Gegner",
        tabGeneral = "Allgemein", tabArena = "Arena", tabControls = "Steuerung", tabLanguage = "Sprache",
        music = "Musik", soundFx = "Soundeffekte", vibration = "Vibration", graphics = "Grafik",
        on = "AN", off = "AUS", high = "HOCH", low = "NIEDRIG",
        muteAllAudio = "Ton aus", unmuteAllAudio = "Ton an",
        miniMapPosition = "Minimap-Position", miniMapSize = "Minimap-Größe", left = "Links", right = "Rechts",
        hudInterface = "HUD", overlay = "Overlay",
        floatingJoystick = "Flexibler Joystick", fixedJoystick = "Fester Joystick",
        leftSideTouch = "Linke Seite", leftSideDesc = "Halten für Boost\nDoppeltipp für Dash",
        rightSideJoystick = "Rechter Joystick", rightFixedDesc = "Unten rechts fixiert",
        rightFloatingDesc = "Erscheint beim Tippen",
        selectLanguage = "Sprache wählen", privacyPolicy = "Datenschutz", terms = "AGB",
        fighterAccount = "Konto", googleSignedInSub = "Mit Google angemeldet",
        guestSub = "Mit Google anmelden",
        googleAccountBadge = "GOOGLE-KONTO", guestModeBadge = "GASTMODUS", guestFighter = "Gast",
        levelProgress = "FORTSCHRITT", matches = "SPIELE", kills = "KILLS", fighterTag = "NAME",
        enterFighterName = "Name eingeben", saveFighterTag = "Speichern",
        signInWithGoogle = "Mit Google anmelden", signingIn = "Anmelden...",
        signOut = "Abmelden", currentlyGuest = "Gastmodus aktiv", close = "Schließen"
    )

    private val AR = AppStrings(
        languageName = "Arabic",
        play = "العب", login = "دخول", workshop = "الورشة", localMode = "محلي", onlineMode = "أونلاين",
        shop = "المتجر", leaderboard = "المتصدرون", dailyRewards = "مكافآت يومية", share = "مشاركة", settings = "الإعدادات",
        playerName = "اسم اللاعب", topPlayers = "أفضل اللاعبين", inArena = "في الساحة",
        collectCoinsFormat = "اجمع %d عملة", defeatEnemySingular = "اهزم عدواً واحداً", defeatEnemiesFormat = "اهزم %d أعداء",
        tabGeneral = "عام", tabArena = "الساحة", tabControls = "التحكم", tabLanguage = "اللغة",
        music = "الموسيقى", soundFx = "المؤثرات", vibration = "الاهتزاز", graphics = "الرسومات",
        on = "تشغيل", off = "إيقاف", high = "عالي", low = "منخفض",
        muteAllAudio = "كتم الصوت", unmuteAllAudio = "تشغيل الصوت",
        miniMapPosition = "مكان الخريطة", miniMapSize = "حجم الخريطة", left = "يسار", right = "يمين",
        hudInterface = "الواجهة", overlay = "تراكب",
        floatingJoystick = "عصا عائمة", fixedJoystick = "عصا ثابتة",
        leftSideTouch = "الجانب الأيسر", leftSideDesc = "اضغط للسرعة\nنقر مزدوج للاندفاع",
        rightSideJoystick = "الجانب الأيمن", rightFixedDesc = "ثابتة في الزاوية",
        rightFloatingDesc = "تظهر مكان اللمس",
        selectLanguage = "اختر اللغة", privacyPolicy = "الخصوصية", terms = "الشروط",
        fighterAccount = "الحساب", googleSignedInSub = "مسجل عبر Google",
        guestSub = "سجل الدخول عبر Google",
        googleAccountBadge = "حساب GOOGLE", guestModeBadge = "ضيف", guestFighter = "ضيف",
        levelProgress = "التقدم", matches = "المباريات", kills = "الانتصارات", fighterTag = "الاسم",
        enterFighterName = "أدخل اسمك", saveFighterTag = "حفظ الاسم",
        signInWithGoogle = "الدخول عبر Google", signingIn = "جاري الدخول...",
        signOut = "تسجيل الخروج", currentlyGuest = "وضع الضيف", close = "إغلاق"
    )

    private val RU = AppStrings(
        languageName = "Russian",
        play = "Играть", login = "Вход", workshop = "Мастерская", localMode = "Локально", onlineMode = "Онлайн",
        shop = "Магазин", leaderboard = "Рейтинг", dailyRewards = "Награды", share = "Поделиться", settings = "Настройки",
        playerName = "Имя игрока", topPlayers = "Топ игроков", inArena = "на арене",
        collectCoinsFormat = "Собери %d монет", defeatEnemySingular = "Победи 1 врага", defeatEnemiesFormat = "Победи %d врагов",
        tabGeneral = "Общие", tabArena = "Арена", tabControls = "Управление", tabLanguage = "Язык",
        music = "Музыка", soundFx = "Звуки", vibration = "Вибрация", graphics = "Графика",
        on = "ВКЛ", off = "ВЫКЛ", high = "ВЫС.", low = "НИЗК.",
        muteAllAudio = "Выключить звук", unmuteAllAudio = "Включить звук",
        miniMapPosition = "Позиция карты", miniMapSize = "Размер карты", left = "Слева", right = "Справа",
        hudInterface = "Интерфейс", overlay = "Оверлей",
        floatingJoystick = "Плавающий", fixedJoystick = "Фиксированный",
        leftSideTouch = "Левая зона", leftSideDesc = "Удерживайте для ускорения\nДвойной тап для рывка",
        rightSideJoystick = "Правый джойстик", rightFixedDesc = "Закреплён в углу",
        rightFloatingDesc = "Появляется под пальцем",
        selectLanguage = "Выбрать язык", privacyPolicy = "Конфиденциальность", terms = "Условия",
        fighterAccount = "Аккаунт", googleSignedInSub = "Вход через Google",
        guestSub = "Войдите через Google",
        googleAccountBadge = "GOOGLE АККАУНТ", guestModeBadge = "ГОСТЬ", guestFighter = "Гость",
        levelProgress = "ПРОГРЕСС", matches = "МАТЧИ", kills = "ПОБЕДЫ", fighterTag = "НИК",
        enterFighterName = "Введите имя", saveFighterTag = "Сохранить",
        signInWithGoogle = "Войти через Google", signingIn = "Вход...",
        signOut = "Выйти", currentlyGuest = "Гостевой режим", close = "Закрыть"
    )

    private val JA = AppStrings(
        languageName = "Japanese",
        play = "プレイ", login = "ログイン", workshop = "工房", localMode = "ローカル", onlineMode = "オンライン",
        shop = "ショップ", leaderboard = "ランキング", dailyRewards = "毎日報酬", share = "共有", settings = "設定",
        playerName = "プレイヤー名", topPlayers = "トッププレイヤー", inArena = "アリーナ内",
        collectCoinsFormat = "コインを%d枚集める", defeatEnemySingular = "敵を1体倒す", defeatEnemiesFormat = "敵を%d体倒す",
        tabGeneral = "一般", tabArena = "アリーナ", tabControls = "操作", tabLanguage = "言語",
        music = "BGM", soundFx = "効果音", vibration = "振動", graphics = "画質",
        on = "ON", off = "OFF", high = "高", low = "低",
        muteAllAudio = "すべて消音", unmuteAllAudio = "音を有効化",
        miniMapPosition = "ミニマップ位置", miniMapSize = "ミニマップサイズ", left = "左", right = "右",
        hudInterface = "HUD", overlay = "オーバーレイ",
        floatingJoystick = "フローティング", fixedJoystick = "固定",
        leftSideTouch = "左側タッチ", leftSideDesc = "長押しでブースト\nダブルタップでダッシュ",
        rightSideJoystick = "右側スティック", rightFixedDesc = "右下に固定",
        rightFloatingDesc = "タッチした位置に出現",
        selectLanguage = "言語を選択", privacyPolicy = "プライバシー", terms = "利用規約",
        fighterAccount = "アカウント", googleSignedInSub = "Googleでログイン済み",
        guestSub = "Googleでログイン",
        googleAccountBadge = "GOOGLE", guestModeBadge = "ゲスト", guestFighter = "ゲスト",
        levelProgress = "レベル", matches = "対戦数", kills = "撃破", fighterTag = "名前",
        enterFighterName = "名前を入力", saveFighterTag = "保存",
        signInWithGoogle = "Googleでログイン", signingIn = "ログイン中...",
        signOut = "ログアウト", currentlyGuest = "ゲストモード中", close = "閉じる"
    )

    private val KO = AppStrings(
        languageName = "Korean",
        play = "플레이", login = "로그인", workshop = "공방", localMode = "로컬", onlineMode = "온라인",
        shop = "상점", leaderboard = "순위", dailyRewards = "출석 보상", share = "공유", settings = "설정",
        playerName = "닉네임", topPlayers = "상위 플레이어", inArena = "아레나",
        collectCoinsFormat = "코인 %d개 수집", defeatEnemySingular = "적 1명 처치", defeatEnemiesFormat = "적 %d명 처치",
        tabGeneral = "일반", tabArena = "아레나", tabControls = "조작", tabLanguage = "언어",
        music = "음악", soundFx = "효과음", vibration = "진동", graphics = "그래픽",
        on = "켜짐", off = "꺼짐", high = "높음", low = "낮음",
        muteAllAudio = "소리 끄기", unmuteAllAudio = "소리 켜기",
        miniMapPosition = "미니맵 위치", miniMapSize = "미니맵 크기", left = "왼쪽", right = "오른쪽",
        hudInterface = "인터페이스", overlay = "오버레이",
        floatingJoystick = "유동 조이스틱", fixedJoystick = "고정 조이스틱",
        leftSideTouch = "왼쪽 터치", leftSideDesc = "길게 눌러 부스트\n두 번 탭하여 대시",
        rightSideJoystick = "오른쪽 조이스틱", rightFixedDesc = "우측 하단 고정",
        rightFloatingDesc = "터치한 곳에 생성",
        selectLanguage = "언어 선택", privacyPolicy = "개인정보처리방침", terms = "이용약관",
        fighterAccount = "계정", googleSignedInSub = "Google 로그인됨",
        guestSub = "Google로 로그인하세요",
        googleAccountBadge = "GOOGLE 계정", guestModeBadge = "게스트", guestFighter = "게스트",
        levelProgress = "레벨 진행", matches = "경기", kills = "처치", fighterTag = "이름",
        enterFighterName = "이름 입력", saveFighterTag = "저장",
        signInWithGoogle = "Google로 로그인", signingIn = "로그인 중...",
        signOut = "로그아웃", currentlyGuest = "게스트 모드", close = "닫기"
    )

    private val ZH = AppStrings(
        languageName = "Chinese",
        play = "开始", login = "登录", workshop = "工坊", localMode = "本地", onlineMode = "联机",
        shop = "商店", leaderboard = "排行榜", dailyRewards = "每日奖励", share = "分享", settings = "设置",
        playerName = "玩家名称", topPlayers = "排行榜", inArena = "竞技场",
        collectCoinsFormat = "收集 %d 金币", defeatEnemySingular = "击败 1 名敌人", defeatEnemiesFormat = "击败 %d 名敌人",
        tabGeneral = "常规", tabArena = "竞技场", tabControls = "操作", tabLanguage = "语言",
        music = "音乐", soundFx = "音效", vibration = "震动", graphics = "画质",
        on = "开", off = "关", high = "高", low = "低",
        muteAllAudio = "全部静音", unmuteAllAudio = "开启声音",
        miniMapPosition = "小地图位置", miniMapSize = "小地图大小", left = "左", right = "右",
        hudInterface = "界面", overlay = "覆盖层",
        floatingJoystick = "浮动摇杆", fixedJoystick = "固定摇杆",
        leftSideTouch = "左侧触控", leftSideDesc = "长按加速\n双击冲刺",
        rightSideJoystick = "右侧摇杆", rightFixedDesc = "固定在右下角",
        rightFloatingDesc = "随手指位置出现",
        selectLanguage = "选择语言", privacyPolicy = "隐私政策", terms = "条款",
        fighterAccount = "账号", googleSignedInSub = "已使用 Google 登录",
        guestSub = "使用 Google 登录保存账号",
        googleAccountBadge = "GOOGLE 账号", guestModeBadge = "游客", guestFighter = "游客",
        levelProgress = "等级进度", matches = "对局", kills = "击败", fighterTag = "昵称",
        enterFighterName = "输入昵称", saveFighterTag = "保存",
        signInWithGoogle = "Google 登录", signingIn = "登录中...",
        signOut = "退出登录", currentlyGuest = "当前为游客模式", close = "关闭"
    )

    private val ID = AppStrings(
        languageName = "Indonesian",
        play = "Main", login = "Masuk", workshop = "Bengkel", localMode = "Lokal", onlineMode = "Online",
        shop = "Toko", leaderboard = "Peringkat", dailyRewards = "Harian", share = "Bagikan", settings = "Pengaturan",
        playerName = "Nama Pemain", topPlayers = "Pemain teratas", inArena = "di arena",
        collectCoinsFormat = "Kumpulkan %d koin", defeatEnemySingular = "Kalahkan 1 musuh", defeatEnemiesFormat = "Kalahkan %d musuh",
        tabGeneral = "Umum", tabArena = "Arena", tabControls = "Kontrol", tabLanguage = "Bahasa",
        music = "Musik", soundFx = "Efek Suara", vibration = "Getar", graphics = "Grafis",
        on = "ON", off = "OFF", high = "TINGGI", low = "RENDAH",
        muteAllAudio = "Bisukan Audio", unmuteAllAudio = "Aktifkan Audio",
        miniMapPosition = "Posisi peta", miniMapSize = "Ukuran peta", left = "Kiri", right = "Kanan",
        hudInterface = "Antarmuka", overlay = "Overlay",
        floatingJoystick = "Joystick Melayang", fixedJoystick = "Joystick Tetap",
        leftSideTouch = "Sentuh Kiri", leftSideDesc = "Tahan untuk Boost\nKetuk dua kali untuk Dash",
        rightSideJoystick = "Joystick Kanan", rightFixedDesc = "Terkunci di kanan bawah",
        rightFloatingDesc = "Muncul di tempat sentuhan",
        selectLanguage = "Pilih Bahasa", privacyPolicy = "Privasi", terms = "Ketentuan",
        fighterAccount = "Akun", googleSignedInSub = "Masuk dengan Google",
        guestSub = "Masuk dengan Google",
        googleAccountBadge = "AKUN GOOGLE", guestModeBadge = "TAMU", guestFighter = "Tamu",
        levelProgress = "PROGRES", matches = "MAIN", kills = "KILL", fighterTag = "NAMA",
        enterFighterName = "Masukkan nama", saveFighterTag = "Simpan",
        signInWithGoogle = "Masuk dengan Google", signingIn = "Masuk...",
        signOut = "Keluar", currentlyGuest = "Mode Tamu", close = "Tutup"
    )

    private val TR = AppStrings(
        languageName = "Turkish",
        play = "Oyna", login = "Giriş", workshop = "Atölye", localMode = "Yerel", onlineMode = "Çevrimiçi",
        shop = "Mağaza", leaderboard = "Sıralama", dailyRewards = "Günlük", share = "Paylaş", settings = "Ayarlar",
        playerName = "Oyuncu Adı", topPlayers = "En iyi oyuncular", inArena = "arenada",
        collectCoinsFormat = "%d altın topla", defeatEnemySingular = "1 rakip yen", defeatEnemiesFormat = "%d rakip yen",
        tabGeneral = "Genel", tabArena = "Arena", tabControls = "Kontroller", tabLanguage = "Dil",
        music = "Müzik", soundFx = "Efektler", vibration = "Titreşim", graphics = "Grafik",
        on = "AÇIK", off = "KAP.", high = "YÜKSEK", low = "DÜŞÜK",
        muteAllAudio = "Sesi Kapat", unmuteAllAudio = "Sesi Aç",
        miniMapPosition = "Mini harita yeri", miniMapSize = "Mini harita boyutu", left = "Sol", right = "Sağ",
        hudInterface = "Arayüz", overlay = "Katman",
        floatingJoystick = "Serbest Joystick", fixedJoystick = "Sabit Joystick",
        leftSideTouch = "Sol Dokunuş", leftSideDesc = "Hız için basılı tut\nAtılma için çift dokun",
        rightSideJoystick = "Sağ Joystick", rightFixedDesc = "Sağ altta sabit",
        rightFloatingDesc = "Dokunduğun yerde çıkar",
        selectLanguage = "Dil Seç", privacyPolicy = "Gizlilik", terms = "Şartlar",
        fighterAccount = "Hesap", googleSignedInSub = "Google ile giriş yapıldı",
        guestSub = "Google ile giriş yap",
        googleAccountBadge = "GOOGLE HESABI", guestModeBadge = "MİSAFİR", guestFighter = "Misafir",
        levelProgress = "İLERLEME", matches = "MAÇ", kills = "SKOR", fighterTag = "AD",
        enterFighterName = "Adını yaz", saveFighterTag = "Kaydet",
        signInWithGoogle = "Google ile Giriş", signingIn = "Giriş yapılıyor...",
        signOut = "Çıkış Yap", currentlyGuest = "Misafir Modu", close = "Kapat"
    )

    private val VI = AppStrings(
        languageName = "Vietnamese",
        play = "Chơi", login = "Đăng nhập", workshop = "Xưởng", localMode = "Nội bộ", onlineMode = "Trực tuyến",
        shop = "Cửa hàng", leaderboard = "Bảng xếp hạng", dailyRewards = "Quà ngày", share = "Chia sẻ", settings = "Cài đặt",
        playerName = "Tên người chơi", topPlayers = "Top người chơi", inArena = "trong đấu trường",
        collectCoinsFormat = "Thu thập %d xu", defeatEnemySingular = "Hạ 1 đối thủ", defeatEnemiesFormat = "Hạ %d đối thủ",
        tabGeneral = "Chung", tabArena = "Đấu trường", tabControls = "Điều khiển", tabLanguage = "Ngôn ngữ",
        music = "Nhạc", soundFx = "Âm thanh", vibration = "Rung", graphics = "Đồ họa",
        on = "BẬT", off = "TẮT", high = "CAO", low = "THẤP",
        muteAllAudio = "Tắt âm thanh", unmuteAllAudio = "Bật âm thanh",
        miniMapPosition = "Vị trí bản đồ", miniMapSize = "Cỡ bản đồ", left = "Trái", right = "Phải",
        hudInterface = "Giao diện", overlay = "Lớp phủ",
        floatingJoystick = "Cần nổi", fixedJoystick = "Cần cố định",
        leftSideTouch = "Chạm trái", leftSideDesc = "Giữ để tăng tốc\nChạm đúp để lướt",
        rightSideJoystick = "Cần phải", rightFixedDesc = "Cố định góc dưới phải",
        rightFloatingDesc = "Hiện nơi bạn chạm",
        selectLanguage = "Chọn ngôn ngữ", privacyPolicy = "Bảo mật", terms = "Điều khoản",
        fighterAccount = "Tài khoản", googleSignedInSub = "Đã đăng nhập Google",
        guestSub = "Đăng nhập bằng Google",
        googleAccountBadge = "GOOGLE", guestModeBadge = "KHÁCH", guestFighter = "Khách",
        levelProgress = "TIẾN ĐỘ", matches = "TRẬN", kills = "HẠ GỤC", fighterTag = "TÊN",
        enterFighterName = "Nhập tên", saveFighterTag = "Lưu",
        signInWithGoogle = "Đăng nhập Google", signingIn = "Đang vào...",
        signOut = "Đăng xuất", currentlyGuest = "Chế độ khách", close = "Đóng"
    )

    private val TH = AppStrings(
        languageName = "Thai",
        play = "เล่น", login = "เข้าสู่ระบบ", workshop = "เวิร์กช็อป", localMode = "โลคัล", onlineMode = "ออนไลน์",
        shop = "ร้านค้า", leaderboard = "อันดับ", dailyRewards = "รายวัน", share = "แชร์", settings = "ตั้งค่า",
        playerName = "ชื่อผู้เล่น", topPlayers = "ผู้เล่นยอดเยี่ยม", inArena = "ในสนาม",
        collectCoinsFormat = "เก็บ %d เหรียญ", defeatEnemySingular = "กำจัด 1 ศัตรู", defeatEnemiesFormat = "กำจัด %d ศัตรู",
        tabGeneral = "ทั่วไป", tabArena = "สนาม", tabControls = "ควบคุม", tabLanguage = "ภาษา",
        music = "เพลง", soundFx = "เสียง", vibration = "สั่น", graphics = "กราฟิก",
        on = "เปิด", off = "ปิด", high = "สูง", low = "ต่ำ",
        muteAllAudio = "ปิดเสียงทั้งหมด", unmuteAllAudio = "เปิดเสียงทั้งหมด",
        miniMapPosition = "ตำแหน่งแผนที่", miniMapSize = "ขนาดแผนที่", left = "ซ้าย", right = "ขวา",
        hudInterface = "อินเทอร์เฟซ", overlay = "โอเวอร์เลย์",
        floatingJoystick = "จอยลอย", fixedJoystick = "จอยคงที่",
        leftSideTouch = "สัมผัสซ้าย", leftSideDesc = "กดค้างเพื่อเร่งความเร็ว\nแตะสองครั้งเพื่อพุ่ง",
        rightSideJoystick = "จอยขวา", rightFixedDesc = "ล็อกมุมขวาล่าง",
        rightFloatingDesc = "แสดงตรงที่แตะ",
        selectLanguage = "เลือกภาษา", privacyPolicy = "ความเป็นส่วนตัว", terms = "เงื่อนไข",
        fighterAccount = "บัญชี", googleSignedInSub = "เข้าสู่ระบบด้วย Google",
        guestSub = "เข้าสู่ระบบด้วย Google",
        googleAccountBadge = "บัญชี GOOGLE", guestModeBadge = "ผู้เยี่ยมชม", guestFighter = "ผู้เยี่ยมชม",
        levelProgress = "ความคืบหน้า", matches = "แมตช์", kills = "สังหาร", fighterTag = "ชื่อ",
        enterFighterName = "ใส่ชื่อของคุณ", saveFighterTag = "บันทึก",
        signInWithGoogle = "เข้าสู่ระบบด้วย Google", signingIn = "กำลังเข้า...",
        signOut = "ออกจากระบบ", currentlyGuest = "โหมดผู้เยี่ยมชม", close = "ปิด"
    )

    private val IT = AppStrings(
        languageName = "Italian",
        play = "Gioca", login = "Accedi", workshop = "Officina", localMode = "Locale", onlineMode = "Online",
        shop = "Negozio", leaderboard = "Classifica", dailyRewards = "Premi", share = "Condividi", settings = "Impostazioni",
        playerName = "Nome", topPlayers = "Migliori giocatori", inArena = "nell'arena",
        collectCoinsFormat = "Raccogli %d monete", defeatEnemySingular = "Sconfiggi 1 nemico", defeatEnemiesFormat = "Sconfiggi %d nemici",
        tabGeneral = "Generale", tabArena = "Arena", tabControls = "Comandi", tabLanguage = "Lingua",
        music = "Musica", soundFx = "Effetti", vibration = "Vibrazione", graphics = "Grafica",
        on = "ON", off = "OFF", high = "ALTA", low = "BASSA",
        muteAllAudio = "Disattiva audio", unmuteAllAudio = "Attiva audio",
        miniMapPosition = "Posizione mappa", miniMapSize = "Grandezza mappa", left = "Sin.", right = "Des.",
        hudInterface = "Interfaccia", overlay = "Overlay",
        floatingJoystick = "Joystick mobile", fixedJoystick = "Joystick fisso",
        leftSideTouch = "Tocco sinistro", leftSideDesc = "Tieni premuto per boost\nDoppio tocco per scatto",
        rightSideJoystick = "Joystick destro", rightFixedDesc = "Fisso in basso a destra",
        rightFloatingDesc = "Appare dove tocchi",
        selectLanguage = "Scegli lingua", privacyPolicy = "Privacy", terms = "Termini",
        fighterAccount = "Account", googleSignedInSub = "Connesso con Google",
        guestSub = "Accedi con Google",
        googleAccountBadge = "ACCOUNT GOOGLE", guestModeBadge = "OSPITE", guestFighter = "Ospite",
        levelProgress = "PROGRESSO", matches = "PARTITE", kills = "KILL", fighterTag = "NOME",
        enterFighterName = "Inserisci nome", saveFighterTag = "Salva",
        signInWithGoogle = "Accedi con Google", signingIn = "Accesso...",
        signOut = "Esci", currentlyGuest = "Modalità ospite", close = "Chiudi"
    )

    private val PL = AppStrings(
        languageName = "Polish",
        play = "Graj", login = "Zaloguj", workshop = "Warsztat", localMode = "Lokalny", onlineMode = "Online",
        shop = "Sklep", leaderboard = "Ranking", dailyRewards = "Nagrody", share = "Udostępnij", settings = "Ustawienia",
        playerName = "Nick", topPlayers = "Najlepsi gracze", inArena = "na arenie",
        collectCoinsFormat = "Zbierz %d monet", defeatEnemySingular = "Pokonaj 1 wroga", defeatEnemiesFormat = "Pokonaj %d wrogów",
        tabGeneral = "Ogólne", tabArena = "Arena", tabControls = "Sterowanie", tabLanguage = "Język",
        music = "Muzyka", soundFx = "Dźwięki", vibration = "Wibracje", graphics = "Grafika",
        on = "WŁ", off = "WYŁ", high = "WYS.", low = "NIS.",
        muteAllAudio = "Wycisz wszystko", unmuteAllAudio = "Włącz dźwięk",
        miniMapPosition = "Pozycja minimapy", miniMapSize = "Rozmiar minimapy", left = "Lewo", right = "Prawo",
        hudInterface = "Interfejs", overlay = "Nakładka",
        floatingJoystick = "Ruchomy joystick", fixedJoystick = "Stały joystick",
        leftSideTouch = "Lewa strona", leftSideDesc = "Przytrzymaj: boost\nPodwójne kliknięcie: dash",
        rightSideJoystick = "Prawy joystick", rightFixedDesc = "Zablokowany w rogu",
        rightFloatingDesc = "Pojawia się pod palcem",
        selectLanguage = "Wybierz język", privacyPolicy = "Prywatność", terms = "Zasady",
        fighterAccount = "Konto", googleSignedInSub = "Zalogowano przez Google",
        guestSub = "Zaloguj się przez Google",
        googleAccountBadge = "KONTO GOOGLE", guestModeBadge = "GOŚĆ", guestFighter = "Gość",
        levelProgress = "POSTĘP", matches = "MECZE", kills = "ZABÓJSTWA", fighterTag = "NAZWA",
        enterFighterName = "Wpisz nazwę", saveFighterTag = "Zapisz",
        signInWithGoogle = "Zaloguj przez Google", signingIn = "Logowanie...",
        signOut = "Wyloguj", currentlyGuest = "Tryb gościa", close = "Zamknij"
    )

    private val NL = AppStrings(
        languageName = "Dutch",
        play = "Spelen", login = "Inloggen", workshop = "Werkplaats", localMode = "Lokaal", onlineMode = "Online",
        shop = "Winkel", leaderboard = "Ranglijst", dailyRewards = "Dagelijks", share = "Delen", settings = "Instellingen",
        playerName = "Naam", topPlayers = "Topspelers", inArena = "in de arena",
        collectCoinsFormat = "Verzamel %d munten", defeatEnemySingular = "Versla 1 vijand", defeatEnemiesFormat = "Versla %d vijanden",
        tabGeneral = "Algemeen", tabArena = "Arena", tabControls = "Besturing", tabLanguage = "Taal",
        music = "Muziek", soundFx = "Geluid", vibration = "Trillen", graphics = "Grafisch",
        on = "AAN", off = "UIT", high = "HOOG", low = "LAAG",
        muteAllAudio = "Dempen", unmuteAllAudio = "Geluid aan",
        miniMapPosition = "Minimap positie", miniMapSize = "Minimap grootte", left = "Links", right = "Rechts",
        hudInterface = "Interface", overlay = "Overlay",
        floatingJoystick = "Zwevende joystick", fixedJoystick = "Vaste joystick",
        selectLanguage = "Kies taal", privacyPolicy = "Privacy", terms = "Voorwaarden",
        fighterAccount = "Account", googleSignedInSub = "Ingelogd met Google",
        signInWithGoogle = "Inloggen met Google", signOut = "Uitloggen", close = "Sluiten"
    )

    private val BN = AppStrings(
        languageName = "Bengali",
        play = "খেলুন", login = "লগইন", workshop = "ওয়ার্কশপ", localMode = "লোকাল", onlineMode = "অনলাইন",
        shop = "দোকান", leaderboard = "লিডারবোর্ড", dailyRewards = "দৈনিক পুরস্কার", share = "শেয়ার", settings = "সেটিংস",
        playerName = "খেলোয়াড়ের নাম", topPlayers = "সেরা খেলোয়াড়", inArena = "অ্যারেনায়",
        tabGeneral = "সাধারণ", tabArena = "অ্যারেনা", tabControls = "কন্ট্রোল", tabLanguage = "ভাষা",
        music = "মিউজিক", soundFx = "সাউন্ড", vibration = "ভাইব্রেশন", graphics = "গ্রাফিক্স",
        on = "চালু", off = "বন্ধ", selectLanguage = "ভাষা নির্বাচন করুন",
        privacyPolicy = "গোপনীয়তা নীতি", terms = "শর্তাবলি",
        fighterAccount = "অ্যাকাউন্ট", signInWithGoogle = "Google দিয়ে সাইন ইন", signOut = "সাইন আউট", close = "বন্ধ করুন"
    )

    private val UR = AppStrings(
        languageName = "Urdu",
        play = "کھیلیں", login = "لاگ ان", workshop = "ورکشاپ", localMode = "لوکل", onlineMode = "آن لائن",
        shop = "دکان", leaderboard = "لیڈر بورڈ", dailyRewards = "روزانہ انعام", share = "شیئر", settings = "سیٹنگز",
        playerName = "کھلاڑی کا نام", topPlayers = "بہترین کھلاڑی", inArena = "میدان میں",
        tabGeneral = "عمومی", tabArena = "میدان", tabControls = "کنٹرولز", tabLanguage = "زبان",
        music = "موسیقی", soundFx = "آواز", vibration = "وائبریشن", graphics = "گرافکس",
        on = "آن", off = "آف", selectLanguage = "زبان منتخب کریں",
        privacyPolicy = "پرائیویسی", terms = "شرائط",
        fighterAccount = "اکاؤنٹ", signInWithGoogle = "Google سے سائن ان", signOut = "سائن آؤٹ", close = "بند کریں"
    )

    private val TA = AppStrings(
        languageName = "Tamil",
        play = "விளையாடு", login = "உள்நுழை", workshop = "பட்டறை", localMode = "உள்ளூர்", onlineMode = "ஆன்லைன்",
        shop = "கடை", leaderboard = "தரவரிசை", dailyRewards = "தினசரி", share = "பகிர்", settings = "அமைப்புகள்",
        playerName = "பெயர்", tabGeneral = "பொது", tabArena = "அரங்கம்", tabControls = "கட்டுப்பாடு", tabLanguage = "மொழி",
        music = "இசை", soundFx = "ஒலி", vibration = "அதிர்வு", graphics = "கிராபிக்ஸ்",
        selectLanguage = "மொழியை தேர்ந்தெடு", privacyPolicy = "தனியுரிமை", terms = "விதிகள்",
        signInWithGoogle = "Google உள்நுழைவு", signOut = "வெளியேறு", close = "மூடு"
    )

    private val TE = AppStrings(
        languageName = "Telugu",
        play = "ఆడండి", login = "లాగిన్", workshop = "వర్క్‌షాప్", localMode = "లోకల్", onlineMode = "ఆన్‌లైన్",
        shop = "షాప్", leaderboard = "లీడర్‌బోర్డ్", dailyRewards = "రోజువారీ", share = "షేర్", settings = "సెట్టింగ్‌లు",
        playerName = "పేరు", tabGeneral = "సాధారణం", tabArena = "అరీనా", tabControls = "కంట్రోల్స్", tabLanguage = "భాష",
        music = "సంగీతం", soundFx = "సౌండ్", vibration = "వైబ్రేషన్", graphics = "గ్రాఫిక్స్",
        selectLanguage = "భాష ఎంచుకోండి", privacyPolicy = "గోప్యత", terms = "నిబంధనలు",
        signInWithGoogle = "Google సైన్ ఇన్", signOut = "సైన్ అవుట్", close = "మూసివేయి"
    )

    private val TL = AppStrings(
        languageName = "Filipino",
        play = "Laro", login = "Login", workshop = "Workshop", localMode = "Lokal", onlineMode = "Online",
        shop = "Tindahan", leaderboard = "Ranking", dailyRewards = "Araw-araw", share = "Ibahagi", settings = "Settings",
        playerName = "Pangalan", tabGeneral = "Pangkalahatan", tabArena = "Arena", tabControls = "Kontrol", tabLanguage = "Wika",
        music = "Musika", soundFx = "Tunog", vibration = "Vibration", graphics = "Graphics",
        selectLanguage = "Pumili ng Wika", privacyPolicy = "Privacy", terms = "Mga Tuntunin",
        signInWithGoogle = "Mag-sign in sa Google", signOut = "Mag-sign out", close = "Isara"
    )

    private val MS = AppStrings(
        languageName = "Malay",
        play = "Main", login = "Log Masuk", workshop = "Bengkel", localMode = "Tempatan", onlineMode = "Dalam Talian",
        shop = "Kedai", leaderboard = "Carta", dailyRewards = "Harian", share = "Kongsi", settings = "Tetapan",
        playerName = "Nama Pemain", tabGeneral = "Umum", tabArena = "Arena", tabControls = "Kawalan", tabLanguage = "Bahasa",
        music = "Muzik", soundFx = "Kesan Bunyi", vibration = "Getaran", graphics = "Grafik",
        selectLanguage = "Pilih Bahasa", privacyPolicy = "Privasi", terms = "Terma",
        signInWithGoogle = "Log masuk Google", signOut = "Log keluar", close = "Tutup"
    )

    private val FA = AppStrings(
        languageName = "Persian",
        play = "شروع", login = "ورود", workshop = "کارگاه", localMode = "محلی", onlineMode = "آنلاین",
        shop = "فروشگاه", leaderboard = "جدول", dailyRewards = "روزانه", share = "اشتراک", settings = "تنظیمات",
        playerName = "نام بازیکن", tabGeneral = "عمومی", tabArena = "میدان", tabControls = "کنترل", tabLanguage = "زبان",
        music = "موسیقی", soundFx = "صدا", vibration = "لرزش", graphics = "گرافیک",
        selectLanguage = "انتخاب زبان", privacyPolicy = "حریم خصوصی", terms = "قوانین",
        signInWithGoogle = "ورود با Google", signOut = "خروج", close = "بستن"
    )

    private val UK = AppStrings(
        languageName = "Ukrainian",
        play = "Грати", login = "Вхід", workshop = "Майстерня", localMode = "Локально", onlineMode = "Онлайн",
        shop = "Магазин", leaderboard = "Рейтинг", dailyRewards = "Нагороди", share = "Поділитися", settings = "Налаштування",
        playerName = "Ім'я", tabGeneral = "Загальні", tabArena = "Арена", tabControls = "Керування", tabLanguage = "Мова",
        music = "Музика", soundFx = "Звуки", vibration = "Вібрація", graphics = "Графіка",
        selectLanguage = "Обрати мову", privacyPolicy = "Конфіденційність", terms = "Умови",
        signInWithGoogle = "Увійти через Google", signOut = "Вийти", close = "Закрити"
    )

    private val SV = AppStrings(
        languageName = "Swedish",
        play = "Spela", login = "Logga in", workshop = "Verkstad", localMode = "Lokal", onlineMode = "Online",
        shop = "Butik", leaderboard = "Topplista", dailyRewards = "Dagliga", share = "Dela", settings = "Inställningar",
        playerName = "Namn", tabGeneral = "Allmänt", tabArena = "Arena", tabControls = "Kontroller", tabLanguage = "Språk",
        music = "Musik", soundFx = "Ljud", vibration = "Vibration", graphics = "Grafik",
        selectLanguage = "Välj språk", privacyPolicy = "Integritet", terms = "Villkor",
        signInWithGoogle = "Logga in med Google", signOut = "Logga ut", close = "Stäng"
    )

    private val EL = AppStrings(
        languageName = "Greek",
        play = "Παίξε", login = "Είσοδος", workshop = "Εργαστήρι", localMode = "Τοπικό", onlineMode = "Online",
        shop = "Κατάστημα", leaderboard = "Κατάταξη", dailyRewards = "Ημερήσια", share = "Κοινοποίηση", settings = "Ρυθμίσεις",
        playerName = "Όνομα", tabGeneral = "Γενικά", tabArena = "Αρένα", tabControls = "Χειρισμός", tabLanguage = "Γλώσσα",
        music = "Μουσική", soundFx = "Ήχοι", vibration = "Δόνηση", graphics = "Γραφικά",
        selectLanguage = "Επιλογή γλώσσας", privacyPolicy = "Απόρρητο", terms = "Όροι",
        signInWithGoogle = "Σύνδεση με Google", signOut = "Αποσύνδεση", close = "Κλείσιμο"
    )

    fun forLanguage(language: String): AppStrings = when (language) {
        "Hindi" -> HI
        "Spanish" -> ES
        "Portuguese" -> PT
        "French" -> FR
        "German" -> DE
        "Arabic" -> AR
        "Russian" -> RU
        "Japanese" -> JA
        "Korean" -> KO
        "Chinese" -> ZH
        "Indonesian" -> ID
        "Turkish" -> TR
        "Vietnamese" -> VI
        "Thai" -> TH
        "Italian" -> IT
        "Polish" -> PL
        "Dutch" -> NL
        "Bengali" -> BN
        "Urdu" -> UR
        "Tamil" -> TA
        "Telugu" -> TE
        "Filipino" -> TL
        "Malay" -> MS
        "Persian" -> FA
        "Ukrainian" -> UK
        "Swedish" -> SV
        "Greek" -> EL
        else -> EN
    }
}
