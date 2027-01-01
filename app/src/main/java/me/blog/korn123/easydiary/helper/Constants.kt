package me.blog.korn123.easydiary.helper


/**
 * Created by CHO HANJOONG on 2018-02-09.
 */

/***************************************************************************************************
 *   WorkManager
 *
 ***************************************************************************************************/
const val WORK_MANAGER_BACKUP = "work_manager_backup"
const val WORK_MANAGER_RECOVERY = "work_manager_recovery"

/***************************************************************************************************
 *   Diary Symbols
 *
 ***************************************************************************************************/
const val SYMBOL_SELECT_ALL = 9999

/**
 * The number of the easter egg symbol, which no screen offers any more (issue #353).
 *
 * It stays because stored data still speaks it, and a number is the only thing a diary keeps of its symbol. A diary
 * written through the easter egg of an earlier version carries `10000`, so the reading screen, the timeline, the
 * dashboard and the statistics have to render it and the symbol picker has to place it on the `Custom` tab
 * (`CustomSymbolCategory.ofSequence()`). The pictures of that diary are the custom symbols of `10001` and up, and the
 * one-time migration that copies them into the `custom_symbols` table addresses them by that number
 * (`CustomSymbolRepositoryImpl`). Removing the constant would leave those entries without a name for the number they
 * are stored under, so it is kept even though nothing creates a diary with it.
 */
const val SYMBOL_EASTER_EGG = 10000
const val SYMBOL_USER_CUSTOM_START = 10001

//  Weather 0 ~ 39
const val WEATHER_SUNNY = 1
const val WEATHER_CLOUD_AND_SUN = 2
const val WEATHER_RAIN_DROPS = 3
const val WEATHER_BOLT = 4
const val WEATHER_SNOWING = 5
const val WEATHER_RAINBOW = 6
const val WEATHER_UMBRELLA = 7
const val WEATHER_STARS = 8
const val WEATHER_MOON = 9
const val WEATHER_NIGHT_RAIN = 10
const val WEATHER_TEMPERATURE_L = 11
const val WEATHER_TEMPERATURE_M = 12
const val WEATHER_TEMPERATURE_H = 13
const val WEATHER_DUST = 14
const val WEATHER_DUST_STORM = 15

// Daily 40 ~ 99
// Symbols 80 to 83 are separated into task categories and managed
const val DAILY_WORKING = 41
const val DAILY_WALLET = 42
const val DAILY_VITAMINS = 43
const val DAILY_GAME_PAD = 44
const val DAILY_SHIRT = 45
const val DAILY_GARBAGE = 46
const val DAILY_TIE = 47
const val DAILY_TICKET = 48
const val DAILY_LIKE = 49
const val DAILY_STUDY = 50
const val DAILY_SLEEP = 51
const val DAILY_SHOPPING_CART = 52
const val DAILY_REPAIR = 53
const val DAILY_LIST = 54
const val DAILY_PET = 55
const val DAILY_FATHERHOOD = 56
const val DAILY_COFFEE = 57
const val DAILY_EAT = 58
const val DAILY_ACTIVITY = 59
const val DAILY_HURRY = 60
const val DAILY_COOKING = 61
const val DAILY_CLEANING = 62
const val DAILY_SHOPPING_BAG = 63
const val DAILY_DUMBBELL = 64
const val DAILY_DISCUSSION = 65
const val DAILY_DIET = 66
const val DAILY_NO_ALCOHOL = 67
const val DAILY_WAKE_UP = 68
const val DAILY_SCALE = 69
const val DAILY_TAKE_AWAY = 70
const val DAILY_CAR_WASH = 71
const val DAILY_CAR_WASH_2 = 72
const val DAILY_SHOWER = 73
const val DAILY_ONLINE_SHOP = 74
const val DAILY_DRIVING = 75
const val DAILY_CAR_REPAIR = 76
const val DAILY_TOOL_BOX = 77
const val DAILY_TRAIN = 78
const val DAILY_BUS = 79
const val DAILY_RECIPE = 84
const val DAILY_STOCK = 85
const val DAILY_CONTRACT = 86
const val DAILY_PIN_CODE = 87
const val DAILY_DICTIONARY = 88
const val DAILY_MONEY = 89
const val DAILY_CIGARETTE = 90
const val DAILY_NO_SMOKING = 91

// Tasks 80 ~ 83
const val DAILY_TODO = 80
const val DAILY_DOING = 81
const val DAILY_DONE = 82
const val DAILY_CANCEL = 83

// Emotion 100 ~ 199
const val EMOTION_HAPPY = 100
const val EMOTION_LAUGHING = 101
const val EMOTION_CRYING = 102
const val EMOTION_ANGRY = 103
const val EMOTION_TONGUE = 104
const val EMOTION_ANGRY_1 = 105
const val EMOTION_WINK = 106
const val EMOTION_DISAPPOINTED = 107
const val EMOTION_SAD = 108
const val EMOTION_EMBARRASSED = 109
const val EMOTION_THINKING = 110
const val EMOTION_SICK = 111
const val EMOTION_SECRET = 112
const val EMOTION_SLEEPING = 113
const val EMOTION_RICH = 114
const val EMOTION_DEVIL = 115
const val EMOTION_002 = 116
const val EMOTION_001 = 117
const val EMOTION_ALIEN = 118
const val EMOTION_SURPRISED = 119
const val EMOTION_LAUGHING_1 = 120
const val EMOTION_INJURED = 121
const val EMOTION_HAPPY_1 = 122
const val EMOTION_DEMON = 123
const val EMOTION_IN_LOVE = 124
const val EMOTION_TONGUE_1 = 125
const val EMOTION_CALM = 126
const val EMOTION_ANGRY_2 = 127
const val EMOTION_CRY = 128
const val EMOTION_HAPPY_2 = 129
const val EMOTION_LOVE = 130
const val EMOTION_HAPPY_3 = 131
const val EMOTION_SLEEP = 132
const val EMOTION_SMILE = 133
const val EMOTION_SUFFER = 134
const val EMOTION_EXCUSE = 135
const val EMOTION_HAPPY_4 = 136
const val EMOTION_HARMFUL = 137
const val EMOTION_INCOMPREHENSION = 138
const val EMOTION_SAD_1 = 139
const val EMOTION_IDEA = 140
const val EMOTION_CONFUSION = 141
const val EMOTION_MEMORY = 142
const val EMOTION_OBSERVATION = 143
const val EMOTION_SMILE2 = 144
const val EMOTION_AMAZE = 145
const val EMOTION_DELIGHT = 146
const val EMOTION_EMBARRASSED2 = 147
const val EMOTION_FRUSTRATED = 148
const val EMOTION_CRAZY = 149
const val EMOTION_TIRED = 150
const val EMOTION_FEAR = 151

// Landscape & Buildings 200 ~ 249
const val LANDSCAPE_BEACH = 200
const val LANDSCAPE_BRIDGE = 201
const val LANDSCAPE_CAPE = 202
const val LANDSCAPE_CASTLE = 203
const val LANDSCAPE_CITYSCAPE = 204
const val LANDSCAPE_DESERT = 205
const val LANDSCAPE_DESERT_1 = 206
const val LANDSCAPE_FIELDS = 207
const val LANDSCAPE_FIELDS_1 = 208
const val LANDSCAPE_FOREST = 209
const val BUILDING_APARTMENT = 210
const val BUILDING_HOSPITAL = 211
const val BUILDING_MUSEUM = 212
const val BUILDING_TOWN_HALL = 213
const val BUILDING_TRAIN_STATION = 214

