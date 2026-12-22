package me.blog.korn123.easydiary.helper

import android.content.Context
import me.blog.korn123.easydiary.R

/**
 * The built-in symbols only `gmsProd` and `lab` offer: Emotion, Daily, Food, Leisure, Landscape, Symbol and Flag
 * (issue #514).
 *
 * Their labels are string resources in the `gmsProd` `strings.xml` of every locale rather than entries of the old
 * `arrays_symbol.xml` files that Phases 1 to 4 removed, so the picker, the statistics, the PDF export and the filter
 * picker show the same localized names from one source. The other flavors do not ship these categories, which is why
 * the resources stay out of `main`.
 *
 * An item is written as `sequence|description`, the form [me.blog.korn123.easydiary.domain.model.DiarySymbol] splits.
 * The numbers are what a diary stores, so they are fixed here and only the text after the separator changes with the
 * locale. The order is the order of the grids the picker showed before the labels moved out of the arrays.
 *
 * Eleven entries have no label in every locale (`116`, `117`, `90`, `91`, `258`, `259`, `261`, `263`, `265`, `269`
 * and `276`); they keep an empty description, the way the arrays held them.
 */
object GmsProdSymbolItems {
    /** The array name the Emotion tab used before its labels moved to the `gmsProd` `strings.xml`. */
    const val EMOTION_ARRAY = "emotion_item_array"

    /** The array name the Daily tab used before its labels moved to the `gmsProd` `strings.xml`. */
    const val DAILY_ARRAY = "daily_item_array"

    /** The array name the Food tab used before its labels moved to the `gmsProd` `strings.xml`. */
    const val FOOD_ARRAY = "food_item_array"

    /** The array name the Leisure tab used before its labels moved to the `gmsProd` `strings.xml`. */
    const val LEISURE_ARRAY = "leisure_item_array"

    /** The array name the Landscape tab used before its labels moved to the `gmsProd` `strings.xml`. */
    const val LANDSCAPE_ARRAY = "landscape_item_array"

    /** The array name the Symbol tab used before its labels moved to the `gmsProd` `strings.xml`. */
    const val SYMBOL_ARRAY = "symbol_item_array"

    /** The array name the Flag tab used before its labels moved to the `gmsProd` `strings.xml`. */
    const val FLAG_ARRAY = "flag_item_array"

