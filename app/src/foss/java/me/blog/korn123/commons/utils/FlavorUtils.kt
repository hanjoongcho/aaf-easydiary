package me.blog.korn123.commons.utils

import android.content.Context
import android.view.View
import android.widget.ImageView
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.CustomSymbolCache
import me.blog.korn123.easydiary.domain.model.DiarySymbol
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.customSymbolImagePath
import me.blog.korn123.easydiary.extensions.dpToPixel
import me.blog.korn123.easydiary.helper.*
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import java.util.*

/**
 * Created by hanjoong on 2017-04-30.
 */

object FlavorUtils {
    fun sequenceToSymbolResourceId(sequence: Int) =
        when (sequence) {
            SYMBOL_SELECT_ALL -> R.drawable.ic_select_symbol
            WEATHER_SUNNY -> R.drawable.ic_sunny
            WEATHER_CLOUD_AND_SUN -> R.drawable.ic_clouds_and_sun
            WEATHER_RAIN_DROPS -> R.drawable.ic_raindrops
            WEATHER_BOLT -> R.drawable.ic_bolt
            WEATHER_SNOWING -> R.drawable.ic_snowing
            WEATHER_RAINBOW -> R.drawable.ic_rainbow
            WEATHER_UMBRELLA -> R.drawable.ic_umbrella_1
            WEATHER_STARS -> R.drawable.ic_stars_2
            WEATHER_MOON -> R.drawable.ic_moon_9
            WEATHER_NIGHT_RAIN -> R.drawable.ic_night_rain
            WEATHER_TEMPERATURE_L -> R.drawable.ic_temperature_2
            WEATHER_TEMPERATURE_M -> R.drawable.ic_temperature_1
            WEATHER_TEMPERATURE_H -> R.drawable.ic_temperature
            WEATHER_DUST -> R.drawable.ic_dust
            WEATHER_DUST_STORM -> R.drawable.ic_dust_storm
            DAILY_TODO -> R.drawable.ic_todo
            DAILY_DOING -> R.drawable.ic_doing
            DAILY_DONE -> R.drawable.ic_done
            DAILY_CANCEL -> R.drawable.ic_cancel
            else -> 0
        }

    fun initWeatherView(
        context: Context,
        imageView: ImageView?,
        weatherFlag: Int,
        isShowEmptyWeatherView: Boolean = false,
        applyWhiteFilter: Boolean = false,
    ) {
        val filterColor =
            when (applyWhiteFilter) {
                true -> ContextCompat.getColor(context, android.R.color.white)
                false -> context.config.textColor
            }
//        EasyDiaryUtils.changeDrawableIconColor(context, filterColor, R.drawable.ic_sunny)
//        EasyDiaryUtils.changeDrawableIconColor(context, filterColor, R.drawable.ic_clouds_and_sun)
//        EasyDiaryUtils.changeDrawableIconColor(context, filterColor, R.drawable.ic_raindrops)
//        EasyDiaryUtils.changeDrawableIconColor(context, filterColor, R.drawable.ic_bolt)
//        EasyDiaryUtils.changeDrawableIconColor(context, filterColor, R.drawable.ic_snowing)

        imageView?.run {
            visibility = if (!isShowEmptyWeatherView && weatherFlag < 1) View.GONE else View.VISIBLE
            if (weatherFlag < SYMBOL_USER_CUSTOM_START) {
                setImageResource(sequenceToSymbolResourceId(weatherFlag))
            } else {
                // A custom symbol the user added (issue #352). The picture is resolved from the copy of the table the
                // repository keeps, and a diary whose symbol was deleted is drawn as no symbol rather than as a crash.
                val imagePath = context.customSymbolImagePath(weatherFlag)
                if (imagePath.isEmpty()) {
                    setImageResource(0)
                } else {
                    Glide
                        .with(this)
                        .load(EasyDiaryUtils.getApplicationDataDirectory(context) + imagePath)
                        .transform(CenterCrop(), RoundedCorners(context.dpToPixel(5F)))
                        .into(this)
                }
            }
        }
    }

    fun getDiarySymbolMap(context: Context): HashMap<Int, String> {
        val symbolMap = hashMapOf<Int, String>()
        val symbolArray = CommonSymbolItems.items(context)

        symbolArray.map { item ->
            val symbolItem = DiarySymbol(item)
            symbolMap.put(symbolItem.sequence, symbolItem.description)
        }
        // The names of the custom symbols, so statistics, the PDF export and the recently used tab of the picker show
        // what the user called them instead of a number (issue #352). A symbol the user saved without a name keeps
        // the empty name here as well: the app does not put a name of its own on their symbol (issue #353).
        symbolMap.putAll(CustomSymbolCache.descriptions())
        return symbolMap
    }

    /** This flavor has no string-resource symbol category beyond [CommonSymbolItems], so the arrays hold them all. */
    fun symbolItemsForArray(
        context: Context,
        resourceName: String,
    ): List<String>? = null
}