// Food and Drink 250 ~ 299
const val FOOD_BURGER = 250
const val FOOD_SANDWICH = 251
const val FOOD_STEAK = 252
const val FOOD_PIE = 253
const val FOOD_WATER = 254
const val FOOD_MILK = 255
const val FOOD_SALAD = 256
const val FOOD_BAGUETTE = 257
const val FOOD_BEVERAGE03 = 258
const val FOOD_BEVERAGE04 = 259
const val FOOD_CAKE = 260
const val FOOD_BEVERAGE05 = 261
const val FOOD_FEEDING_BOTTLE = 262
const val FOOD_BEVERAGE01 = 263
const val FOOD_SUSHI = 264
const val FOOD_BEVERAGE06 = 265
const val FOOD_RICE = 266
const val FOOD_FRIED_CHICKEN = 267
const val FOOD_CAKE_1 = 268
const val FOOD_BEVERAGE02 = 269
const val FOOD_SOUP = 270
const val FOOD_CURRY = 271
const val FOOD_NOODLES = 272
const val FOOD_FRIED_RICE = 273
const val FOOD_GRILL = 274
const val FOOD_PIZZA = 275
const val FOOD_BEVERAGE07 = 276
const val FOOD_SOUP02 = 277
const val FOOD_LOBSTER = 278
const val FOOD_CHEESE = 279

// Leisure 300 ~ 349
const val LEISURE_PICNIC = 300
const val LEISURE_MOVIE = 301
const val LEISURE_HIKING = 302
const val LEISURE_READING = 303
const val LEISURE_NAP = 304
const val LEISURE_PARK = 305
const val LEISURE_FISHING = 306
const val LEISURE_FESTIVAL = 307
const val LEISURE_HAIR_SALON = 308
const val LEISURE_HAIR_SALON_1 = 309
const val LEISURE_TELEVISION = 310
const val LEISURE_BASEBALL = 311
const val LEISURE_BASKETBALL_M = 312
const val LEISURE_BASKETBALL_W = 313
const val LEISURE_FOOTBALL_M = 314
const val LEISURE_FOOTBALL_W = 315
const val LEISURE_SWIMMING_M = 316
const val LEISURE_SWIMMING_W = 317
const val LEISURE_TENNIS_M = 318
const val LEISURE_TENNIS_W = 319
const val LEISURE_VIDEO_PLAYER = 320
const val LEISURE_PARTY = 321
const val LEISURE_STRETCHING = 322
const val LEISURE_SPORTS_1 = 323
const val LEISURE_SPORTS_2 = 324
const val LEISURE_RUNNING = 325
const val LEISURE_GOLF = 326
const val LEISURE_WALKING = 327
const val LEISURE_TRAINING = 328
const val LEISURE_DOCUMENTARY = 329
const val LEISURE_BICYCLE = 330
const val LEISURE_FRIENDS_1 = 331
const val LEISURE_FRIENDS_2 = 332
const val LEISURE_FRIENDS_3 = 333
const val LEISURE_TRIP = 334
const val LEISURE_PLAYGROUND = 335

// Symbol 350 ~ 449
const val SYMBOL_YOUTUBE = 350
const val SYMBOL_DROPBOX = 351
const val SYMBOL_PAYPAL = 352
const val SYMBOL_HTML5 = 353
const val SYMBOL_SNAPCHAT = 354
const val SYMBOL_ANDROID = 355
const val SYMBOL_LINKEDIN = 356
const val SYMBOL_TWITTER = 357
const val SYMBOL_INSTAGRAM = 358
const val SYMBOL_FACEBOOK = 359
const val SYMBOL_FLICKR = 360
const val SYMBOL_REDDIT = 361
const val SYMBOL_TRELLO = 362
const val SYMBOL_QUORA = 363
const val SYMBOL_LINE = 364
const val SYMBOL_GITHUB = 365
const val SYMBOL_LINUX = 366
const val SYMBOL_UBUNTU = 367
const val SYMBOL_JAVA = 368
const val SYMBOL_SLIDESHARE = 369
const val SYMBOL_NETFLIX = 370
const val SYMBOL_GIT = 371
const val SYMBOL_JAVASCRIPT = 372
const val SYMBOL_GOOGLE_CALENDAR = 373

// FLAGS 450 ~ 749
// 001 ~ 010
const val FLAG_MAURITIUS = 450
const val FLAG_AUSTRIA = 452
const val FLAG_OMAN = 453
const val FLAG_ETHIOPIA = 454
const val FLAG_TANZANIA = 455
const val FLAG_NICARAGUA = 456
const val FLAG_ESTONIA = 457
const val FLAG_UGANDA = 458
const val FLAG_SLOVENIA = 459

// 011 ~ 030
const val FLAG_ZIMBABWE = 460
const val FLAG_SAO_TOME_AND_PRINCE = 461
const val FLAG_ITALY = 462
const val FLAG_WALES = 463
const val FLAG_EL_SALVADOR = 464
const val FLAG_NEPAL = 465
const val FLAG_CHRISTMAS_ISLAND = 466
const val FLAG_LEBANON = 467
const val FLAG_CEUTA = 468
const val FLAG_IRAQ = 469
const val FLAG_COOK_ISLAND = 470
const val FLAG_SYRIA = 471
const val FLAG_COCOS_ISLAND = 472
const val FLAG_HONDURAS = 473
const val FLAG_ANGUILLA = 474
const val FLAG_QATAR = 475
const val FLAG_AMERICAN_SAMOA = 476
const val FLAG_PUERTO_RICO = 477
const val FLAG_COMOROS = 478
const val FLAG_NORTH_KOREA = 479

// Random
const val FLAG_CHINA = 483
const val FLAG_SCOTLAND = 504
const val FLAG_JAPAN = 512
const val FLAG_ICELAND = 529
const val FLAG_SLOVAKIA = 540
const val FLAG_SOUTH_KOREA = 543
const val FLAG_PAKISTAN = 549
const val FLAG_CAMEROON = 554
const val FLAG_HUNGARY = 564
const val FLAG_MALAYSIA = 567
const val FLAG_NEW_ZEALAND = 570
const val FLAG_SPAIN = 577
const val FLAG_CHILE = 580
const val FLAG_SAUDI_ARABIA = 582
const val FLAG_IRAN = 585
const val FLAG_NORWAY = 592
const val FLAG_UKRAINE = 594
const val FLAG_CZECH_REPUBLIC = 598
const val FLAG_CUBA = 602
const val FLAG_SWAZILAND = 603
const val FLAG_GERMANY = 611
const val FLAG_BELGIUM = 614
const val FLAG_MOROCCO = 615
const val FLAG_GREECE = 619
const val FLAG_DENMARK = 623
const val FLAG_COLOMBIA = 626
const val FLAG_IRELAND = 628
const val FLAG_SWEDEN = 633
const val FLAG_PHILIPPINES = 641
const val FLAG_FRANCE = 644
const val FLAG_ARGENTINA = 647
const val FLAG_SWITZERLAND = 654
const val FLAG_INDONESIA = 658
const val FLAG_POLAND = 660
const val FLAG_ENGLAND = 665
const val FLAG_TURKEY = 667
const val FLAG_UNITED_STATES = 675
const val FLAG_AUSTRALIA = 683
const val FLAG_CANADA = 692
const val FLAG_INDIA = 695
const val FLAG_RUSSIA = 697
const val FLAG_MEXICO = 701
const val FLAG_BRAZIL = 704
const val FLAG_UNITED_KINGDOM = 709
const val FLAG_THAILAND = 710