    private val emotionLabels: List<Pair<Int, Int?>> =
        listOf(
            EMOTION_SAD_1 to R.string.symbol_emotion_139,
            EMOTION_CRY to R.string.symbol_emotion_128,
            EMOTION_HAPPY_2 to R.string.symbol_emotion_129,
            EMOTION_LOVE to R.string.symbol_emotion_130,
            EMOTION_HAPPY_3 to R.string.symbol_emotion_131,
            EMOTION_SLEEP to R.string.symbol_emotion_132,
            EMOTION_SMILE to R.string.symbol_emotion_133,
            EMOTION_SUFFER to R.string.symbol_emotion_134,
            EMOTION_EXCUSE to R.string.symbol_emotion_135,
            EMOTION_HAPPY_4 to R.string.symbol_emotion_136,
            EMOTION_HARMFUL to R.string.symbol_emotion_137,
            EMOTION_INCOMPREHENSION to R.string.symbol_emotion_138,
            EMOTION_SMILE2 to R.string.symbol_emotion_144,
            EMOTION_AMAZE to R.string.symbol_emotion_145,
            EMOTION_DELIGHT to R.string.symbol_emotion_146,
            EMOTION_EMBARRASSED2 to R.string.symbol_emotion_147,
            EMOTION_FRUSTRATED to R.string.symbol_emotion_148,
            EMOTION_CRAZY to R.string.symbol_emotion_149,
            EMOTION_TIRED to R.string.symbol_emotion_150,
            EMOTION_FEAR to R.string.symbol_emotion_151,
            EMOTION_IDEA to R.string.symbol_emotion_140,
            EMOTION_CONFUSION to R.string.symbol_emotion_141,
            EMOTION_MEMORY to R.string.symbol_emotion_142,
            EMOTION_OBSERVATION to R.string.symbol_emotion_143,
            DAILY_LIKE to R.string.symbol_emotion_49,
            EMOTION_HAPPY to R.string.symbol_emotion_100,
            EMOTION_HAPPY_1 to R.string.symbol_emotion_122,
            EMOTION_TONGUE to R.string.symbol_emotion_104,
            EMOTION_TONGUE_1 to R.string.symbol_emotion_125,
            EMOTION_WINK to R.string.symbol_emotion_106,
            EMOTION_IN_LOVE to R.string.symbol_emotion_124,
            EMOTION_RICH to R.string.symbol_emotion_114,
            EMOTION_SURPRISED to R.string.symbol_emotion_119,
            EMOTION_CALM to R.string.symbol_emotion_126,
            EMOTION_THINKING to R.string.symbol_emotion_110,
            EMOTION_LAUGHING to R.string.symbol_emotion_101,
            EMOTION_LAUGHING_1 to R.string.symbol_emotion_120,
            EMOTION_CRYING to R.string.symbol_emotion_102,
            EMOTION_EMBARRASSED to R.string.symbol_emotion_109,
            EMOTION_DISAPPOINTED to R.string.symbol_emotion_107,
            EMOTION_SAD to R.string.symbol_emotion_108,
            EMOTION_SICK to R.string.symbol_emotion_111,
            EMOTION_SECRET to R.string.symbol_emotion_112,
            EMOTION_SLEEPING to R.string.symbol_emotion_113,
            EMOTION_INJURED to R.string.symbol_emotion_121,
            EMOTION_ANGRY to R.string.symbol_emotion_103,
            EMOTION_ANGRY_1 to R.string.symbol_emotion_105,
            EMOTION_ANGRY_2 to R.string.symbol_emotion_127,
            EMOTION_DEMON to R.string.symbol_emotion_123,
            EMOTION_DEVIL to R.string.symbol_emotion_115,
            EMOTION_002 to null,
            EMOTION_ALIEN to R.string.symbol_emotion_118,
            EMOTION_001 to null,
        )

    private val dailyLabels: List<Pair<Int, Int?>> =
        listOf(
            DAILY_HURRY to R.string.symbol_daily_60,
            DAILY_DISCUSSION to R.string.symbol_daily_65,
            DAILY_WORKING to R.string.symbol_daily_41,
            DAILY_STUDY to R.string.symbol_daily_50,
            DAILY_SLEEP to R.string.symbol_daily_51,
            DAILY_WAKE_UP to R.string.symbol_daily_68,
            DAILY_SHOPPING_CART to R.string.symbol_daily_52,
            DAILY_ONLINE_SHOP to R.string.symbol_daily_74,
            DAILY_ACTIVITY to R.string.symbol_daily_59,
            DAILY_CLEANING to R.string.symbol_daily_62,
            DAILY_COOKING to R.string.symbol_daily_61,
            DAILY_DIET to R.string.symbol_daily_66,
            DAILY_NO_ALCOHOL to R.string.symbol_daily_67,
            DAILY_EAT to R.string.symbol_daily_58,
            DAILY_FATHERHOOD to R.string.symbol_daily_56,
            DAILY_PET to R.string.symbol_daily_55,
            DAILY_REPAIR to R.string.symbol_daily_53,
            DAILY_TOOL_BOX to R.string.symbol_daily_77,
            DAILY_SHOWER to R.string.symbol_daily_73,
            DAILY_LIST to R.string.symbol_daily_54,
            DAILY_TAKE_AWAY to R.string.symbol_daily_70,
            DAILY_DRIVING to R.string.symbol_daily_75,
            DAILY_CAR_REPAIR to R.string.symbol_daily_76,
            DAILY_CAR_WASH to R.string.symbol_daily_71,
            DAILY_CAR_WASH_2 to R.string.symbol_daily_72,
            DAILY_TRAIN to R.string.symbol_daily_78,
            DAILY_BUS to R.string.symbol_daily_79,
            DAILY_WALLET to R.string.symbol_daily_42,
            DAILY_SHOPPING_BAG to R.string.symbol_daily_63,
            DAILY_TICKET to R.string.symbol_daily_48,
            DAILY_SHIRT to R.string.symbol_daily_45,
            DAILY_TIE to R.string.symbol_daily_47,
            DAILY_DUMBBELL to R.string.symbol_daily_64,
            DAILY_GARBAGE to R.string.symbol_daily_46,
            DAILY_SCALE to R.string.symbol_daily_69,
            DAILY_RECIPE to R.string.symbol_daily_84,
            DAILY_DICTIONARY to R.string.symbol_daily_88,
            DAILY_STOCK to R.string.symbol_daily_85,
            DAILY_MONEY to R.string.symbol_daily_89,
            DAILY_CONTRACT to R.string.symbol_daily_86,
            DAILY_PIN_CODE to R.string.symbol_daily_87,
            DAILY_CIGARETTE to null,
            DAILY_NO_SMOKING to null,
        )

