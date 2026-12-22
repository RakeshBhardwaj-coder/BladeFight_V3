package com.example.model

data class SheetSpec(
    val key: String,
    val label: String,
    val width: Int,
    val height: Int,
    val cols: Int,
    val rows: Int,
    val count: Int,
    val assetPath: String
)

data class FaceShapeMeta(
    val name: String,
    val eyeY: Float = 0f,
    val mouthY: Float = 0f,
    val eyeScale: Float = 1f,
    val mouthScale: Float = 1f
)

data class CustomFaceConfig(
    val enabled: Boolean = false,
    val faceIndex: Int = 0,
    val eyeIndex: Int = 11,
    val mouthIndex: Int = 0,
    val eyeScale: Float = 1.0f,
    val eyeY: Float = 0f,
    val mouthScale: Float = 1.0f,
    val mouthY: Float = 0f,
    val faceTint: String = "none"
)

data class FaceTintOption(
    val id: String,
    val label: String,
    val colorHex: Long?
)

data class ExclusiveFaceDef(
    val index: Int,
    val streakDay: Int,
    val name: String,
    val assetPath: String
)

object FaceCustomizerCatalog {
    val FACE_SHEET_SPEC = SheetSpec("faces", "Face Base Shapes", 1536, 1024, 7, 5, 35, "customizer/face_base_shapes.svg")
    val EYE_SHEET_SPEC = SheetSpec("eyes", "Eye Expressions", 702, 468, 5, 4, 20, "customizer/eye_expressions.svg")
    val MOUTH_SHEET_SPEC = SheetSpec("mouths", "Mouth Expressions", 483, 322, 5, 5, 25, "customizer/mouth_expressions.svg")

    val EXCLUSIVE_FACES = listOf(
        ExclusiveFaceDef(35, 3, "Timber Titan", "customizer/exclusive_face_day3_wood.png"),
        ExclusiveFaceDef(36, 5, "Emerald Reptile", "customizer/exclusive_face_day5_reptile.png"),
        ExclusiveFaceDef(37, 7, "White Lion Boss", "customizer/exclusive_face_day7_lion.png")
    )

    val TOTAL_FACE_COUNT = FACE_SHEET_SPEC.count + EXCLUSIVE_FACES.size

    fun getExclusiveFace(index: Int): ExclusiveFaceDef? = EXCLUSIVE_FACES.find { it.index == index }
    fun isExclusiveFace(index: Int): Boolean = getExclusiveFace(index) != null

    val FACE_SHAPES_META = listOf(
        FaceShapeMeta("Circle"),
        FaceShapeMeta("Oval"),
        FaceShapeMeta("Rounded Square"),
        FaceShapeMeta("Squircle"),
        FaceShapeMeta("Bean"),
        FaceShapeMeta("Egg"),
        FaceShapeMeta("Heart", -0.02f, -0.02f, 0.90f, 0.85f),
        FaceShapeMeta("Star", 0f, 0f, 0.78f, 0.78f),
        FaceShapeMeta("Cloud", 0f, 0f, 0.86f, 0.86f),
        FaceShapeMeta("Fluffy", 0f, 0f, 0.84f, 0.84f),
        FaceShapeMeta("Pentagon", 0f, 0f, 0.88f, 0.86f),
        FaceShapeMeta("Hexagon", 0f, 0f, 0.88f, 0.86f),
        FaceShapeMeta("Octagon", 0f, 0f, 0.90f, 0.88f),
        FaceShapeMeta("Shield", -0.04f, -0.03f, 0.86f, 0.84f),
        FaceShapeMeta("Mouse", 0.04f, 0.04f, 0.92f, 0.90f),
        FaceShapeMeta("Cat", 0.05f, 0.05f, 0.92f, 0.90f),
        FaceShapeMeta("Fox", 0.04f, 0.04f, 0.88f, 0.85f),
        FaceShapeMeta("Bunny", 0.09f, 0.08f, 0.84f, 0.82f),
        FaceShapeMeta("Panda", 0.04f, 0.04f, 0.92f, 0.90f),
        FaceShapeMeta("Puppy", 0.03f, 0.04f, 0.86f, 0.86f),
        FaceShapeMeta("Piggy", 0.04f, 0.04f, 0.92f, 0.90f),
        FaceShapeMeta("Cow", 0.05f, 0.05f, 0.88f, 0.88f),
        FaceShapeMeta("Tiger", 0.04f, 0.05f, 0.86f, 0.86f),
        FaceShapeMeta("Lion", 0.03f, 0.04f, 0.76f, 0.76f),
        FaceShapeMeta("Monkey", 0.04f, 0.05f, 0.78f, 0.78f),
        FaceShapeMeta("Wolf", 0.06f, 0.06f, 0.84f, 0.82f),
        FaceShapeMeta("Chick", 0.05f, 0.05f, 0.88f, 0.86f),
        FaceShapeMeta("Penguin", 0.05f, 0.05f, 0.86f, 0.86f),
        FaceShapeMeta("Alien", 0.06f, 0.05f, 0.86f, 0.84f),
        FaceShapeMeta("Blue Horn", 0.05f, 0.06f, 0.82f, 0.80f),
        FaceShapeMeta("Fuzz Beast", 0.05f, 0.06f, 0.78f, 0.78f),
        FaceShapeMeta("Slime Drop", 0.08f, 0.07f, 0.88f, 0.86f),
        FaceShapeMeta("Robo Helm", 0.06f, 0.06f, 0.78f, 0.76f),
        FaceShapeMeta("Hood Mage", 0.06f, 0.06f, 0.76f, 0.76f),
        FaceShapeMeta("Royal King", 0.08f, 0.07f, 0.88f, 0.86f)
    )