/***************************************************************************************************
 *   Save Instance State
 *
 ***************************************************************************************************/
const val LIST_URI_STRING = "list_uri_string"
const val SYMBOL_SEQUENCE = "symbol_sequence"
const val SELECTED_YEAR = "selected_year"
const val SELECTED_MONTH = "selected_month"
const val SELECTED_DAY = "selected_day"
const val SELECTED_HOUR = "selected_hour"
const val SELECTED_MINUTE = "selected_minute"
const val SELECTED_SECOND = "selected_second"
const val FILTER_VIEW_VISIBLE = "filter_view_visible"
const val FILTER_START_ENABLE = "filter_start_enable"
const val FILTER_START_YEAR = "filter_start_year"
const val FILTER_START_MONTH = "filter_start_month"
const val FILTER_START_DATE = "filter_start_date"
const val FILTER_END_ENABLE = "filter_end_enable"
const val FILTER_END_YEAR = "filter_end_year"
const val FILTER_END_MONTH = "filter_end_month"
const val FILTER_END_DATE = "filter_end_date"
const val FILTER_QUERY = "filter_query"

/***************************************************************************************************
 *   Calendar constants
 *
 ***************************************************************************************************/
const val SETTING_CALENDAR_START_DAY = "setting_calendar_start_day"
const val SETTING_CALENDAR_SORTING = "setting_calendar_sorting"
const val CALENDAR_SORTING_ASC = 1
const val CALENDAR_SORTING_DESC = 2
const val CALENDAR_START_DAY_SUNDAY = 1
const val CALENDAR_START_DAY_MONDAY = 2

// const val CALENDAR_START_DAY_TUESDAY   = 3
// const val CALENDAR_START_DAY_WEDNESDAY = 4
// const val CALENDAR_START_DAY_THURSDAY  = 5
// const val CALENDAR_START_DAY_FRIDAY    = 6
const val CALENDAR_START_DAY_SATURDAY = 7

/***************************************************************************************************
 *   Showcase constants
 *
 ***************************************************************************************************/
const val SHOWCASE_SINGLE_SHOT_CREATE_DIARY_NUMBER = 1

/***************************************************************************************************
 *   Notification constants
 *
 ***************************************************************************************************/
const val NOTIFICATION_CHANNEL_ID = "easy_diary_channel_id"
const val NOTIFICATION_CHANNEL_DESCRIPTION =
    "This channel is used for 'Easy-Diary' data backup and recovery operations."
const val NOTIFICATION_FOREGROUND_PHOTO_BACKUP_GMS_ID = 1000
const val NOTIFICATION_FOREGROUND_PHOTO_RECOVERY_GMS_ID = 1001
const val NOTIFICATION_GMS_BACKUP_COMPLETE_ID = 1002
const val NOTIFICATION_GMS_RECOVERY_COMPLETE_ID = 1003
const val NOTIFICATION_COMPRESS_ID = 1004
const val NOTIFICATION_DECOMPRESS_ID = 1005
const val NOTIFICATION_FOREGROUND_FULL_BACKUP_GMS_ID = 1006
const val NOTIFICATION_COMPRESS_COMPLETE_ID = 1007

/**
 * First id of the notifications that a schedule was turned off because the backup password it keeps could not be
 * opened on this device. A schedule's own notifications use its alarm id, so this range is kept apart from those and
 * from the foreground ids above to leave both messages readable side by side.
 */
const val NOTIFICATION_BACKUP_PASSWORD_UNREADABLE_ID_BASE = 1100

/**
 * Id of the notification that Android is not allowing the app to schedule exact alarms, so the schedules that are on
 * have no next run registered.
 *
 * The cause is one setting for the whole app rather than one schedule, so the message is posted once on this id instead
 * of the alarm id range, and a message that is already up is replaced rather than stacked.
 */
const val NOTIFICATION_EXACT_ALARM_PERMISSION_ID_BASE = 1200
const val NOTIFICATION_ID = "notification_id"
const val NOTIFICATION_INFO = "notification_info"

/***************************************************************************************************
 *   Google Drive backup notification sections (issue #357)
 *
 ***************************************************************************************************/

/**
 * The header of the attached photo counts of a Google Drive backup or restore notification.
 *
 * The section headers of a body are hardcoded like the ones before issue #357: they are markup around the same seven
 * `notification_msg_*` strings, not prose of their own, so they are not translated.
 */
const val NOTIFICATION_SECTION_ATTACHED_PHOTOS = "<b>\uD83D\uDCF7 Attached Photos</b><br>"

/** The header of the custom symbol counts, drawn after the photos and before the database. */
const val NOTIFICATION_SECTION_CUSTOM_SYMBOLS = "<b>\u2728 Custom Symbols</b><br>"

/***************************************************************************************************
 *   Path constants
 *
 ***************************************************************************************************/
const val WORKING_DIRECTORY = "/AAFactory/EasyDiary/"
const val DIARY_PHOTO_DIRECTORY = "${WORKING_DIRECTORY}Photos/"
const val DIARY_POSTCARD_DIRECTORY = "${WORKING_DIRECTORY}Postcards/"

/**
 * Where the pictures a user added as custom symbols are kept (issue #352).
 *
 * The folder sits under [WORKING_DIRECTORY] on purpose: a full backup archives that whole folder, so the symbols
 * travel with the diary without the backup code knowing about them.
 */
const val USER_CUSTOM_SYMBOL_DIRECTORY = "${WORKING_DIRECTORY}CustomSymbols/"
const val USER_CUSTOM_FONTS_DIRECTORY = "${WORKING_DIRECTORY}Fonts/"
const val MARKDOWN_DIRECTORY = "${WORKING_DIRECTORY}Markdown/"
const val BACKUP_EXCEL_DIRECTORY = "${WORKING_DIRECTORY}Backup/Excel/"
const val BACKUP_DB_DIRECTORY = "${WORKING_DIRECTORY}Backup/Database/"

/** Base name of the archive a scheduled full backup writes into the folder the user picked. */
const val EXTERNAL_FULL_BACKUP_FILE_BASE_NAME = "easy_diary"

/** Timestamp added to the archive name in [AlarmConstants.BACKUP_FILE_MODE_TIMESTAMPED]. */
const val EXTERNAL_FULL_BACKUP_TIMESTAMP_PATTERN = "yyyyMMdd_HHmmss"

/**
 * Name of the document a scheduled full backup is written to before it is renamed to its final name. A leading dot
 * keeps it out of the way of a folder sync tool in the usual case.
 */
const val EXTERNAL_FULL_BACKUP_TEMP_FILE_NAME = ".easy_diary.part"

/***************************************************************************************************
 *   Request code constants
 *
 ***************************************************************************************************/
// startActivityForResult Request Code: Permission
// const val REQUEST_CODE_CAPTURE_CAMERA = 9
// const val REQUEST_CODE_ACTION_LOCATION_SOURCE_SETTINGS = 11
const val REQUEST_CODE_NOTIFICATION = 12

// startActivityForResult Request Code: Etc
// const val REQUEST_CODE_LOCK_SETTING = 21

// startActivityForResult Request Code: ColorPicker
// const val REQUEST_CODE_BACKGROUND_COLOR_PICKER = 31
// const val REQUEST_CODE_TEXT_COLOR_PICKER = 32