    private val foodLabels: List<Pair<Int, Int?>> =
        listOf(
            FOOD_LOBSTER to R.string.symbol_food_278,
            FOOD_FRIED_CHICKEN to R.string.symbol_food_267,
            FOOD_CHEESE to R.string.symbol_food_279,
            FOOD_PIZZA to R.string.symbol_food_275,
            FOOD_BURGER to R.string.symbol_food_250,
            FOOD_SANDWICH to R.string.symbol_food_251,
            FOOD_STEAK to R.string.symbol_food_252,
            FOOD_GRILL to R.string.symbol_food_274,
            FOOD_RICE to R.string.symbol_food_266,
            FOOD_FRIED_RICE to R.string.symbol_food_273,
            FOOD_SOUP to R.string.symbol_food_270,
            FOOD_SOUP02 to R.string.symbol_food_277,
            FOOD_CURRY to R.string.symbol_food_271,
            FOOD_NOODLES to R.string.symbol_food_272,
            FOOD_SUSHI to R.string.symbol_food_264,
            FOOD_PIE to R.string.symbol_food_253,
            FOOD_CAKE to R.string.symbol_food_260,
            FOOD_CAKE_1 to R.string.symbol_food_268,
            FOOD_SALAD to R.string.symbol_food_256,
            FOOD_BAGUETTE to R.string.symbol_food_257,
            FOOD_FEEDING_BOTTLE to R.string.symbol_food_262,
            DAILY_COFFEE to R.string.symbol_food_57,
            FOOD_WATER to R.string.symbol_food_254,
            FOOD_MILK to R.string.symbol_food_255,
            FOOD_BEVERAGE07 to null,
            FOOD_BEVERAGE03 to null,
            FOOD_BEVERAGE04 to null,
            FOOD_BEVERAGE05 to null,
            FOOD_BEVERAGE01 to null,
            FOOD_BEVERAGE06 to null,
            FOOD_BEVERAGE02 to null,
            DAILY_VITAMINS to R.string.symbol_food_43,
        )