    val FACE_TINT_OPTIONS = listOf(
        FaceTintOption("none", "Original", null),
        FaceTintOption("yellow", "Yellow", 0xFFFDE047),
        FaceTintOption("amber", "Amber", 0xFFF59E0B),
        FaceTintOption("crimson", "Crimson", 0xFFEF4444),
        FaceTintOption("emerald", "Emerald", 0xFF10B981),
        FaceTintOption("sky", "Sky", 0xFF38BDF8),
        FaceTintOption("violet", "Violet", 0xFFA855F7),
        FaceTintOption("rose", "Rose", 0xFFF43F5E),
        FaceTintOption("gold", "Gold", 0xFFFACC15)
    )

    val STARTER_UNLOCKED_FACES = setOf(0)
    val STARTER_UNLOCKED_EYES = setOf(11)
    val STARTER_UNLOCKED_EMOJIS = setOf(0)
    const val RANDOM_FACE_COIN_COST = 150

    val FACE_COIN_PRICES = listOf(
        0, 80, 130, 190, 260, 340, 440,
        560, 700, 860, 1050, 1280, 1550, 1850,
        2200, 2600, 3050, 3550, 4100, 4700, 5350,
        6100, 6900, 7800, 8800, 9900, 11200, 12600,
        14200, 16000, 18000, 20500, 23500, 27000, 32000
    )

    val EYE_COIN_PRICES = listOf(
        100, 160, 230, 320, 430,
        560, 720, 920, 1150, 1450,
        1800, 0, 2250, 2800, 3450,
        4200, 5100, 6200, 7500, 9200
    )

    val EMOJI_COIN_PRICES = listOf(
        0, 90, 150, 220, 300,
        400, 520, 660, 830, 1030,
        1260, 1530, 1850, 2220, 2650,
        3150, 3720, 4380, 5150, 6050,
        7100, 8300, 9700, 11400, 13500
    )

    fun getFaceCoinPrice(faceIndex: Int): Int {
        if (isExclusiveFace(faceIndex)) return 0
        val idx = faceIndex.coerceIn(0, FACE_SHEET_SPEC.count - 1)
        if (idx in STARTER_UNLOCKED_FACES) return 0
        return FACE_COIN_PRICES.getOrElse(idx) { 50 + idx * 25 }
    }

    fun getEyeCoinPrice(eyeIndex: Int): Int {
        val idx = eyeIndex.coerceIn(0, EYE_SHEET_SPEC.count - 1)
        if (idx in STARTER_UNLOCKED_EYES) return 0
        return EYE_COIN_PRICES.getOrElse(idx) { 60 + idx * 20 }
    }

    fun getEmojiCoinPrice(emojiIndex: Int): Int {
        val idx = emojiIndex.coerceIn(0, MOUTH_SHEET_SPEC.count - 1)
        if (idx in STARTER_UNLOCKED_EMOJIS) return 0
        return EMOJI_COIN_PRICES.getOrElse(idx) { 40 + idx * 20 }
    }

    fun detectTintForFaceIndex(faceIndex: Int): String = when {
        isExclusiveFace(faceIndex) -> "none"
        faceIndex in setOf(0, 1, 2, 3, 26) -> "yellow"
        faceIndex in setOf(6, 15, 16) -> "amber"
        faceIndex in setOf(22, 23) -> "crimson"
        faceIndex in setOf(28, 31) -> "emerald"
        faceIndex in setOf(8, 27, 29, 32) -> "sky"
        faceIndex in setOf(30, 33) -> "violet"
        faceIndex in setOf(17, 20) -> "rose"
        faceIndex in setOf(7, 34) -> "gold"
        else -> "sky"
    }
}