const val REQUEST_CODE_SAF_WRITE_ZIP = 40
const val REQUEST_CODE_SAF_WRITE_XLS = 41
const val REQUEST_CODE_SAF_READ_ZIP = 43
const val REQUEST_CODE_SAF_WRITE_ROOM = 50
const val REQUEST_CODE_SAF_READ_ROOM = 51
// const val REQUEST_CODE_SAF_HTML_BOOK = 45
// const val REQUEST_CODE_FONT_PICK = 103
// const val REQUEST_CODE_UPDATE_DAILY_SYMBOL_FILTER = 104

/***************************************************************************************************
 *   Diary execution mode (Intent)
 *
 ***************************************************************************************************/
// Diary Mode
const val DIARY_EXECUTION_MODE = "diary_execution_mode"

// Diary Mode Case01: DiaryMainWidget or getOpenAlarmTabIntent
const val EXECUTION_MODE_ACCESS_FROM_OUTSIDE = "execution_mode_access_from_outside"

/***************************************************************************************************
 *   Diary view mode for DiaryMainActivity grid item layout (Bundle)
 *   me.blog.korn123.easydiary.enums.DiaryMode
 ***************************************************************************************************/
const val DIARY_MODE = "diary_mode"

/***************************************************************************************************
 *   SAF mime type
 *
 ***************************************************************************************************/
const val MIME_TYPE_BINARY = "application/octet-stream"
const val MIME_TYPE_ZIP = "application/zip"
const val MIME_TYPE_XLS = "application/vnd.ms-excel"
const val MIME_TYPE_JPEG = "image/jpeg"
const val MIME_TYPE_PNG = "image/png"
const val MIME_TYPE_GIF = "image/gif"
const val MIME_TYPE_PDF = "application/pdf"

/***************************************************************************************************
 *   Theme Color
 *
 ***************************************************************************************************/
const val AUTO_SETUP_SCREEN_BACKGROUND_DARKEN_COLOR = -30
const val EASYDIARY_THEME_PRIMARY_COLOR = "#07ABB3"
const val EASYDIARY_THEME_BACKGROUND_COLOR = "#FFFFFF"
const val EASYDIARY_THEME_SCREEN_BACKGROUND_COLOR = "#EAEAEA"
const val EASYDIARY_THEME_TEXT_COLOR = "#4D4C4C"
const val DARK_THEME_PRIMARY_COLOR = "#000000"
const val DARK_THEME_BACKGROUND_COLOR = "#464646"
const val DARK_THEME_SCREEN_BACKGROUND_COLOR = "#292929"
const val DARK_THEME_TEXT_COLOR = "#BBBBBB"
const val GREEN_THEME_PRIMARY_COLOR = "#43A047"
const val GREEN_THEME_BACKGROUND_COLOR = "#FFF5E0"
const val GREEN_THEME_SCREEN_BACKGROUND_COLOR = "#EFFFEF"
const val GREEN_THEME_TEXT_COLOR = "#4D4C4C"
const val BROWN_THEME_PRIMARY_COLOR = "#5D4037"
const val BROWN_THEME_BACKGROUND_COLOR = "#F2ECDF"
const val BROWN_THEME_SCREEN_BACKGROUND_COLOR = "#B1887C"
const val BROWN_THEME_TEXT_COLOR = "#4D4C4C"

/***************************************************************************************************
 *   Debug Options
 *
 ***************************************************************************************************/
const val SETTING_DEBUG_OPTION_TOAST_LOCATION = "setting_debug_option_toast_location"
const val SETTING_DEBUG_OPTION_TOAST_ATTACHED_PHOTO = "setting_debug_option_toast_attached_photo"
const val SETTING_DEBUG_OPTION_TOAST_NOTIFICATION_INFO =
    "setting_debug_option_toast_notification_info"
const val SETTING_DEBUG_OPTION_TOAST_REVIEW_FLOW_INFO =
    "setting_debug_option_toast_review_flow_info"
const val SETTING_DEBUG_OPTION_TOAST_PHOTO_HIGHLIGHT_UPDATE_TIME =
    "setting_debug_option_toast_photo_highlight_update_time"
const val SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_DIARY_SEQUENCE =
    "setting_debug_option_visible_diary_sequence"
const val SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_ALARM_SEQUENCE =
    "setting_debug_option_visible_alarm_sequence"
const val SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_CHART_WEIGHT =
    "setting_debug_option_visible_chart_weight"
const val SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_FONT_PREVIEW_EMOJI =
    "setting_debug_option_visible_font_preview_emoji"
const val SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_TEMPORARY_DIARY =
    "setting_debug_option_visible_temporary_diary"
const val SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_TREE_STATUS =
    "setting_debug_option_visible_tree_status"
const val SETTING_ENABLE_JETPACK_ROOM_DATABASE = "setting_enable_jetpack_room_database"

/***************************************************************************************************
 *   Etc constants
 *
 ***************************************************************************************************/
const val APP_LOCK_ENABLE = "application_lock"

// const val APP_LOCK_REQUEST_PASSWORD = "lock_password"
const val APP_LOCK_SAVED_PASSWORD = "application_lock_password"
const val APP_LOCK_DEFAULT_PASSWORD = "0000"

const val DIARY_SEQUENCE = "diary_sequence"
const val SELECTED_SEARCH_QUERY = "selected_search_query"
const val SELECTED_SYMBOL_SEQUENCE = "selected_symbol_sequence"
const val DIARY_CONTENTS_SCROLL_Y = "diary_contents_scroll_y"

/**
 * Signed vertical distance (px) from the top of the diary body text to the top of the reading viewport.
 *
 * Positive when the reading screen is scrolled into the body and negative while its header is still in view. The
 * reading and editing screens have different headers (weather, photos and info cards vs. symbol, title and date), so
 * the editor positions the body with this offset instead of copying the reading ScrollView's `scrollY`.
 */
const val DIARY_CONTENTS_BODY_OFFSET = "diary_contents_body_offset"
const val DIARY_ATTACH_PHOTO_INDEX = "diary_attach_photo_index"

/**
 * The photos [me.blog.korn123.easydiary.presentation.photoviewer.PhotoViewPagerActivity] shows when the editor opens
 * it, in the order the entry would store them (`PhotoViewerExtras`).
 *
 * The screen otherwise reads the photos of a stored diary by [DIARY_SEQUENCE], which an editor cannot answer for: a
 * photo picked there is not stored yet, and one whose removal the user already asked for is still in the editor's
 * list. The paths travel in this key and their mime types in [DIARY_ATTACH_PHOTO_MIME_TYPES], position by position.
 */
const val DIARY_ATTACH_PHOTO_URIS = "diary_attach_photo_uris"

/** The mime types of [DIARY_ATTACH_PHOTO_URIS], one per path, empty where a photo has none. */
const val DIARY_ATTACH_PHOTO_MIME_TYPES = "diary_attach_photo_mime_types"

/**
 * Whether the viewer may crop the photos it was handed.
 *
 * Only the editor sets it: the stored entry it is editing is not written yet, so a crop has to come back to it as a
 * new photo path. The reading screen opens the viewer without it and shows no crop action.
 */
const val DIARY_ATTACH_PHOTO_ALLOW_CROP = "diary_attach_photo_allow_crop"

/** The positions in [DIARY_ATTACH_PHOTO_URIS] the viewer cropped, in the order they were cropped. */
const val DIARY_ATTACH_PHOTO_CROPPED_INDEXES = "diary_attach_photo_cropped_indexes"

/** The new photo paths of [DIARY_ATTACH_PHOTO_CROPPED_INDEXES], one per cropped position. */
const val DIARY_ATTACH_PHOTO_CROPPED_URIS = "diary_attach_photo_cropped_uris"