    private val leisureLabels: List<Pair<Int, Int?>> =
        listOf(
            LEISURE_TRIP to R.string.symbol_leisure_334,
            LEISURE_PLAYGROUND to R.string.symbol_leisure_335,
            LEISURE_BICYCLE to R.string.symbol_leisure_330,
            LEISURE_FRIENDS_1 to R.string.symbol_leisure_331,
            LEISURE_FRIENDS_2 to R.string.symbol_leisure_332,
            LEISURE_FRIENDS_3 to R.string.symbol_leisure_333,
            LEISURE_PARTY to R.string.symbol_leisure_321,
            DAILY_GAME_PAD to R.string.symbol_leisure_44,
            LEISURE_PICNIC to R.string.symbol_leisure_300,
            LEISURE_MOVIE to R.string.symbol_leisure_301,
            LEISURE_TELEVISION to R.string.symbol_leisure_310,
            LEISURE_VIDEO_PLAYER to R.string.symbol_leisure_320,
            LEISURE_DOCUMENTARY to R.string.symbol_leisure_329,
            LEISURE_HIKING to R.string.symbol_leisure_302,
            LEISURE_READING to R.string.symbol_leisure_303,
            LEISURE_NAP to R.string.symbol_leisure_304,
            LEISURE_PARK to R.string.symbol_leisure_305,
            LEISURE_FISHING to R.string.symbol_leisure_306,
            LEISURE_FESTIVAL to R.string.symbol_leisure_307,
            LEISURE_HAIR_SALON to R.string.symbol_leisure_308,
            LEISURE_HAIR_SALON_1 to R.string.symbol_leisure_309,
            LEISURE_TRAINING to R.string.symbol_leisure_328,
            LEISURE_GOLF to R.string.symbol_leisure_326,
            LEISURE_SPORTS_1 to R.string.symbol_leisure_323,
            LEISURE_SPORTS_2 to R.string.symbol_leisure_324,
            LEISURE_WALKING to R.string.symbol_leisure_327,
            LEISURE_RUNNING to R.string.symbol_leisure_325,
            LEISURE_STRETCHING to R.string.symbol_leisure_322,
            LEISURE_BASEBALL to R.string.symbol_leisure_311,
            LEISURE_BASKETBALL_M to R.string.symbol_leisure_312,
            LEISURE_BASKETBALL_W to R.string.symbol_leisure_313,
            LEISURE_FOOTBALL_M to R.string.symbol_leisure_314,
            LEISURE_FOOTBALL_W to R.string.symbol_leisure_315,
            LEISURE_SWIMMING_M to R.string.symbol_leisure_316,
            LEISURE_SWIMMING_W to R.string.symbol_leisure_317,
            LEISURE_TENNIS_M to R.string.symbol_leisure_318,
            LEISURE_TENNIS_W to R.string.symbol_leisure_319,
        )

    private val landscapeLabels: List<Pair<Int, Int?>> =
        listOf(
            LANDSCAPE_BEACH to R.string.symbol_landscape_200,
            LANDSCAPE_BRIDGE to R.string.symbol_landscape_201,
            LANDSCAPE_CAPE to R.string.symbol_landscape_202,
            LANDSCAPE_CASTLE to R.string.symbol_landscape_203,
            LANDSCAPE_CITYSCAPE to R.string.symbol_landscape_204,
            LANDSCAPE_DESERT to R.string.symbol_landscape_205,
            LANDSCAPE_DESERT_1 to R.string.symbol_landscape_206,
            LANDSCAPE_FIELDS to R.string.symbol_landscape_207,
            LANDSCAPE_FIELDS_1 to R.string.symbol_landscape_208,
            LANDSCAPE_FOREST to R.string.symbol_landscape_209,
            BUILDING_APARTMENT to R.string.symbol_landscape_210,
            BUILDING_HOSPITAL to R.string.symbol_landscape_211,
            BUILDING_MUSEUM to R.string.symbol_landscape_212,
            BUILDING_TOWN_HALL to R.string.symbol_landscape_213,
            BUILDING_TRAIN_STATION to R.string.symbol_landscape_214,
        )

    private val symbolLabels: List<Pair<Int, Int?>> =
        listOf(
            SYMBOL_YOUTUBE to R.string.symbol_symbol_350,
            SYMBOL_NETFLIX to R.string.symbol_symbol_370,
            SYMBOL_DROPBOX to R.string.symbol_symbol_351,
            SYMBOL_ANDROID to R.string.symbol_symbol_355,
            SYMBOL_JAVA to R.string.symbol_symbol_368,
            SYMBOL_JAVASCRIPT to R.string.symbol_symbol_372,
            SYMBOL_HTML5 to R.string.symbol_symbol_353,
            SYMBOL_UBUNTU to R.string.symbol_symbol_367,
            SYMBOL_LINUX to R.string.symbol_symbol_366,
            SYMBOL_GIT to R.string.symbol_symbol_371,
            SYMBOL_GITHUB to R.string.symbol_symbol_365,
            SYMBOL_REDDIT to R.string.symbol_symbol_361,
            SYMBOL_SNAPCHAT to R.string.symbol_symbol_354,
            SYMBOL_LINKEDIN to R.string.symbol_symbol_356,
            SYMBOL_FACEBOOK to R.string.symbol_symbol_359,
            SYMBOL_TRELLO to R.string.symbol_symbol_362,
            SYMBOL_SLIDESHARE to R.string.symbol_symbol_369,
            SYMBOL_INSTAGRAM to R.string.symbol_symbol_358,
            SYMBOL_PAYPAL to R.string.symbol_symbol_352,
            SYMBOL_TWITTER to R.string.symbol_symbol_357,
            SYMBOL_FLICKR to R.string.symbol_symbol_360,
            SYMBOL_QUORA to R.string.symbol_symbol_363,
            SYMBOL_LINE to R.string.symbol_symbol_364,
            SYMBOL_GOOGLE_CALENDAR to R.string.symbol_symbol_373,
        )