/** The mime types of [DIARY_ATTACH_PHOTO_CROPPED_URIS], one per cropped position. */
const val DIARY_ATTACH_PHOTO_CROPPED_MIME_TYPES = "diary_attach_photo_cropped_mime_types"
const val DIARY_ENCRYPT_PASSWORD = "diary_encrypt_password"
const val POSTCARD_SEQUENCE = "postcard_sequence"

// const val OPEN_URL_INFO = "open_url_info"
const val THUMBNAIL_BACKGROUND_ALPHA = 170

/*
 * The five steps of the shared font size ratios, each a ratio of the global font size setting
 * (`config.settingFontSizeSp`). Every relative text size of the app reads one of these constants, so text across
 * screens stays on one scale (issue #615, `docs/ui/font-size-policy.ko.md`).
 *
 * At the default setting of 15 sp: XS 11.25 sp, S 12.75 sp, M 15.00 sp, L 17.25 sp, XL 19.50 sp.
 */

/** Extra small: badges, captions, chart axes, legends and tooltips. */
const val FONT_SIZE_RATIO_XS = 0.75F

/**
 * Small: chips, secondary lines and code. Compose `TagChip` and the tag, location and character-count chips in
 * `Context.initTextSize` read this step, so the chip labels stay at the same scale in every screen.
 */
const val FONT_SIZE_RATIO_S = 0.85F

/** Medium: body text, and the dialog title and buttons. */
const val FONT_SIZE_RATIO_M = 1.00F

/** Large: card titles and the small toolbar title. */
const val FONT_SIZE_RATIO_L = 1.15F

/** Extra large: the large toolbar title and the Markwon H1. */
const val FONT_SIZE_RATIO_XL = 1.30F
const val THUMBNAIL_SIZE_DEFAULT_DP = 50

const val POSTCARD_BG_COLOR = "postcard_bg_color"
const val POSTCARD_TEXT_COLOR = "postcard_text_color"
const val POSTCARD_BG_COLOR_VALUE = -0x1
const val POSTCARD_TEXT_COLOR_VALUE = -0xb5b5b4

// const val APP_BACKGROUND_ALPHA = 200
// const val INTRO_BACKGROUND_ALPHA = 255

/**
 * Legacy storage key of the global text size in px. Kept — never deleted and never written with an sp value — as the
 * rollback guard: an older build still reads a valid px value from it. The current build only reads it to migrate the
 * value to [SETTING_FONT_SIZE_SP]. See `docs/ui/font-size-policy.ko.md` and issue #587.
 */
const val SETTING_FONT_SIZE = "font_size"

/** Global text size setting in sp (Float), [FONT_SIZE_SP_MIN]–[FONT_SIZE_SP_MAX] in [FONT_SIZE_SP_STEP] steps. */
const val SETTING_FONT_SIZE_SP = "font_size_sp"
const val FONT_SIZE_SP_MIN = 10.0F
const val FONT_SIZE_SP_MAX = 35.0F
const val FONT_SIZE_SP_STEP = 0.5F
const val FONT_SIZE_SP_DEFAULT = 15.0F
const val SETTING_FONT_NAME = "font_setting"
const val SETTING_THUMBNAIL_SIZE = "thumbnail_size"
const val SETTING_BOLD_STYLE = "setting_bold_style"
const val SETTING_FINGERPRINT_LOCK = "setting_fingerprint_lock"
const val SETTING_CONTENTS_SUMMARY = "setting_contents_summary"
const val SETTING_SUMMARY_MAX_LINES = "setting_summary_max_lines"
const val SETTING_SUMMARY_MAX_LINES_DEFAULT = 3
const val SETTING_ENABLE_DEBUG_CONSOLE = "setting_enable_debug_console"
const val SETTING_COUNT_CHARACTERS = "setting_count_characters"
const val SETTING_LOCATION_INFO = "setting_location_info"
const val SETTING_ENABLE_ELAPSED_DAYS = "setting_enable_elapsed_days"

/**
 * Whether the app announces the TODO and DOING tasks whose date has already passed when it starts, so a task the user
 * meant to finish is not left on the list unnoticed. Today's tasks and the ones ahead are not announced.
 */
const val SETTING_TASK_OVERDUE_NOTIFICATION = "setting_task_overdue_notification"

/**
 * Whether the one-time `POST_NOTIFICATIONS` request of the launch has already been made, so a refused launch request
 * is not brought up on every start. A feature that needs a notification explains the state when it runs instead.
 */
const val PREF_POST_NOTIFICATIONS_REQUESTED = "pref_post_notifications_requested"
const val SETTING_TASK_SYMBOL_TOP_ORDER = "setting_task_symbol_top_order"
const val SETTING_SELECTED_SYMBOLS = "setting_selected_symbols"
const val SETTING_ENABLE_REVIEW_FLOW = "setting_enable_review_flow"
const val SETTING_ENABLE_PHOTO_HIGHLIGHT = "setting_enable_photo_highlight"
const val SETTING_ENABLE_PHOTO_HIGHLIGHT_DIARY_MAIN = "setting_enable_photo_highlight_diary_main"
const val SETTING_ENABLE_PHOTO_HIGHLIGHT_DASHBOARD = "setting_enable_photo_highlight_dashboard"
const val SETTING_POSTCARD_SPAN_COUNT_LANDSCAPE = "setting_postcard_span_count_landscape"
const val SETTING_POSTCARD_SPAN_COUNT_PORTRAIT = "setting_postcard_span_count_portrait"
const val SETTING_DIARY_MAIN_SPAN_COUNT_LANDSCAPE = "setting_diary_main_span_count_landscape"
const val SETTING_DIARY_MAIN_SPAN_COUNT_PORTRAIT = "setting_diary_main_span_count_portrait"
const val SETTING_GALLERY_SPAN_COUNT_LANDSCAPE = "setting_gallery_span_count_landscape"
const val SETTING_GALLERY_SPAN_COUNT_PORTRAIT = "setting_gallery_span_count_portrait"
const val SETTING_ENABLE_STATUSBAR_DARKEN_COLOR = "setting_enable_statusbar_darken_color"
const val SETTING_ENABLE_WELCOME_DASHBOARD_POPUP = "setting_enable_welcome_dashboard_popup"
const val SETTING_ENABLE_DDAY_FLEXBOX_LAYOUT = "setting_enable_dday_flexbox_layout"
const val SETTING_ENABLE_DASHBOARD_CALENDAR = "setting_enable_dashboard_calendar"
const val SETTING_ENABLE_STREAK_TWO_DAY_RULE = "setting_enable_streak_two_day_rule"
const val SETTING_DATETIME_FORMAT = "setting_datetime_format"
const val SETTING_ENABLE_ALL_DAY_DEFAULT = "setting_enable_all_day_default"
const val SETTING_TIME_FORMAT = "setting_time_format"
const val SETTING_ENABLE_MARKDOWN = "setting_enable_markdown"
const val SETTING_VISIBLE_UNLINKED_PHOTOS = "setting_visible_unlinked_photos"
const val SETTING_DISABLE_FUTURE_DIARY = "setting_disable_future_diary"
const val SETTING_ENABLE_SHAKE_DETECTOR = "setting_enable_shake_detector"
const val SETTING_ENABLE_KEYBOARD_INCOGNITO = "setting_enable_keyboard_incognito"
const val SETTING_MAIN_BOTTOM_SHEET_COLLAPSED = "setting_main_bottom_sheet_collapsed"
const val SETTING_APP_LANGUAGE = "setting_app_language"
const val LANGUAGE_SYSTEM_DEFAULT = ""
const val SELECTED_SYMBOLS_DEFAULT = "1,2,3,4,5"
const val HOLD_POSITION_ENTER_EDIT_SCREEN = "hold_position_enter_edit_screen"
const val FINGERPRINT_ENCRYPT_DATA = "fingerprint_encrypt_data"
const val FINGERPRINT_ENCRYPT_DATA_IV = "fingerprint_encrypt_data_iv"
const val FINGERPRINT_AUTHENTICATION_FAIL_COUNT = "fingerprint_authentication_fail_count"
const val ENABLE_CARD_VIEW_POLICY = "enable_card_view_policy"
const val CUSTOM_FONTS_SUPPORT_LANGUAGE = "en|ko" // custom fonts supported language
const val CUSTOM_FONTS_SUPPORTED_LANGUAGE_DEFAULT = "NanumPen.ttf"
const val CUSTOM_FONTS_UNSUPPORTED_LANGUAGE_DEFAULT = "Default"
const val DIARY_SEARCH_QUERY_CASE_SENSITIVE = "case_sensitive"
const val CONTENT_URI_PREFIX = "content:/"
const val FILE_URI_PREFIX = "file:/"
const val LINE_SPACING_SCALE_FACTOR = "line_spacing_scale_factor"
const val LINE_SPACING_SCALE_DEFAULT = 1.0F
const val DIARY_LAST_BACKUP_TIMESTAMP_GOOGLE_DRIVE = "diary_last_backup_time_google_drive"
const val DIARY_LAST_BACKUP_TIMESTAMP_LOCAL = "diary_last_backup_time_local"
const val DIARY_LAST_FULL_BACKUP_TIMESTAMP_LOCAL = "diary_last_full_backup_time_local"
const val PHOTO_LAST_BACKUP_TIMESTAMP_GOOGLE_DRIVE = "photo_last_backup_time_google_drive"
const val CAPTURE_CAMERA_FILE_NAME = "capture.jpg"
const val UPDATE_SHARED_PREFERENCE = "update_shared_preference"
const val APP_EXECUTION_COUNT = "count_app_execution"
const val APP_EXECUTION_COUNT_DEFAULT = 0
const val SETTING_CUSTOM_SYMBOL_PATHS = "setting_custom_symbol_paths"

/** Set once the symbols of the easter egg diary have been copied into the `custom_symbols` table (issue #352). */
const val SETTING_CUSTOM_SYMBOL_MIGRATION_DONE = "setting_custom_symbol_migration_done"

const val PREVIOUS_ACTIVITY = "previous_activity"
const val PREVIOUS_ACTIVITY_CREATE = 1
const val AAF_TEST = "aaf-test"
const val DOZE_SCHEDULE = "doze_schedule"
const val PHOTO_CORNER_RADIUS_SCALE_FACTOR_NORMAL = 0.05F
const val PHOTO_CORNER_RADIUS_SCALE_FACTOR_SMALL = 0.02F

const val ATTACH_PHOTO_CONTAINER_CARD_PADDING_DP =
    30F // workaround for cardview inner padding issue
const val ATTACH_PHOTO_MARGIN_DP = 3F
const val ATTACH_PHOTO_CARD_CONTENT_PADDING_DP = 0F

/***************************************************************************************************
 *   AAFactory Legacy
 *
 ***************************************************************************************************/
const val PERMISSION_CAMERA = 3
const val PERMISSION_RECORD_AUDIO = 4
const val PERMISSION_READ_CONTACTS = 5
const val PERMISSION_WRITE_CONTACTS = 6
const val PERMISSION_READ_CALENDAR = 7
const val PERMISSION_WRITE_CALENDAR = 8
const val PERMISSION_CALL_PHONE = 9
const val PERMISSION_ACCESS_COARSE_LOCATION = 10
const val PERMISSION_ACCESS_FINE_LOCATION = 11
const val PERMISSION_POST_NOTIFICATIONS = 13

const val AAF_PIN_LOCK_PAUSE_MILLIS = "aaf_pin_lock_pause_millis"
const val AAF_THEME_CHANGE = "aaf_theme_change"

/***************************************************************************************************
 *   Simple-Commons settings (adapted from Simple-Commons, now part of the app's own constants, #359 4.2)
 *
 ***************************************************************************************************/

/**
 * Name of the SharedPreferences file that holds the theme and schedule settings below.
 *
 * The name is the on-disk format: changing it would hide every setting an installed app already wrote.
 */
const val PREFS_KEY = "Prefs"

const val HOUR_MINUTES = 60
const val DAY_MINUTES = 24 * HOUR_MINUTES
const val MINUTE_SECONDS = 60
const val HOUR_SECONDS = HOUR_MINUTES * 60
const val DAY_SECONDS = DAY_MINUTES * 60

// theme and whats-new preference keys
const val TEXT_COLOR = "text_color"
const val BACKGROUND_COLOR = "background_color"
const val PRIMARY_COLOR = "primary_color_2"
const val SETTING_CARD_VIEW_BACKGROUND_COLOR = "setting_card_view_background_color"
const val USE_24_HOUR_FORMAT = "use_24_hour_format"
const val SUNDAY_FIRST = "sunday_first"
const val LAST_VERSION = "last_version"
const val AVOID_WHATS_NEW = "avoid_whats_new"

// day bits of a schedule, Monday first
const val MONDAY_BIT = 1
const val TUESDAY_BIT = 2
const val WEDNESDAY_BIT = 4
const val THURSDAY_BIT = 8
const val FRIDAY_BIT = 16
const val SATURDAY_BIT = 32
const val SUNDAY_BIT = 64

/***************************************************************************************************
 *   Dev
 *
 ***************************************************************************************************/
const val DEV_SYNC_SYMBOL_USER_CUSTOM_SYNC_DOCS = 10025
const val DEV_SYNC_SYMBOL_USER_CUSTOM_SYNC_FICS = 10030
const val DEV_SYNC_SYMBOL_USER_CUSTOM_SYNC_KOSPI = 10031
const val DEV_SYNC_SYMBOL_USER_CUSTOM_SYNC_KOSDAQ = 10032
const val DEV_SYNC_SYMBOL_USER_CUSTOM_SYNC_ETF = 10033
const val DEV_SYNC_MARKDOWN_ALL = "dev_sync_markdown_all"
const val DEV_SYNC_MARKDOWN_DEV = "dev_sync_markdown_dev"
const val DEV_SYNC_MARKDOWN_ETC = "dev_sync_markdown_etc"
const val DEV_SYNC_MARKDOWN_LIFE = "dev_sync_markdown_life"
const val DEV_SYNC_MARKDOWN_STOCK_FICS = "dev_sync_markdown_stock_fics"
const val DEV_SYNC_MARKDOWN_STOCK_ETF = "dev_sync_markdown_stock_etf"
const val DEV_SYNC_MARKDOWN_STOCK_KNOWLEDGE = "dev_sync_markdown_stock_knowledge"

object ColorConstants {
    const val DARK_GREY = -13421773
    const val HIGHLIGHT_COLOR: Int = 0x9FFFFF00.toInt()
}

object ComposeConstants {
    const val VERTICAL_PADDING = 5F
    const val HORIZONTAL_PADDING = 5F
    const val ROUNDED_CORNER_SHAPE_SIZE = 8F

    /**
     * The elevation of an outer card, in dp. It matches the 2dp that the XML card policy
     * (`Context.updateCardViewPolicy`, issue #572) gives an `ItemCardView` / `CardView`, so a Compose card and an XML
     * diary card sit at the same depth instead of reusing the 8dp corner radius (`ROUNDED_CORNER_SHAPE_SIZE`).
     */
    const val CARD_ELEVATION_DP = 2F
}