    private val flagLabels: List<Pair<Int, Int?>> =
        listOf(
            FLAG_MAURITIUS to R.string.symbol_flag_450,
            FLAG_AUSTRIA to R.string.symbol_flag_452,
            FLAG_OMAN to R.string.symbol_flag_453,
            FLAG_ETHIOPIA to R.string.symbol_flag_454,
            FLAG_TANZANIA to R.string.symbol_flag_455,
            FLAG_NICARAGUA to R.string.symbol_flag_456,
            FLAG_ESTONIA to R.string.symbol_flag_457,
            FLAG_UGANDA to R.string.symbol_flag_458,
            FLAG_SLOVENIA to R.string.symbol_flag_459,
            FLAG_ZIMBABWE to R.string.symbol_flag_460,
            FLAG_SAO_TOME_AND_PRINCE to R.string.symbol_flag_461,
            FLAG_ITALY to R.string.symbol_flag_462,
            FLAG_WALES to R.string.symbol_flag_463,
            FLAG_EL_SALVADOR to R.string.symbol_flag_464,
            FLAG_NEPAL to R.string.symbol_flag_465,
            FLAG_CHRISTMAS_ISLAND to R.string.symbol_flag_466,
            FLAG_LEBANON to R.string.symbol_flag_467,
            FLAG_CEUTA to R.string.symbol_flag_468,
            FLAG_IRAQ to R.string.symbol_flag_469,
            FLAG_COOK_ISLAND to R.string.symbol_flag_470,
            FLAG_SYRIA to R.string.symbol_flag_471,
            FLAG_COCOS_ISLAND to R.string.symbol_flag_472,
            FLAG_HONDURAS to R.string.symbol_flag_473,
            FLAG_ANGUILLA to R.string.symbol_flag_474,
            FLAG_QATAR to R.string.symbol_flag_475,
            FLAG_AMERICAN_SAMOA to R.string.symbol_flag_476,
            FLAG_PUERTO_RICO to R.string.symbol_flag_477,
            FLAG_COMOROS to R.string.symbol_flag_478,
            FLAG_NORTH_KOREA to R.string.symbol_flag_479,
            FLAG_CHINA to R.string.symbol_flag_483,
            FLAG_SCOTLAND to R.string.symbol_flag_504,
            FLAG_JAPAN to R.string.symbol_flag_512,
            FLAG_ICELAND to R.string.symbol_flag_529,
            FLAG_SLOVAKIA to R.string.symbol_flag_540,
            FLAG_SOUTH_KOREA to R.string.symbol_flag_543,
            FLAG_PAKISTAN to R.string.symbol_flag_549,
            FLAG_CAMEROON to R.string.symbol_flag_554,
            FLAG_HUNGARY to R.string.symbol_flag_564,
            FLAG_MALAYSIA to R.string.symbol_flag_567,
            FLAG_NEW_ZEALAND to R.string.symbol_flag_570,
            FLAG_SPAIN to R.string.symbol_flag_577,
            FLAG_CHILE to R.string.symbol_flag_580,
            FLAG_SAUDI_ARABIA to R.string.symbol_flag_582,
            FLAG_IRAN to R.string.symbol_flag_585,
            FLAG_NORWAY to R.string.symbol_flag_592,
            FLAG_UKRAINE to R.string.symbol_flag_594,
            FLAG_CZECH_REPUBLIC to R.string.symbol_flag_598,
            FLAG_CUBA to R.string.symbol_flag_602,
            FLAG_SWAZILAND to R.string.symbol_flag_603,
            FLAG_GERMANY to R.string.symbol_flag_611,
            FLAG_BELGIUM to R.string.symbol_flag_614,
            FLAG_MOROCCO to R.string.symbol_flag_615,
            FLAG_GREECE to R.string.symbol_flag_619,
            FLAG_DENMARK to R.string.symbol_flag_623,
            FLAG_COLOMBIA to R.string.symbol_flag_626,
            FLAG_IRELAND to R.string.symbol_flag_628,
            FLAG_SWEDEN to R.string.symbol_flag_633,
            FLAG_PHILIPPINES to R.string.symbol_flag_641,
            FLAG_FRANCE to R.string.symbol_flag_644,
            FLAG_ARGENTINA to R.string.symbol_flag_647,
            FLAG_SWITZERLAND to R.string.symbol_flag_654,
            FLAG_INDONESIA to R.string.symbol_flag_658,
            FLAG_POLAND to R.string.symbol_flag_660,
            FLAG_ENGLAND to R.string.symbol_flag_665,
            FLAG_TURKEY to R.string.symbol_flag_667,
            FLAG_UNITED_STATES to R.string.symbol_flag_675,
            FLAG_AUSTRALIA to R.string.symbol_flag_683,
            FLAG_CANADA to R.string.symbol_flag_692,
            FLAG_INDIA to R.string.symbol_flag_695,
            FLAG_RUSSIA to R.string.symbol_flag_697,
            FLAG_MEXICO to R.string.symbol_flag_701,
            FLAG_BRAZIL to R.string.symbol_flag_704,
            FLAG_UNITED_KINGDOM to R.string.symbol_flag_709,
            FLAG_THAILAND to R.string.symbol_flag_710,
        )