object SettingConstants {
    const val ALARM_ID = "alarm_id"
    const val GENERIC_PERM_HANDLER = 100
    const val INITIALIZE_TIME_MILLIS = "initialize_time_millis"

    /** Opens Settings on the schedule page instead of the first page, e.g. from a notification that needs the user to re-pick a folder. */
    const val OPEN_SCHEDULE_SETTINGS = "open_schedule_settings"

    /** Opens Settings on the Google Drive page, e.g. from a notification that says the Google sign-in is missing. */
    const val OPEN_GOOGLE_SETTINGS = "open_google_settings"
}

object SettingLocalConstants {
    const val MODE_BACKUP = 0
    const val MODE_RECOVERY = 1
}

object NotificationConstants {
    // BaseDevActivity
    const val ACTION_DEV_DISMISS = "me.blog.korn123.easydiary.services.ACTION_DEV_DISMISS"
    const val ACTION_DEV_TOAST = "me.blog.korn123.easydiary.services.ACTION_DEV_TOAST"

    // ZipHelper
    const val ACTION_DISMISS_COMPRESS = "me.blog.korn123.easydiary.services.action.ACTION_DISMISS_COMPRESS"
    const val ACTION_DISMISS_DECOMPRESS = "me.blog.korn123.easydiary.services.action.ACTION_DISMISS_DECOMPRESS"
    const val ACTION_FULL_BACKUP_CANCEL = "me.blog.korn123.easydiary.services.ACTION_FULL_BACKUP_CANCEL"
    const val ACTION_FULL_RECOVERY_CANCEL = "me.blog.korn123.easydiary.services.ACTION_FULL_RECOVERY_CANCEL"

    // FullBackupService
    const val ACTION_FULL_BACKUP_GMS_CANCEL = "me.blog.korn123.easydiary.services.ACTION_FULL_BACKUP_GMS_CANCEL"
    const val ACTION_FULL_BACKUP_GMS_DISMISS = "me.blog.korn123.easydiary.services.ACTION_FULL_BACKUP_GMS_DISMISS"

    // BackupPhotoService
    const val ACTION_PHOTO_BACKUP_GMS_CANCEL = "me.blog.korn123.easydiary.services.ACTION_PHOTO_BACKUP_GMS_CANCEL"
    const val ACTION_PHOTO_BACKUP_GMS_DISMISS = "me.blog.korn123.easydiary.services.ACTION_PHOTO_BACKUP_GMS_DISMISS"

    // RecoverPhotoService
    const val ACTION_PHOTO_RECOVER_GMS_CANCEL = "me.blog.korn123.easydiary.services.ACTION_PHOTO_RECOVER_GMS_CANCEL"
    const val ACTION_PHOTO_RECOVER_GMS_DISMISS = "me.blog.korn123.easydiary.services.ACTION_PHOTO_RECOVER_GMS_DISMISS"
}

object GDriveConstants {
    const val MIME_TYPE_GOOGLE_APPS_FOLDER = "application/vnd.google-apps.folder"
    const val MIME_TYPE_AAF_EASY_DIARY_PHOTO = "aaf/easy.diary.photo"

    /**
     * The type of the copy of a custom symbol picture the app keeps in Drive (issue #357).
     *
     * The file is a PNG, and this type marks it as the app's own copy the way [MIME_TYPE_AAF_EASY_DIARY_PHOTO] marks a
     * diary photo: the folder of [AAF_EASY_DIARY_CUSTOM_SYMBOL_FOLDER_NAME] and this type together name the symbols, so a
     * photo query that asks for [MIME_TYPE_AAF_EASY_DIARY_PHOTO] can never pick one up.
     */
    const val MIME_TYPE_AAF_EASY_DIARY_CUSTOM_SYMBOL = "aaf/easy.diary.custom.symbol"

    const val AAF_ROOT_FOLDER_NAME = "AAFactoty"
    const val AAF_EASY_DIARY_PHOTO_FOLDER_NAME = "aaf-easydiary_photos"
    const val AAF_EASY_DIARY_REALM_FOLDER_NAME = "aaf-easydiary_realm"

    /**
     * The folder under `AAFactoty/` the custom symbol pictures are synced with (issue #357), beside the photos and the
     * database archive. It follows the naming of [AAF_EASY_DIARY_PHOTO_FOLDER_NAME] and [AAF_EASY_DIARY_REALM_FOLDER_NAME].
     */
    const val AAF_EASY_DIARY_CUSTOM_SYMBOL_FOLDER_NAME = "aaf-easydiary_custom_symbols"

    const val WORKING_FOLDER_ID = "working-folder-id"
}

object GCalendarConstants {
    /**
     * Suffix of every Google public holiday calendar id, for any country and language.
     * e.g. "ko.south_korea#holiday@group.v.calendar.google.com",
     * "en.usa#holiday@group.v.calendar.google.com".
     * Use [me.blog.korn123.easydiary.utils.GoogleCalendarUtils.isGoogleHolidayCalendar] to test an id.
     */
    const val HOLIDAY_CALENDAR_SUFFIX = "#holiday@group.v.calendar.google.com"
}

object AlarmConstants {
    const val WORK_MODE_DIARY_WRITING = 0
    const val WORK_MODE_DIARY_BACKUP_GMS = 1
    const val WORK_MODE_DIARY_BACKUP_LOCAL = 2
    const val WORK_MODE_CALENDAR_SCHEDULE_SYNC = 3

    /**
     * Full backup (database export, photos and the whole working directory) of a scheduled run into the folder the
     * user picked with ACTION_OPEN_DOCUMENT_TREE. It produces the same archive as the manual
     * `[BETA] Backup full data`, so `[BETA] Recover full data` restores either of them.
     */
    const val WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL = 4

    /** Replace one fixed file name on every run: one file, bounded space, friendly to a folder sync tool. */
    const val BACKUP_FILE_MODE_OVERWRITE = 0

    /** Write a new `easy_diary_<timestamp>.zip` on every run, like the database export already does. */
    const val BACKUP_FILE_MODE_TIMESTAMPED = 1

    /**
     * Keep every timestamped archive the folder has collected, which is what a schedule did before a count existed.
     * Any other value is the number of archives to keep, the oldest deleted once a newer one has been written.
     */
    const val BACKUP_RETENTION_UNLIMITED = 0

    /**
     * Shortest delay the boot rescheduling leaves before the first run of a schedule.
     *
     * A `BOOT_COMPLETED` broadcast gives the app a 20 second temporary allowlist for starting foreground services from
     * the boot reason. An alarm clock broadcast that arrives inside that window takes over the remaining allowlist
     * entry instead of getting one of its own, and a `dataSync` service (Google Drive backup, calendar sync) is not
     * allowed to start from the boot reason. One second past the window keeps the alarm out of it.
     */
    const val BOOT_RESCHEDULE_MIN_DELAY_SECONDS = 21
}

object TransitionConstants {
    const val DEFAULT = 0
    const val BOTTOM_TO_TOP = 1
    const val TOP_TO_BOTTOM = 2
}

object WidgetConstants {
    const val OPEN_WRITE_PAGE = "open_write_page"
    const val OPEN_READ_PAGE = "open_read_page"
    const val UPDATE_WIDGET = "update_widget"
}

object WorkerConstants {
    const val URI_STRING = "uri_string"
    const val PASSWORD_STRING = "password_string"
    const val WORK_MODE_BACKUP = "work_mode_backup"
    const val WORK_MODE_RECOVERY = "work_mode_recovery"