    /** The Emotion items in the order of the grid. */
    fun emotionItems(context: Context): List<String> = itemsOf(context, emotionLabels)

    /** The Daily items in the order of the grid. */
    fun dailyItems(context: Context): List<String> = itemsOf(context, dailyLabels)

    /** The Food items in the order of the grid. */
    fun foodItems(context: Context): List<String> = itemsOf(context, foodLabels)

    /** The Leisure items in the order of the grid. */
    fun leisureItems(context: Context): List<String> = itemsOf(context, leisureLabels)

    /** The Landscape items in the order of the grid. */
    fun landscapeItems(context: Context): List<String> = itemsOf(context, landscapeLabels)

    /** The Symbol items in the order of the grid. */
    fun symbolItems(context: Context): List<String> = itemsOf(context, symbolLabels)

    /** The Flag items in the order of the grid. */
    fun flagItems(context: Context): List<String> = itemsOf(context, flagLabels)

    /**
     * The items of an Emotion, Daily, Food, Leisure, Landscape, Symbol or Flag category when [resourceName] is one of
     * the array names the picker asks for by name, or `null` for a name this flavor does not own.
     */
    fun itemsForArray(
        context: Context,
        resourceName: String,
    ): List<String>? =
        when (resourceName) {
            EMOTION_ARRAY -> emotionItems(context)
            DAILY_ARRAY -> dailyItems(context)
            FOOD_ARRAY -> foodItems(context)
            LEISURE_ARRAY -> leisureItems(context)
            LANDSCAPE_ARRAY -> landscapeItems(context)
            SYMBOL_ARRAY -> symbolItems(context)
            FLAG_ARRAY -> flagItems(context)
            else -> null
        }

    private fun itemsOf(
        context: Context,
        labels: List<Pair<Int, Int?>>,
    ): List<String> = labels.map { (sequence, label) -> "$sequence|${if (label == null) "" else context.getString(label)}" }
}