    /** Tree uri of the folder a scheduled full backup writes into, instead of the single document uri above. */
    const val FOLDER_URI_STRING = "folder_uri_string"

    /** [AlarmConstants.BACKUP_FILE_MODE_OVERWRITE] or [AlarmConstants.BACKUP_FILE_MODE_TIMESTAMPED]. */
    const val FILE_NAME_MODE = "file_name_mode"

    /**
     * Number of timestamped archives the folder keeps, [AlarmConstants.BACKUP_RETENTION_UNLIMITED] to keep every one.
     * Read only with a timestamped file name mode.
     */
    const val BACKUP_RETENTION_COUNT = "backup_retention_count"

    /** Alarm id and label of the schedule that started the work, so a failure can report itself as that schedule. */
    const val ALARM_ID = "alarm_id"
    const val ALARM_LABEL = "alarm_label"
}

object DateUtilConstants {
    const val DATE_PATTERN_DASH = "yyyy-MM-dd"
    const val DATE_TIME_PATTERN_WITHOUT_DASH = "yyyyMMddHHmmss"
}

object DiaryComponentConstants {
    const val MODE_FLAG = "mode_flag"
    const val MODE_TASK_TODO = "mode_task_todo"
    const val MODE_TASK_DOING = "mode_task_doing"
    const val MODE_TASK_DONE = "mode_task_done"
    const val MODE_TASK_CANCEL = "mode_task_cancel"
    const val MODE_PREVIOUS_100 = "mode_previous_100"
    const val MODE_FUTURE = "mode_future"
    const val MODE_ON_THIS_DAY = "mode_on_this_day"
}

object ChartConstants {
    const val CHART_TITLE = "chartTitle"
}

object StatisticsConstants {
    const val CHART_MODE = "chart_mode"
    const val MODE_SINGLE_LINE_CHART_WEIGHT = "mode_single_line_chart_weight"
    const val MODE_SINGLE_BAR_CHART_SYMBOL = "mode_single_bar_chart_symbol"
    const val MODE_SINGLE_BAR_CHART_WRITING = "mode_single_bar_chart_writing"
    const val MODE_SINGLE_HORIZONTAL_BAR_CHART_TAG = "mode_single_horizontal_bar_chart_tag"
}

object DiaryEditingConstants {
    const val FOCUS_TITLE = 0
    const val FOCUS_CONTENTS = 1
    const val DIARY_SEQUENCE_TEMPORARY = -1L
    const val DIARY_SEQUENCE_INIT = 0L
    const val DIARY_ORIGIN_SEQUENCE_INIT = 0L
}

object TagPickerConstants {
    /** The tags the database holds, handed to the picker so it filters them without querying. */
    const val TAG_NAMES = "tag_picker_tag_names"

    /** The tags the entry already carries when the picker opens on it. */
    const val SELECTED_TAG_NAMES = "tag_picker_selected_tag_names"

    /** The picker's answer: the selected names in the order they were picked. */
    const val RESULT_SELECTED_TAG_NAMES = "tag_picker_result_selected_tag_names"

    /** Extra the main screen sends to a diary screen, and a diary screen sends back, to filter by tags (OR, #463). */
    const val SELECTED_TAG_IDS = "selected_tag_ids"

    /** Single-tag extra kept readable for callers written before multi-tag filtering (#463). */
    const val SELECTED_TAG_ID = "selected_tag_id"

    /** [SELECTED_TAG_ID] value that asks the main screen for every entry. */
    const val NO_TAG_ID = -1L

    /** The entry the open picker edits, saved so a re-created screen still applies the picker's answer. */
    const val PENDING_TAG_SEQUENCE = "tag_picker_pending_sequence"
}

object PhotoFlexItemOptionConstants {
    const val ITEM_INDEX = "item_index"
    const val VIEW_MODE = "view_index"
    const val FILTER_MODE = "filter_index"
    const val PHOTO_URI = "photo_uri"
    const val FORCE_SINGLE_PHOTO_POSITION = "force_single_photo_position"
}

object FingerprintLockConstants {
    const val KEY_NAME = "me.blog.korn123"
    const val DUMMY_ENCRYPT_DATA = "aaf-easydiary"
    const val LAUNCHING_MODE = "launching_mode"
    const val ACTIVITY_SETTING = "activity_setting"
    const val ACTIVITY_UNLOCK = "activity_unlock"
}

object DiaryReadingConstants {
    const val ENCRYPTION = "encryption"
    const val DECRYPTION = "decryption"
    const val EDITING = "editing"
    const val PDF_EXPORT = "pdfExport"
}

object DiaryLinkConstants {
    const val SCHEME = "easydiary"
    const val HOST_DIARY = "diary"
    const val URI_PREFIX = "$SCHEME://$HOST_DIARY/"
}

object DashboardConstants {
    const val MODE_FLAG = "mode"
    const val MODE_LIFETIME = "lifetime"
    const val MODE_LAST_MONTH = "lastMonth"
    const val MODE_LAST_WEEK = "lastWeek"
}

object PhotoHighlightConstants {
    const val PAGE_STYLE = "page_style"
    const val PAGE_MARGIN = "page_margin"
    const val REVEAL_WIDTH = "reveal_width"
    const val AUTO_PLAY = "auto_play"
    const val IS_DASHBOARD = "is_dashboard"
}

object PrepareReleaseConstants {
    const val SYNC_RELEASE_STRING = "sync_release_string"
    const val SYNC_NEW_STRING = "sync_new_string"
    const val SYNC_RELEASE_NOTE = "sync_release_note"
}

object MarkdownConstants {
    const val OPEN_URL_INFO = "open_url_info"
    const val OPEN_URL_DESCRIPTION = "open_url_description"
    const val FORCE_APPEND_CODE_BLOCK = "force_append_code_block"

    // The settings manual lives at docs/manual/settings/<slug>.<ko|en>.md on the master branch.
    const val SETTINGS_MANUAL_BASE_URL = "https://raw.githubusercontent.com/hanjoongcho/aaf-easydiary/master/docs/manual/settings"
}

object PinLockConstants {
    const val LAUNCHING_MODE = "launching_mode"
    const val ACTIVITY_SETTING = "activity_setting"
    const val ACTIVITY_UNLOCK = "activity_unlock"
}

object PostcardConstants {
    const val GUIDE_MESSAGE = "No information"
    const val POSTCARD_DATE_FORMAT = "yyyyMMddHHmmss"
}

object GalleryConstants {
    const val GUIDE_MESSAGE = "No information"
}


object RoomConstants {
    const val DIARY_DB_NAME = "easy_diary.db"
    const val EXPORT_JSON_FILE_ENTRY_NAME = "easy_diary_all.json"
}

object AuthManager {
    const val AUTH_PREFS = "auth_prefs"
    const val IS_LOGGED_IN = "is_logged_in"
    const val ACCOUNT_TYPE_GOOGLE = "com.google"
    const val GOOGLE_EMAIL = "google_email"
    const val GOOGLE_PROFILE_PIC_URI = "google_profile_pic_uri"
    const val GOOGLE_DISPLAY_NAME = "google_display_name"
}

object TreeConstants {
    const val IS_TREE_TIMELINE_LAUNCH_MODE_DEFAULT = "is_tree_timeline_launch_mode_default"
    const val ROOT_NODE = "root_node"
    const val SORT_OPTION_ASC = "asc"
    const val SORT_OPTION_DESC = "desc"
    const val LEVEL_START = 1
}

object ScrollDirection {
    const val UP = -1
}
